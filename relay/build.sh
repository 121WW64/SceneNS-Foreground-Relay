#!/bin/sh
set -e
cd "$(dirname "$0")"

# Adjust these if your SDK paths differ.
ANDROID_JAR="${ANDROID_JAR:-${ANDROID_HOME:-/usr/lib/android-sdk}/platforms/android-34/android.jar}"
LIBXPOSED_AAR="${LIBXPOSED_AAR:-libxposed-api-101.0.0.aar}"
R8_JAR="${R8_JAR:-r8.jar}"
OUT="apk-out"

if [ ! -f "$ANDROID_JAR" ]; then
  echo "android.jar not found: $ANDROID_JAR" >&2
  exit 1
fi
if [ ! -f "$LIBXPOSED_AAR" ]; then
  echo "libxposed api aar not found: $LIBXPOSED_AAR" >&2
  echo "Download api-101.0.0.aar from Maven Central." >&2
  exit 1
fi
if [ ! -f "$R8_JAR" ]; then
  echo "r8.jar not found: $R8_JAR" >&2
  exit 1
fi

rm -rf build "$OUT"
mkdir -p build/classes "$OUT"
unzip -p "$LIBXPOSED_AAR" classes.jar > build/libxposed-api.jar

javac -source 8 -target 8 -cp "$ANDROID_JAR:build/libxposed-api.jar" \
  -d build/classes $(find src -name '*.java')

java -cp "$R8_JAR" com.android.tools.r8.D8 --min-api 26 \
  --lib "$ANDROID_JAR" --lib build/libxposed-api.jar \
  --output "$OUT" $(find build/classes -name '*.class')

AAPT2="${AAPT2:-aapt2}"
ZIPALIGN="${ZIPALIGN:-zipalign}"
APKSIGNER="${APKSIGNER:-apksigner}"

$AAPT2 link -o build/unsigned.apk -I "$ANDROID_JAR" --manifest AndroidManifest.xml
python3 - <<'PY'
import zipfile, os
src='build/unsigned.apk'; dst='build/unsigned2.apk'
with zipfile.ZipFile(src) as zin, zipfile.ZipFile(dst,'w',zipfile.ZIP_DEFLATED) as z:
    for i in zin.infolist():
        z.writestr(i, zin.read(i.filename))
    z.write('apk-out/classes.dex','classes.dex')
    for n in ['META-INF/xposed/java_init.list','META-INF/xposed/module.prop','META-INF/xposed/scope.list']:
        z.write(n,n)
PY
$ZIPALIGN -f 4 build/unsigned2.apk build/aligned.apk

if [ ! -f debug.keystore ]; then
  keytool -genkeypair -keystore debug.keystore -storepass android -keypass android \
    -alias androiddebugkey -dname 'CN=Android Debug,O=Android,C=US' \
    -keyalg RSA -keysize 2048 -validity 10000 >/dev/null 2>&1
fi
$APKSIGNER sign --ks debug.keystore --ks-pass pass:android --key-pass pass:android \
  --out SceneForegroundRelay.apk build/aligned.apk

cp SceneForegroundRelay.apk ../module/bin/SceneForegroundRelay.apk
chmod 0644 ../module/bin/SceneForegroundRelay.apk
echo "built SceneForegroundRelay.apk"
