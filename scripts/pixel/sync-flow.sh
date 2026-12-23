#!/usr/bin/env bash
# Bring the newest stable Flow release into Pixflow.
#
#   scripts/pixel/sync-flow.sh              newest release, merged on a new branch sync/flow-<tag>
#   scripts/pixel/sync-flow.sh --tag v3.1.0 that release
#   scripts/pixel/sync-flow.sh --ref REF    any local commit (to rehearse a merge)
#   scripts/pixel/sync-flow.sh --continue   finish after you resolved the conflicts and ran `git add`
#
# Exit status: 0 merged or nothing to do, 3 conflicts left for a person (listed on stdout; the merge
# stays open). It never pushes, never creates tags, and builds nothing.
#
# The result is ONE commit on top of the current branch, not a two-parent merge: GitHub refuses a
# workflow token's push when it contains commits that edit .github/workflows, and Flow's history has
# many. The commit's "Flow-Commit:" line records what was merged; the next run reads it back and
# grafts it in locally, so git still sees the right common ancestor.
set -euo pipefail
export PYTHONDONTWRITEBYTECODE=1

FLOW_URL=${FLOW_URL:-https://github.com/Flow-Tube/Flow}
TAG_PATTERN='^v[0-9]+(\.[0-9]+)+$'
cd "$(git -C "$(dirname "${BASH_SOURCE[0]}")" rev-parse --show-toplevel)"
state=$(git rev-parse --git-path pixflow-sync)

say() { echo "sync-flow: $*"; }
die() { echo "sync-flow: $*" >&2; exit 1; }
output() { if [ -n "${GITHUB_OUTPUT:-}" ]; then echo "$1=$2" >> "$GITHUB_OUTPUT"; fi; }

newest_release() {
  local tags
  # Published releases first (skips prereleases and drafts); plain tags if the API can't be reached.
  tags=$(gh api 'repos/Flow-Tube/Flow/releases?per_page=100' \
    --jq '.[] | select((.prerelease or .draft) | not) | .tag_name' 2>/dev/null) ||
    tags=$(git ls-remote --tags --refs "$FLOW_URL" 'v*' | sed 's|.*refs/tags/||')
  grep -E "$TAG_PATTERN" <<< "$tags" | sort -V | tail -n 1
}

# Re-attach the Flow commit that the last sync recorded (see the note at the top).
graft_last_sync() {
  local commit flow parents
  commit=$(git log -1 --format=%H --grep='^Flow-Commit: [0-9a-f]\{40\}$')
  [ -n "$commit" ] || return 0
  flow=$(git show -s --format=%B "$commit" | sed -n 's/^Flow-Commit: \([0-9a-f]\{40\}\)$/\1/p' | tail -n 1)
  git cat-file -e "$flow^{commit}" 2>/dev/null || git fetch -q --no-tags "$FLOW_URL" "$flow"
  git merge-base --is-ancestor "$flow" "$commit" && return 0
  read -ra parents <<< "$(git show -s --format=%P "$commit")"
  git replace -f --graft "$commit" "${parents[@]}" "$flow"
}

finish() {
  local name flow tree commit left
  read -r name flow < "$state"
  left=$(git diff --name-only --diff-filter=U)
  if [ -n "$left" ]; then
    say "these files need a person:"
    echo "$left"
    output status conflict
    if [ -n "${CONFLICTS_FILE:-}" ]; then echo "$left" > "$CONFLICTS_FILE"; fi
    exit 3
  fi
  python3 scripts/pixel/pixelize.py
  git add -u
  # `git diff --check` fails on any whitespace nit; only leftover markers matter here.
  left=$(git diff --cached --check HEAD | grep 'leftover conflict marker' || true)
  [ -z "$left" ] || die "conflict markers left: $left"
  git diff --cached --quiet HEAD -- .github || die ".github changed; the merge must keep Pixflow's"
  tree=$(git write-tree)
  commit=$(git commit-tree "$tree" -p HEAD -F - <<EOF
Merge Flow $name

Flow by A-EDev and contributors, GPL-3.0: $FLOW_URL

Flow-Release: $name
Flow-Commit: $flow
EOF
  )
  git merge --quit
  git update-ref -m "sync-flow: $name" HEAD "$commit"
  rm -f "$state"
  say "Flow $name is merged as $commit"
  output status merged
  output sha "$commit"
}

name='' ref=''
case "${1:-}" in
  '') ;;
  --tag) name=${2:?tag missing} ;;
  --ref) ref=${2:?ref missing} ;;
  --continue)
    [ -f "$state" ] || die "no sync in progress"
    finish
    exit 0
    ;;
  *) die "unknown option $1" ;;
esac

[ "$(git rev-parse --is-shallow-repository)" = false ] || die "needs the full history (git fetch --unshallow)"
[ -z "$(git status --porcelain --untracked-files=no)" ] || die "commit or stash your changes first"

if [ -n "$ref" ]; then
  flow=$(git rev-parse --verify --end-of-options "$ref^{commit}")
  name=test-${flow:0:9}
else
  [ -n "$name" ] || name=$(newest_release)
  [[ $name =~ $TAG_PATTERN ]] || die "not a stable release tag: '$name'"
  # Into a private ref, so Flow's tags never land among ours.
  git fetch -q --no-tags "$FLOW_URL" "+refs/tags/$name:refs/flow/$name"
  flow=$(git rev-parse --verify "refs/flow/$name^{commit}")
fi
output tag "$name"

graft_last_sync
if git merge-base --is-ancestor "$flow" HEAD; then
  say "already on Flow $name"
  output status current
  exit 0
fi

git checkout -q -B "sync/flow-$name"
echo "$name $flow" > "$state"
git merge --no-ff --no-commit "$flow" > /dev/null || [ -f "$(git rev-parse --git-path MERGE_HEAD)" ] || die "git merge failed"
say "$(git diff --name-only --diff-filter=U | wc -l) file(s) conflicted before automatic fixes"

# Ours, whole: Flow's workflows must never run here, and these documents are Pixflow's.
ours=(.github README.md CONTRIBUTING.md CODE_OF_CONDUCT.md privacy.md app/src/main/assets/changelog)
git rm -rqf --ignore-unmatch -- "${ours[@]}"
git checkout -q HEAD -- "${ours[@]}"
# Flow's store page, screenshots and release notes: new files there would otherwise come back.
git rm -rqf --ignore-unmatch -- Assets fastlane release-notes.md
# Files Pixflow deleted stay deleted.
git status --porcelain=v1 -z | while IFS= read -r -d '' row; do
  if [ "${row:0:2}" = DU ]; then git rm -q -- "${row:3}"; echo "stays deleted: ${row:3}"; fi
done
python3 scripts/pixel/sync-merge.py
finish
