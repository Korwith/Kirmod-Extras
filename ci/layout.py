"""Lays out one Kirmod Extras build for MCPCommit, for one Minecraft version.

    python3 ci/layout.py 1.4.7            -> build/1.4.7/omnimcp.json
    python3 ci/layout.py --list           -> the versions, one per line (CI's build matrix)

Kirmod Extras is a Kirmod plugin and follows Kirmod's own multi-version layout (Kirmod's ci/layout.py and README):
the sources in src/ are shared by every version and written against 1.3.2's MCP names, and each version may lay
files of its own over them. The build folder gets:

- kirmod/: Kirmod laid out for the same version by Kirmod's own ci/layout.py. Its src/ is what
  Extras compiles against ("libraries": compiled, never shipped), so Extras always builds against the Kirmod of
  that version, with that version's KirCompat, Kir*Base classes and KirNames.
- patches/: Kirmod's patches for the version (Tessellator's constructor made protected for KirTessellator, and
  from 1.6 the line in Main that starts Kirmod's ModLoader). Every class a patch touches is added to "exclude",
  so Extras never ships a vanilla class: those come with Kirmod.
- src/: src/, then each folder listed in versions/<version>/layers.txt, then versions/<version>/src/, each laid
  over the last (a file replaces the one of the same path before it, or adds one); paths listed in
  versions/<version>/remove.txt are left out. Each source then keeps the lines meant for the version, with Kirmod's
  preprocessor: what differs between versions (KirExtrasCompat, the Kir*Base classes...) is written once, with each
  version's lines between //#if MC >= 1.5 / //#elif / //#else / //#endif, and a source with no code left for the
  version is left out (see Kirmod's ci/layout.py, preprocess). The vanilla classes Kirmod's versions/<version>/renames.txt renames
  (before 1.3: Vec3 is Vec3D, and Kirmod's KirTextField stands in for GuiTextField) are renamed as in Kirmod, then
  those this repository's versions/<version>/renames.txt renames (Beta 1.7.3: EntityFishHook is EntityFish). The
  imports are corrected for the version's vanilla packages as Kirmod's are (1.6.4: Minecraft in net.minecraft.src;
  1.7.10: every class in a package), and for the vanilla classes that became nested (NESTED: 1.7's
  EntityPainting.EnumArt and BiomeGenBase.SpawnListEntry).
- src/net/minecraft/src/KirExtrasNames.java, generated: the obfuscated names of every vanilla field and method
  Extras looks up by reflection (KirExtrasUtil.findField(EntityLiving.class, "jumpTicks") and the like), from
  Kirmod's versions/<version>/mappings.tsv.gz. Kirmod's own KirNames only lists Kirmod's names and ships in
  Kirmod's zip, so Extras has its own table. A name the version doesn't have fails the layout, and so the CI
  build, instead of quietly turning a feature off in game.
- resources/: resources/ (the Recipe Book's icon, kirrecipebook/book.png), packed into the zip as they are.
- omnimcp.json: Kirmod's versions/<version>/omnimcp.json for the toolchain (Minecraft version, MCP pack,
  ModLoader, exclude), then omnimcp.json at the root of this repository (name, version, file name), then
  versions/<version>/omnimcp.json, each overriding the one before, with its paths pointed at the above.

The versions are the folders of versions/ that have an omnimcp.json (and Kirmod must have the same version).

KIRMOD_DIR (or --kirmod): checkout of the Kirmod repository (default: <repo>/kirmod if present, else <repo>/../Kirmod).
"""
import argparse
import json
import os
import re
import shutil
import subprocess
import sys

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
VERSIONS = os.path.join(ROOT, 'versions')
JAVA_DIR = os.path.join('net', 'minecraft', 'src')

# The keys of Kirmod's version config Extras takes as they are: what to build against, not what to call it.
TOOLCHAIN = ('minecraft', 'mcp', 'sides', 'exclude', 'jar_mods', 'java')

# The Extras helpers whose (owner, name) arguments are checked at their callers, like KirUtil in Kirmod.
HELPERS = ('KirExtrasUtil.java',)

# Vanilla classes that became nested in a version (1.7: EntityPainting.EnumArt, BiomeGenBase.SpawnListEntry), and
# their outer class. The mappings only list top-level classes, so Kirmod's import fixing can't place these.
NESTED = {'EnumArt': 'EntityPainting', 'SpawnListEntry': 'BiomeGenBase'}


def fix_nested_imports(kl, version, src):
    """Imports Outer.Inner where a file names a NESTED class that this version has only inside its outer class."""
    packages = {}
    kl.load_mappings(version, packages)
    wanted = {inner: packages[outer].replace('/', '.') + '.' + inner
              for inner, outer in NESTED.items() if inner not in packages and outer in packages}
    if not wanted:
        return 0
    changed = 0
    for base, _, files in os.walk(src):
        for name in files:
            if not name.endswith('.java'):
                continue
            path = os.path.join(base, name)
            with open(path, encoding='utf-8') as fh:
                text = fh.read()
            used = set(re.findall(r'\b([A-Z]\w*)\b', kl.CODE_NOISE.sub(' ', text)))
            extra = ['import %s;\n' % wanted[c] for c in sorted(used & set(wanted))
                     if not re.search(r'^import\s+[\w.]+\.%s\s*;' % c, text, re.M)]
            if extra:
                m = kl.PACKAGE_LINE.search(text)
                at = m.end() if m else 0
                with open(path, 'w', encoding='utf-8', newline='\n') as fh:
                    fh.write(text[:at] + '\n' + ''.join(extra) + text[at:])
                changed += 1
    return changed


def fail(msg):
    sys.exit('layout: ' + msg)


def versions():
    return sorted(v for v in os.listdir(VERSIONS) if os.path.isfile(os.path.join(VERSIONS, v, 'omnimcp.json')))


def find_kirmod(arg):
    path = arg or os.environ.get('KIRMOD_DIR')
    if not path:
        path = os.path.join(ROOT, 'kirmod') if os.path.isdir(os.path.join(ROOT, 'kirmod', 'src')) \
            else os.path.join(ROOT, '..', 'Kirmod')
    path = os.path.abspath(path)
    if not os.path.isfile(os.path.join(path, 'ci', 'layout.py')):
        fail('Kirmod with ci/layout.py not found in %s (set KIRMOD_DIR or --kirmod)' % path)
    return path


def kirmod_layout(kirmod):
    """Kirmod's ci/layout.py as a module: its mappings, import fixing and reflection patterns."""
    sys.path.insert(0, os.path.join(kirmod, 'ci'))
    import layout as kl  # noqa: E402
    return kl


def load_json(path):
    with open(path, encoding='utf-8') as fh:
        return json.load(fh)


def class_names(src):
    names = set()
    for _, _, files in os.walk(src):
        names.update(os.path.splitext(f)[0] for f in files if f.endswith('.java'))
    return names


def patched_classes(patches):
    """The classes the patches in a folder change: net/minecraft/src/Tessellator from '+++ b/net/.../Tessellator.java'."""
    found = []
    for base, _, files in os.walk(patches):
        for name in sorted(files):
            with open(os.path.join(base, name), encoding='utf-8', errors='replace') as fh:
                for line in fh:
                    m = re.match(r'^\+\+\+ b/(\S+)\.java', line)
                    if m and m.group(1) not in found:
                        found.append(m.group(1))
    return found


def rename_types(kl, version, src):
    """
    Renames vanilla classes in every source as Kirmod's versions/<version>/renames.txt says (before 1.3: Vec3 is Vec3D,
    and Kirmod's KirTextField stands in for GuiTextField), then as this repository's versions/<version>/renames.txt
    says (Beta 1.7.3: EntityFishHook is EntityFish), one "<name> <new name>" a line, whole words only. Returns the
    number of files changed.
    """
    pairs = []
    for path in (os.path.join(kl.VERSIONS, version, 'renames.txt'), os.path.join(VERSIONS, version, 'renames.txt')):
        for line in kl.read_list(path):
            pair = line.split()
            if len(pair) != 2:
                fail('%s: "%s" is not "<name> <new name>"' % (os.path.relpath(path, ROOT), line))
            pairs.append(pair)
    if not pairs:
        return 0
    table = dict(pairs)
    pattern = re.compile(r'\b(%s)\b' % '|'.join(re.escape(a) for a in table))
    changed = 0
    for base, _, files in os.walk(src):
        for name in files:
            if not name.endswith('.java'):
                continue
            path = os.path.join(base, name)
            with open(path, encoding='utf-8') as fh:
                text = fh.read()
            new = pattern.sub(lambda m: table[m.group(1)], text)
            if new != text:
                with open(path, 'w', encoding='utf-8', newline='\n') as fh:
                    fh.write(new)
                changed += 1
    return changed


def make_names(kl, version, src, lenient=False):
    """
    Writes KirExtrasNames.java into src for the reflected names found in it, in the format of Kirmod's KirNames
    (see Kirmod's ci/layout.py), plus the obfuscated names of their classes; fails on unknown names (lenient: warns).
    """
    classes, fields, methods = kl.load_mappings(version)
    used_f, used_m, errors = {}, {}, []
    for base, _, files in os.walk(src):
        for name in sorted(files):
            if not name.endswith('.java') or name == 'KirExtrasNames.java':
                continue
            path = os.path.join(base, name)
            with open(path, encoding='utf-8', errors='replace') as fh:
                text = fh.read()
            where = lambda pos: '%s:%d' % (os.path.relpath(path, src), text.count('\n', 0, pos) + 1)
            for pattern, kind in kl.CALLS:
                for m in re.finditer(pattern, text):
                    cls, member = m.group(1), m.group(2)
                    if cls not in classes:
                        continue  # not obfuscated: Kirmod's, ModLoader's, a library's
                    table, used = (fields, used_f) if kind == 'F' else (methods, used_m)
                    if (cls, member) not in table:
                        errors.append('%s: Minecraft %s has no %s %s.%s'
                                      % (where(m.start()), version, 'field' if kind == 'F' else 'method', cls, member))
                    else:
                        used[(cls, member)] = table[(cls, member)]
            if name not in HELPERS:
                for m in kl.UNCHECKABLE.finditer(text):
                    errors.append('%s: %s( needs a class literal and the member\'s MCP name as a string literal'
                                  % (where(m.start()), m.group(1)))
    if errors and lenient:
        print('layout: WARNING: reflected names that do not resolve:\n  ' + '\n  '.join(errors), file=sys.stderr)
    elif errors:
        fail('reflected names that do not resolve:\n  ' + '\n  '.join(errors))

    owners = sorted({cls for cls, _ in list(used_f) + list(used_m)})
    class_pairs, field_pairs, method_pairs = [], [], []
    for cls in owners:
        class_pairs += [classes[cls], cls]
    for (cls, member), names in sorted(used_f.items()):
        field_pairs += ['%s.%s' % (cls, member), ' '.join(names)]
    for (cls, member), names in sorted(used_m.items()):
        method_pairs += ['%s.%s' % (cls, member), ' '.join(names)]

    out = os.path.join(src, JAVA_DIR, 'KirExtrasNames.java')
    with open(out, 'w', encoding='utf-8', newline='\n') as fh:
        fh.write('''package net.minecraft.src;

/**
 * Generated by Kirmod Extras' ci/layout.py from Kirmod's versions/%(v)s/mappings.tsv.gz: do not edit. The
 * obfuscated names of the vanilla classes, fields and methods Kirmod Extras looks up by reflection, in the format
 * of Kirmod's KirNames (pairs: the MCP name Extras' code uses, then the names to try besides it, separated by
 * spaces). Kirmod's KirNames only has Kirmod's own names. See KirExtrasUtil.
 */
final class KirExtrasNames
{
    static final String MC_VERSION = %(vq)s;

    static final String[] CLASSES = new String[] {
%(c)s
    };

    static final String[] FIELDS = new String[] {
%(f)s
    };

    static final String[] METHODS = new String[] {
%(m)s
    };

    private KirExtrasNames()
    {
    }
}
''' % {'v': version, 'vq': kl.java_string(version), 'c': kl.java_array(class_pairs),
       'f': kl.java_array(field_pairs, 4), 'm': kl.java_array(method_pairs, 4)})
    return len(used_f), len(used_m)


def main():
    ap = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    ap.add_argument('version', nargs='?')
    ap.add_argument('--out', help='build folder (default build/<version>)')
    ap.add_argument('--kirmod', help='checkout of the Kirmod repository (default: $KIRMOD_DIR, ./kirmod, ../Kirmod)')
    ap.add_argument('--list', action='store_true', help='print the versions and exit')
    ap.add_argument('--lenient-names', action='store_true',
                    help='only warn about reflected names the version lacks (while porting to a new version)')
    args = ap.parse_args()
    if args.list:
        print('\n'.join(versions()))
        return
    if args.version not in versions():
        fail('no versions/%s/omnimcp.json; versions: %s' % (args.version, ', '.join(versions())))

    kirmod = find_kirmod(args.kirmod)
    kvdir = os.path.join(kirmod, 'versions', args.version)
    if not os.path.isfile(os.path.join(kvdir, 'omnimcp.json')):
        fail('Kirmod (%s) has no version %s' % (kirmod, args.version))
    kl = kirmod_layout(kirmod)

    vdir = os.path.join(VERSIONS, args.version)
    out = os.path.abspath(args.out or os.path.join(ROOT, 'build', args.version))
    if os.path.isdir(out):
        shutil.rmtree(out)
    os.makedirs(out)

    # Kirmod for this version, to compile against. Its own layout fails if its reflected names don't resolve.
    subprocess.check_call([sys.executable, os.path.join(kirmod, 'ci', 'layout.py'), args.version,
                           '--out', os.path.join(out, 'kirmod')])
    libs = os.path.join(out, 'kirmod', 'src')

    patches = os.path.join(out, 'patches')
    kpatches = os.path.join(kvdir, 'patches', 'client')
    if os.path.isdir(kpatches):
        shutil.copytree(kpatches, patches)
    else:
        os.makedirs(patches)

    src = os.path.join(out, 'src')
    shutil.copytree(os.path.join(ROOT, 'src'), src)
    for layer in kl.read_list(os.path.join(vdir, 'layers.txt')) + [os.path.relpath(vdir, ROOT)]:
        if not os.path.isdir(os.path.join(ROOT, layer)):
            fail('versions/%s/layers.txt: no folder %s' % (args.version, layer))
        kl.overlay(os.path.join(ROOT, layer, 'src'), src)
    for rel in kl.read_list(os.path.join(vdir, 'remove.txt')):
        path = os.path.join(out, rel)
        if os.path.isdir(path):
            shutil.rmtree(path)
        elif os.path.isfile(path):
            os.remove(path)
        else:
            fail('remove: %s is not in the build' % rel)
    if not hasattr(kl, 'preprocess'):
        fail('Kirmod (%s) is too old: its ci/layout.py has no //#if preprocessor (update the Kirmod checkout)' % kirmod)
    kl.preprocess(args.version, src)

    clash = sorted(class_names(src) & class_names(libs))
    if clash:
        fail('classes in both Kirmod Extras and Kirmod (one would replace the other): ' + ', '.join(clash))

    resources = os.path.join(out, 'resources')
    if os.path.isdir(os.path.join(ROOT, 'resources')):
        shutil.copytree(os.path.join(ROOT, 'resources'), resources)

    rename_types(kl, args.version, src)
    kl.fix_imports(args.version, src)
    fix_nested_imports(kl, args.version, src)
    nf, nm = make_names(kl, args.version, src, args.lenient_names)

    kcfg = load_json(os.path.join(kvdir, 'omnimcp.json'))
    cfg = {k: kcfg[k] for k in TOOLCHAIN if k in kcfg}
    cfg.update(load_json(os.path.join(ROOT, 'omnimcp.json')))
    cfg.update(load_json(os.path.join(vdir, 'omnimcp.json')))
    if 'jar_mods' in cfg:
        # Kirmod's paths (ModLoader-1.4.7.zip) are relative to Kirmod's version folder.
        cfg['jar_mods'] = {side: [os.path.relpath(os.path.join(kvdir, i), out) if isinstance(i, str) else i
                                  for i in items] for side, items in cfg['jar_mods'].items()}
    exclude = list(cfg.get('exclude') or [])
    for cls in patched_classes(patches):
        if cls not in exclude:
            exclude.append(cls)
    cfg['exclude'] = exclude
    cfg['sources'] = {'client': 'src'}
    cfg['libraries'] = {'client': 'kirmod/src'}
    cfg['patches'] = {'client': 'patches'}
    if os.path.isdir(resources):
        cfg['resources'] = {'client': 'resources'}
    with open(os.path.join(out, 'omnimcp.json'), 'w', encoding='utf-8') as fh:
        json.dump(cfg, fh, indent=2)
        fh.write('\n')
    print('Kirmod Extras for %s laid out in %s (%d reflected fields, %d methods; excluded: %s)'
          % (args.version, os.path.relpath(out, ROOT), nf, nm, ', '.join(exclude)))


if __name__ == '__main__':
    main()
