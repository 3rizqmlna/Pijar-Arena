#!/bin/bash
set -euo pipefail
cd "$(dirname "$0")"
SDK=${ANDROID_HOME:-"$PWD/../sdk"}
BT=${BUILD_TOOLS:-"$SDK/build-tools/35.0.0"}
if [ ! -x "$BT/aapt2" ];then BT="$SDK/android-15";fi
JAR=$SDK/platforms/android-36/android.jar
if [ ! -e "$JAR" ];then JAR="$SDK/android-36/android.jar";fi
BUNDLETOOL=${BUNDLETOOL:-"$PWD/tmp/bundletool.jar"}
KEYDIR=${KEYDIR:-"$PWD/local-keys"}
test -f "$BUNDLETOOL" || { echo "Set BUNDLETOOL to bundletool-all-1.18.2.jar";exit 1; }
if [ "${1:-}" != "--built" ]; then bash build.sh;fi
work=$(mktemp -d "$PWD/tmp/module-XXXXXX")
trap 'rm -rf "$work"' EXIT
"$BT/aapt2" link --proto-format -o "$work/proto.zip" -I "$JAR" --manifest AndroidManifest.xml -0 tflite -0 wav -A assets tmp/res.zip
mkdir -p "$work/base"/{manifest,dex}
unzip -q "$work/proto.zip" -d "$work/base"
mv "$work/base/AndroidManifest.xml" "$work/base/manifest/"
cp tmp/pack/classes*.dex "$work/base/dex/"
cp -r tmp/pack/lib "$work/base/"
(cd "$work/base";zip -qr ../base.zip .)
echo '{"compression":{"uncompressedGlob":["assets/*.tflite","assets/*.wav"]}}' >"$work/cfg.json"
OUT="$PWD/tmp/Pijar-Arena-13.2.aab"
java -jar "$BUNDLETOOL" build-bundle --modules="$work/base.zip" --output="$OUT" --config="$work/cfg.json" --overwrite
java -m jdk.jartool/sun.security.tools.jarsigner.Main -keystore "$KEYDIR/pijar.p12" -storepass:file "$KEYDIR/pin" "$OUT" pijar
java -m jdk.jartool/sun.security.tools.jarsigner.Main -verify "$OUT"
java -jar "$BUNDLETOOL" validate --bundle="$OUT"
