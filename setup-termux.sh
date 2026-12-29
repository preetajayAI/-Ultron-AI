#!/data/data/com.termux/files/usr/bin/bash
# One-time setup: Java, aapt2, Android SDK.
set -e

pkg update -y
pkg upgrade -y
pkg install -y openjdk-17 aapt2 wget unzip

export ANDROID_HOME="$HOME/android-sdk"
export JAVA_HOME="$PREFIX/lib/jvm/java-17-openjdk"

if [ ! -x "$ANDROID_HOME/cmdline-tools/latest/bin/sdkmanager" ]; then
    mkdir -p "$ANDROID_HOME/cmdline-tools"
    tmp="$(mktemp -d)"
    wget -O "$tmp/tools.zip" https://dl.google.com/android/repository/commandlinetools-linux-11076708_latest.zip
    unzip -q "$tmp/tools.zip" -d "$tmp"
    mv "$tmp/cmdline-tools" "$ANDROID_HOME/cmdline-tools/latest"
    rm -rf "$tmp"
fi

SDKMANAGER="$ANDROID_HOME/cmdline-tools/latest/bin/sdkmanager"
yes | bash "$SDKMANAGER" --licenses > /dev/null || true
bash "$SDKMANAGER" "platforms;android-34" "build-tools;34.0.0"

# The aapt2 that Gradle downloads is for x86 PCs, so use Termux's.
mkdir -p "$HOME/.gradle"
touch "$HOME/.gradle/gradle.properties"
sed -i '/^android.aapt2FromMavenOverride=/d' "$HOME/.gradle/gradle.properties"
printf '\nandroid.aapt2FromMavenOverride=%s/bin/aapt2\n' "$PREFIX" >> "$HOME/.gradle/gradle.properties"

echo "Setup complete. Now run: bash build-apk.sh"
