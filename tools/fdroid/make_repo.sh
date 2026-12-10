#!/usr/bin/env bash
# Builds the fork's own F-Droid repository from signed release APKs.
#
#   tools/fdroid/make_repo.sh Supernova-Fork-v0.3.0-fork.3.apk [more.apk ...]
#
# The repository key and the settings live in $FDROID_WORK (default
# ~/fdroid-supernova), never inside this checkout: see tools/fdroid/README.md.
# The APKs keep the signature they were released with; fdroid only signs the index.
set -euo pipefail

ROOT=$(cd "$(dirname "$0")/../.." && pwd)
WORK=${FDROID_WORK:-$HOME/fdroid-supernova}
DEST=${FDROID_DEST:-$ROOT/docs/fdroid/repo}
FDROID=${FDROID:-fdroid}
URL=${FDROID_URL:-https://bezeza.github.io/Kilonova/fdroid/repo}

case "$(cd "$WORK" 2>/dev/null && pwd)/" in
  "$ROOT"/*) echo "FDROID_WORK must be outside the checkout, the key lives there" >&2; exit 1 ;;
esac
[ -f "$WORK/config.yml" ] || { echo "No $WORK/config.yml. Run once: mkdir -p $WORK && cd $WORK && fdroid init --keystore keystore.p12" >&2; exit 1; }
command -v "$FDROID" >/dev/null || { echo "fdroid not found (pip install fdroidserver)" >&2; exit 1; }
[ -n "${ANDROID_HOME:-}" ] || { echo "Set ANDROID_HOME (apksigner and aapt come from build-tools)" >&2; exit 1; }

# The repository's own settings, written after the generated ones; re-run safe.
sed -i '/^# --- supernova fork ---$/,$d' "$WORK/config.yml"
cat >> "$WORK/config.yml" <<CFG
# --- supernova fork ---
repo_url: $URL
repo_name: "Kilonova"
repo_description: "Releases of Kilonova, a fork of Supernova (github.com/bezeza/Kilonova)."
repo_icon: icon.png
CFG

mkdir -p "$WORK/metadata" "$WORK/repo/icons"
cp "$ROOT"/tools/fdroid/metadata/*.yml "$WORK/metadata/"
# fdroid reads repo_icon relative to $WORK and copies it into repo/icons itself.
cp "$ROOT/fastlane/metadata/android/en-US/images/icon.png" "$WORK/icon.png"
for apk in "$@"; do cp "$apk" "$WORK/repo/"; done

( cd "$WORK" && "$FDROID" update -c && "$FDROID" update )

mkdir -p "$DEST"
rsync -a --delete "$WORK/repo/" "$DEST/"
echo "Repository written to $DEST ($(du -sh "$DEST" | cut -f1))"
