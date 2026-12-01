#!/usr/bin/env bash
# Build sem Gradle: aapt -> javac -> dx -> zipalign -> apksigner
# Requer (Ubuntu/Debian): aapt dalvik-exchange apksigner zipalign android-sdk-platform-23 openjdk
#
# Assinatura: defina KS_FILE, KS_PASS e KS_ALIAS para usar sua chave de release.
# Sem elas, é gerada uma chave de debug local (debug.jks, ignorada pelo git).
set -euo pipefail
cd "$(dirname "$0")"
SDK=${ANDROID_JAR:-/usr/lib/android-sdk/platforms/android-23/android.jar}
KS_FILE=${KS_FILE:-debug.jks}
KS_PASS=${KS_PASS:-android}
KS_ALIAS=${KS_ALIAS:-debug}

rm -rf build && mkdir -p build/gen build/obj
aapt package -f -m -J build/gen -M AndroidManifest.xml -S res -I "$SDK" -0 arsc -F build/app.unsigned.apk
javac -nowarn -Xlint:-options -source 8 -target 8 -bootclasspath "$SDK" -encoding UTF-8 \
  -d build/obj $(find src build/gen -name '*.java')
dalvik-exchange --dex --min-sdk-version=21 --output=build/classes.dex build/obj
(cd build && aapt add app.unsigned.apk classes.dex >/dev/null)
zipalign -f -p 4 build/app.unsigned.apk build/app.aligned.apk

if [ ! -f "$KS_FILE" ]; then
  echo "Gerando chave de debug em $KS_FILE"
  keytool -genkeypair -keystore "$KS_FILE" -alias "$KS_ALIAS" -keyalg RSA -keysize 2048 -validity 10000 \
    -storepass "$KS_PASS" -keypass "$KS_PASS" -dname "CN=Sticker Forge Debug" >/dev/null 2>&1
fi
apksigner sign --ks "$KS_FILE" --ks-pass "pass:$KS_PASS" --ks-key-alias "$KS_ALIAS" \
  --out build/StickerForge.apk build/app.aligned.apk
apksigner verify build/StickerForge.apk && echo "OK: build/StickerForge.apk"
