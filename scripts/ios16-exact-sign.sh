#!/bin/sh
# Re-sign a Music Assistant iOS IPA with the exact TrollStore application-identifier.
# Usage: sign-exact.sh <input.ipa> <output.ipa>
set -e
IN="$1"
OUT="$2"
[ -f "$IN" ] || { echo "missing input: $IN" >&2; exit 1; }
[ -n "$OUT" ] || { echo "usage: sign-exact.sh <input.ipa> <output.ipa>" >&2; exit 1; }
command -v ldid >/dev/null 2>&1 || { echo "ldid not found (build it: see SKILL.md)" >&2; exit 1; }

DIR=$(mktemp -d)
trap 'rm -rf "$DIR"' EXIT
unzip -q "$IN" -d "$DIR"
APP=$(ls -d "$DIR"/Payload/*.app | head -1)
EXE=$(python3 - "$APP" <<'PY'
import os, plistlib, sys
app = sys.argv[1]
info = plistlib.load(open(os.path.join(app, "Info.plist"), "rb"))
print(os.path.join(app, info["CFBundleExecutable"]))
PY
)
ldid -S"$(dirname "$0")/ios16-exact-entitlements.plist" "$EXE"
ldid -e "$EXE" | grep -q "TROLLTROLL.io.music-assistant.mobile-client" || {
    echo "exact application-identifier missing after signing" >&2
    exit 1
}
rm -f "$OUT"
(cd "$DIR" && zip -qry "$OUT" Payload)
echo "signed: $OUT"
