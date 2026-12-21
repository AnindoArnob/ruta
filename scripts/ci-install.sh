#!/data/data/com.termux/files/usr/bin/bash
# Ruta CI watcher: poll the latest GitHub Actions run every 20s.
# On success: download the signed release APK to Downloads and
# root-install it on this device. On failure: print the failed log tail.
# Usage:
#   ci-install.sh            watch the newest run to completion
#   ci-install.sh <run-id>   watch a specific run
# Rule source: brain/android-and-builds.md (CI polling + root install).
# Owner decision 2026-12-14: after CI goes green the build is installed
# on the phone automatically, no manual install steps.
set -u

REPO_DIR="${RUTA_REPO:-$HOME/ruta}"
OUT_DIR="$HOME/storage/downloads/ruta-release-test"
TMP_APK="/data/local/tmp/ruta-latest.apk"
ARTIFACT="ruta-release-apk"

cd "$REPO_DIR" || exit 1

RUN_ID="${1:-}"
if [ -z "$RUN_ID" ]; then
  sleep 10
  RUN_ID=$(gh run list --limit 1 --json databaseId -q '.[0].databaseId')
fi
echo "watching run $RUN_ID"

# Poll every 20 seconds until the run completes. CI can fail in seconds,
# so never sleep longer than this between checks.
while true; do
  STATUS=$(gh run view "$RUN_ID" --json status,conclusion -q '"\(.status) \(.conclusion)"' 2>/dev/null || echo "unknown")
  echo "$(date +%H:%M:%S) $STATUS"
  case "$STATUS" in
    completed\ success) break ;;
    completed\ failure|completed\ cancelled)
      echo "RUN FAILED. Failed-step log tail:"
      gh run view "$RUN_ID" --log-failed 2>&1 | tail -60
      exit 1
      ;;
    completed\ *) echo "unexpected state: $STATUS"; exit 1 ;;
  esac
  sleep 20
done

mkdir -p "$OUT_DIR"
rm -f "$OUT_DIR/app-release.apk"
rm -f "$OUT_DIR"/*-release.apk
gh run download "$RUN_ID" -n "$ARTIFACT" -D "$OUT_DIR" || exit 1
APK="$OUT_DIR/app-universal-release.apk"
[ -f "$APK" ] || { echo "APK not found after download: $APK"; exit 1; }
echo "sha256: $(sha256sum "$APK" | cut -c1-16)"

# system_server cannot read the FUSE Downloads path, so stage the APK in
# /data/local/tmp, then root-install in place (keeps app data).
su -c "cp '$APK' $TMP_APK && chmod 644 $TMP_APK && pm install -r $TMP_APK" || exit 1
echo "INSTALLED OK: $APK"
