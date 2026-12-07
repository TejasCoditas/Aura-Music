#!/usr/bin/env bash
# Decides the next semantic version from commit messages since the latest v* tag.
#
# Keywords (matched case-insensitively on commit subject/body; highest bump wins):
#   major: "BREAKING CHANGE", "breaking:", or a "!" before the colon (feat!: ...), or "[release major]"
#   minor: subject starts with feat / feature / add / new / implement, or "[release minor]"
#   patch: subject starts with fix / bug / hotfix / patch / perf / refactor / improve / update / revert, or "[release patch]"
# Skip: "[skip release]" / "[skip ci]" in any commit, or no keyword matched -> no release.
#
# Outputs (to $GITHUB_OUTPUT if set, else stdout): release=true|false, version=X.Y.Z, previous_tag, bump
set -euo pipefail

last_tag=$(git tag --list 'v[0-9]*' --sort=-v:refname | head -n1 || true)
if [ -n "$last_tag" ]; then
  range="${last_tag}..HEAD"; base="${last_tag#v}"
else
  range="HEAD"; base="0.0.0"
fi

subjects=$(git log --format='%s' $range)
bodies=$(git log --format='%B' $range)
head_msg=$(git log -1 --format='%B')

emit() { if [ -n "${GITHUB_OUTPUT:-}" ]; then echo "$1" >> "$GITHUB_OUTPUT"; else echo "$1"; fi; }

if [ -z "$subjects" ] || echo "$head_msg" | grep -qiE '\[skip (release|ci)\]'; then
  emit "release=false"; emit "previous_tag=$last_tag"; exit 0
fi

# The commit being pushed must itself carry a release keyword; docs/ci/chore commits never ship,
# even if earlier unreleased fix/feat commits are still pending (they ship with the next keyword commit).
head_subject=$(git log -1 --format='%s')
if ! echo "$head_msg" | grep -qiE '\[release (major|minor|patch)\]|BREAKING[ -]CHANGE' \
   && ! echo "$head_subject" | grep -qiE '^([A-Za-z]+(\([^)]*\))?!:|(feat|feature|add|new|implement|fix|bug|hotfix|patch|perf|refactor|improve|update|revert)\b)'; then
  emit "release=false"; emit "previous_tag=$last_tag"; exit 0
fi

bump=""
if echo "$bodies" | grep -qiE 'BREAKING[ -]CHANGE|\[release major\]' || echo "$subjects" | grep -qE '^[A-Za-z]+(\([^)]*\))?!:'; then
  bump=major
elif echo "$bodies" | grep -qiE '\[release minor\]' || echo "$subjects" | grep -qiE '^(feat|feature|add|new|implement)\b'; then
  bump=minor
elif echo "$bodies" | grep -qiE '\[release patch\]' || echo "$subjects" | grep -qiE '^(fix|bug|hotfix|patch|perf|refactor|improve|update|revert)\b'; then
  bump=patch
fi

if [ -z "$bump" ]; then
  emit "release=false"; emit "previous_tag=$last_tag"; exit 0
fi

IFS=. read -r maj min pat <<< "$base"
case "$bump" in
  major) maj=$((maj+1)); min=0; pat=0 ;;
  minor) min=$((min+1)); pat=0 ;;
  patch) pat=$((pat+1)) ;;
esac
version="${maj}.${min}.${pat}"

emit "release=true"; emit "version=$version"; emit "bump=$bump"; emit "previous_tag=$last_tag"
