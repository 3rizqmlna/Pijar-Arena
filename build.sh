#!/bin/bash
set -euo pipefail
cd "$(dirname "$0")"
SDK=${ANDROID_HOME:-"$PWD/../sdk"}
BT=${BUILD_TOOLS:-"$SDK/build-tools/35.0.0"}
if [ ! -x "$BT/aapt2" ];then BT="$SDK/android-15";fi
JAR=$SDK/platforms/android-36/android.jar
if [ ! -e "$JAR" ];then JAR="$SDK/android-36/android.jar";fi
mkdir -p tmp/pack tmp/classes
find tmp/classes -name '*.class' -delete
"$BT/aapt2" compile --dir res -o tmp/res.zip
"$BT/aapt2" link -o tmp/base.apk -I "$JAR" --manifest AndroidManifest.xml -0 tflite -0 wav -A assets tmp/res.zip
java -m jdk.compiler/com.sun.tools.javac.Main -encoding UTF-8 -source 8 -target 8 -bootclasspath "$JAR" -classpath "$BT/core-lambda-stubs.jar:lib/qr.jar:lib/litert-api.jar:lib/litert.jar:lib/checker.jar" -d tmp/classes src/id/pijar/game/*.java
"$BT/d8" --release --min-api 26 --lib "$JAR" --classpath lib/checker.jar --output tmp/pack tmp/classes/id/pijar/game/*.class lib/{qr,litert-api,litert}.jar
unzip -qo lib/litert.aar 'jni/*/*.so' -d tmp/pack
(cd tmp/pack; mv -f jni libNew; mkdir -p lib; cp -r libNew/. lib/; rm -r libNew; zip -q ../base.apk classes.dex lib/*/*.so)
"$BT/zipalign" -f -P 16 4 tmp/base.apk tmp/aligned.apk
KEYDIR=${KEYDIR:-"$PWD/local-keys"}
if [ ! -e "$KEYDIR/pijar.p12" ]; then
 umask 077
 mkdir -p "$KEYDIR"
 openssl rand -hex 26 > "$KEYDIR/pin"
 keytool -genkeypair -alias pijar -storetype PKCS12 -keystore "$KEYDIR/pijar.p12" -keyalg RSA -keysize 3072 -validity 9125 -storepass:file "$KEYDIR/pin" -dname 'CN=Pijar Local Game, OU=Pijar'
fi
"$BT/apksigner" sign --ks "$KEYDIR/pijar.p12" --ks-pass "file:$KEYDIR/pin" --v4-signing-enabled false --out tmp/Pijar-Arena-13.0.apk tmp/aligned.apk
"$BT/apksigner" verify --verbose tmp/Pijar-Arena-13.0.apk
"$BT/aapt" dump badging tmp/Pijar-Arena-13.0.apk
ls -lh tmp/Pijar-Arena-13.0.apk
