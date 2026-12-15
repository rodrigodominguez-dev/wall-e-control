#!/usr/bin/env bash
set -euo pipefail
bt="$ANDROID_HOME/build-tools/35.0.0"
api="$ANDROID_HOME/platforms/android-35/android.jar"
mkdir -p out/{classes,tests,dex}
javac --release 8 -d out/tests src/Protocol.java tests/Test.java
java -cp out/tests dev.reviva.robot.Test
javac --release 8 -encoding UTF-8 -classpath "$api" -d out/classes src/*.java
jar cf out/code.jar -C out/classes .
"$bt/d8" --lib "$api" --min-api 28 --output out/dex out/code.jar
"$bt/aapt2" link -I "$api" --manifest AndroidManifest.xml -o out/base.apk
zip -j out/base.apk out/dex/classes.dex
"$bt/zipalign" -f 4 out/base.apk out/aligned.apk
export PASS=$(openssl rand -hex 24)
keytool -genkeypair -alias beta -keystore out/test-$$.p12 -storepass:env PASS -keyalg RSA -keysize 2048 -validity 3650 -dname "CN=ReViva Test"
"$bt/apksigner" sign --ks out/test-$$.p12 --ks-pass env:PASS --out out/Wall-E.apk out/aligned.apk
"$bt/apksigner" verify --verbose out/Wall-E.apk
