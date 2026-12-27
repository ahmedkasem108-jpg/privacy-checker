#!/bin/bash
# بناء APK لتطبيق «فاحص الخصوصية» من غير gradle.
# الاستخدام: ./build.sh
set -e

JH=/tmp/jdk/jdk-17.0.21.1+2
SDK=/tmp/asdk
BT=$SDK/build-tools/35.0.0
PLATFORM=$SDK/platforms/android-35/android.jar
PROJ=/workspace/privacycheck
OUT=${OUT:-/tmp/build/out}
KS=$PROJ/keystore/privacycheck.jks
KSPASSFILE=$PROJ/keystore/keystore-password.txt
VERSION_NAME=${VERSION_NAME:-1.0}
VERSION_CODE=${VERSION_CODE:-1}

rm -rf "$OUT"
mkdir -p "$OUT/gen" "$OUT/classes" "$OUT/dex"

echo "[1/7] aapt2 compile"
"$BT/aapt2" compile --dir "$PROJ/app/res" -o "$OUT/res.zip"

echo "[2/7] aapt2 link"
"$BT/aapt2" link \
  -o "$OUT/base.apk" \
  -I "$PLATFORM" \
  --manifest "$PROJ/app/AndroidManifest.xml" \
  -R "$OUT/res.zip" \
  --java "$OUT/gen" \
  --min-sdk-version 26 \
  --target-sdk-version 34 \
  --version-code "$VERSION_CODE" \
  --version-name "$VERSION_NAME" \
  --auto-add-overlay

echo "[3/7] javac"
"$JH/bin/javac" -encoding UTF-8 -source 8 -target 8 -nowarn \
  -bootclasspath "$PLATFORM" \
  -d "$OUT/classes" \
  $(find "$PROJ/app/src" "$OUT/gen" -name '*.java')

echo "[4/7] d8"
find "$OUT/classes" -name '*.class' > "$OUT/classlist.txt"
"$BT/d8" --lib "$PLATFORM" --min-api 26 --release \
  --output "$OUT/dex" @"$OUT/classlist.txt"

echo "[5/7] zip dex into apk"
cp "$OUT/base.apk" "$OUT/unsigned.apk"
( cd "$OUT/dex" && zip -q "$OUT/unsigned.apk" classes.dex )

echo "[6/7] zipalign"
"$BT/zipalign" -p -f 4 "$OUT/unsigned.apk" "$OUT/aligned.apk"

echo "[7/7] sign"
if [ ! -f "$KS" ]; then
  echo "!! مفيش keystore — شغّل make-keystore.sh الأول"
  exit 1
fi
KSPASS=$(cat "$KSPASSFILE")
"$BT/apksigner" sign \
  --ks "$KS" --ks-key-alias privacycheck \
  --ks-pass "pass:$KSPASS" --key-pass "pass:$KSPASS" \
  --v1-signing-enabled true --v2-signing-enabled true --v3-signing-enabled true \
  --out "$OUT/PrivacyChecker-$VERSION_NAME.apk" "$OUT/aligned.apk"

echo "تم: $OUT/PrivacyChecker-$VERSION_NAME.apk"