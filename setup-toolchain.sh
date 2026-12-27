#!/bin/bash
# بينزّل كل اللي محتاجينه للبناء (JDK + Android build-tools + platform) في /tmp/asdk و /tmp/jdk.
# شغّله مرة واحدة بعد أي إعادة بناء للبيئة، وبعدين ./build.sh
set -e
mkdir -p /tmp/dl /tmp/asdk/build-tools /tmp/asdk/platforms /tmp/jdk
cd /tmp/dl

[ -f jdk17.tar.gz ] || curl -sSL -o jdk17.tar.gz "https://api.adoptium.net/v3/binary/latest/17/ga/linux/x64/jdk/hotspot/normal/eclipse"
[ -f platform-35.zip ] || curl -sSL -o platform-35.zip https://dl.google.com/android/repository/platform-35_r02.zip
[ -f build-tools-35.zip ] || curl -sSL -o build-tools-35.zip https://dl.google.com/android/repository/build-tools_r35_linux.zip

[ -d /tmp/jdk/jdk-17.0.21.1+2 ] || tar xzf jdk17.tar.gz -C /tmp/jdk
[ -f /tmp/asdk/platforms/android-35/android.jar ] || { rm -rf /tmp/platx && unzip -q -o platform-35.zip -d /tmp/platx && cp -a /tmp/platx/android-35/. /tmp/asdk/platforms/android-35/ && rm -rf /tmp/platx; }
if [ ! -x /tmp/asdk/build-tools/35.0.0/aapt2 ]; then
  rm -rf /tmp/btx && unzip -q -o build-tools-35.zip -d /tmp/btx
  mv /tmp/btx/android-15 /tmp/asdk/build-tools/35.0.0
  rm -rf /tmp/btx
fi
echo "الأدوات جاهزة: /tmp/asdk + /tmp/jdk"