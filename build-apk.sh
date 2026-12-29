#!/data/data/com.termux/files/usr/bin/bash
set -e
cd "$(dirname "$0")"

export ANDROID_HOME="${ANDROID_HOME:-$HOME/android-sdk}"
export JAVA_HOME="$PREFIX/lib/jvm/java-17-openjdk"
echo "sdk.dir=$ANDROID_HOME" > local.properties

bash ./gradlew assembleDebug --no-daemon "$@"

APK="$PWD/app/build/outputs/apk/debug/app-debug.apk"
echo "APK: $APK"
if [ -d "$HOME/storage/downloads" ]; then
    cp "$APK" "$HOME/storage/downloads/UltronAI.apk"
    echo "Copied to Downloads/UltronAI.apk"
fi
