#!/usr/bin/env bash
# Tags the most recent commit (HEAD) for release, with the tag the workflow expects:
#
#     ci/tag.sh            -> v1.6, or v1.6-build2, v1.6-build3... if v1.6 is already taken
#
# The version is Extras', from new KirPlugin("Kirmod Extras", "VERSION", ...) in mod_KirmodExtras.java.
# Tags on GitHub (origin) count as taken too, so a rebuild never reuses one. The tag is only created locally:
# the release and Modrinth jobs run once it is on GitHub (git push origin TAG).
set -euo pipefail
cd "$(dirname "$0")/.."

version=$(sed -n 's/.*new KirPlugin("Kirmod Extras", "\([^"]*\)".*/\1/p' src/net/minecraft/src/mod_KirmodExtras.java | sort -u)
[ -n "$version" ] || { echo "tag: no plugin version in mod_KirmodExtras.java" >&2; exit 1; }
# One PLUGIN line per //#if branch: they must all carry the same version.
[ "$(wc -l <<<"$version")" -eq 1 ] || { echo "tag: the version branches in mod_KirmodExtras.java disagree: $(echo $version)" >&2; exit 1; }

head=$(git rev-parse --short HEAD)
if existing=$(git tag --points-at HEAD --list 'v*') && [ -n "$existing" ]; then
    echo "tag: $head is already tagged: $existing" >&2
    exit 1
fi
if [ -n "$(git status --porcelain --untracked-files=no)" ]; then
    echo "tag: warning: there are uncommitted changes; the tag is on $head without them" >&2
fi

# Every tag of this version, here and on origin (if it can be reached).
taken=$( { git tag --list "v$version" "v$version-build*"
           git ls-remote --tags --refs origin "v$version" "v$version-build*" 2>/dev/null | sed 's|.*refs/tags/||'
         } | sort -u)

if ! grep -qx "v$version" <<<"$taken"; then
    tag="v$version"
else
    last=$( { grep -o -- "-build[0-9]*$" <<<"$taken" || true; } | tr -dc '0-9\n' | sort -n | tail -n1)
    tag="v$version-build$(( ${last:-1} + 1 ))"
fi

label=$(python3 ci/modrinth.py --tag "$tag" --label)  # the workflow's own check of the tag
git tag -a "$tag" -m "Kirmod Extras $label" HEAD
echo "Tagged $head ($(git log -1 --format=%s HEAD)) as $tag: Kirmod Extras $label"
