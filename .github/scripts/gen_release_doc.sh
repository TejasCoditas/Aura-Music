#!/usr/bin/env bash
# Usage: gen_release_doc.sh <version> <previous_tag> <out_file>
# Builds release notes from commit subjects since the previous tag, grouped by keyword.
set -euo pipefail
version="$1"; prev="$2"; out="$3"
range="HEAD"; [ -n "$prev" ] && range="${prev}..HEAD"
log=$(git log --no-merges --format='%s' $range | grep -viE '\[skip (release|ci)\]' || true)

section() { # title, regex
  local items; items=$(echo "$log" | grep -iE "$2" || true)
  [ -n "$items" ] && { echo "### $1"; echo "$items" | sed 's/^/- /'; echo; } || true
}

{
  echo "# Aura v${version}"
  echo
  echo "Release Tags: [release, v${version}, android, kotlin, jetpack-compose]"
  echo
  echo "---"
  echo
  echo "## Changes"
  echo
  section "Breaking changes" '^[A-Za-z]+(\([^)]*\))?!:|breaking'
  section "Features" '^(feat|feature|add|new|implement)\b'
  section "Fixes" '^(fix|bug|hotfix|patch|revert)\b'
  section "Improvements" '^(perf|refactor|improve|update)\b'
  echo "## Install"
  echo "Download \`aura-music-v${version}-universal.apk\` below and verify it against the \`.sha256\` file."
} > "$out"
