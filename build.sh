#!/usr/bin/env bash
# Build Silent Chat from pinned upstream + our patches. Everything secret comes from env.
set -euo pipefail

PIN="4a0740dc2a41e53bbb563eee9dafdcf3999bb8d7"
UPSTREAM="https://github.com/TelegramMessenger/Telegram-Android.git"
APP_PACKAGE_NAME="com.eiad.silentchat"

for v in TG_API_ID TG_API_HASH GOOGLE_SERVICES_JSON_B64 RELEASE_KEYSTORE_B64 \
         RELEASE_STORE_PASSWORD RELEASE_KEY_ALIAS RELEASE_KEY_PASSWORD; do
  if [ -z "${!v:-}" ]; then echo "missing env var: $v" >&2; exit 1; fi
done

ROOT="$(cd "$(dirname "$0")" && pwd)"
SRC="$ROOT/build-src"
rm -rf "$SRC"
git init -q "$SRC"
cd "$SRC"
git remote add origin "$UPSTREAM"
git fetch -q --depth 1 origin "$PIN"
git checkout -q FETCH_HEAD
git submodule update -q --init --recursive --depth 1

for p in "$ROOT"/patches/*.patch; do
  echo "applying $(basename "$p")"
  patch -p1 --forward --batch < "$p"
done

cp -R "$ROOT"/overlay/. .

python3 "$ROOT"/scripts/make_icons.py .

sed -i "s|^APP_PACKAGE=.*|APP_PACKAGE=$APP_PACKAGE_NAME|" gradle.properties
sed -i 's|<string name="AppName">Telegram</string>|<string name="AppName">Silent Chat</string>|' \
  TMessagesProj/src/main/res/values/strings.xml

# Version comes from version.env so the binary and the published source always agree.
if [ -f "$ROOT/version.env" ]; then
  # shellcheck disable=SC1091
  . "$ROOT/version.env"
  sed -i "s|^APP_VERSION_NAME=.*|APP_VERSION_NAME=$APP_VERSION_NAME|" gradle.properties
  sed -i "s|^APP_VERSION_CODE=.*|APP_VERSION_CODE=$APP_VERSION_CODE|" gradle.properties
  echo "building $APP_VERSION_NAME (APP_VERSION_CODE=$APP_VERSION_CODE)"
fi
sed -i "s|public static int APP_ID = 4;|public static int APP_ID = $TG_API_ID;|" \
  TMessagesProj/src/main/java/org/telegram/messenger/BuildVars.java
sed -i "s|014b35b6184100b085b0d0572f9b5103|$TG_API_HASH|" \
  TMessagesProj/src/main/java/org/telegram/messenger/BuildVars.java

printf '%s' "$GOOGLE_SERVICES_JSON_B64" | base64 -d > google-services.json
# Upstream ships TMessagesProj_App/google-services.json (Telegram's own Firebase project,
# package org.telegram.messenger). The google-services plugin prefers the module-level file,
# so replace it too or the build fails with 'No matching client found'.
cp google-services.json TMessagesProj_App/google-services.json
printf '%s' "$RELEASE_KEYSTORE_B64" | base64 -d > TMessagesProj/config/release.keystore

{
  echo "RELEASE_STORE_PASSWORD=$RELEASE_STORE_PASSWORD"
  echo "RELEASE_KEY_ALIAS=$RELEASE_KEY_ALIAS"
  echo "RELEASE_KEY_PASSWORD=$RELEASE_KEY_PASSWORD"
} >> gradle.properties

./gradlew :TMessagesProj_App:assembleAfatRelease --no-daemon --stacktrace

OUT="$ROOT/out"
mkdir -p "$OUT"
find TMessagesProj_App/build/outputs/apk -name '*.apk' -exec cp {} "$OUT"/ \;
# The source tarball is published next to the APK, so it must not carry secrets.
# Restore the upstream files the build injected values into, and never pack the
# keystore or the Firebase config.
git checkout -- TMessagesProj/src/main/java/org/telegram/messenger/BuildVars.java gradle.properties
rm -f TMessagesProj/config/release.keystore google-services.json TMessagesProj_App/google-services.json

tar czf "$OUT/silent-chat-source.tar.gz" \
  --exclude=./.git --exclude=./build --exclude=./.gradle --exclude='*/build' \
  --exclude=./TMessagesProj/config/release.keystore --exclude=./google-services.json \
  --exclude=./TMessagesProj_App/google-services.json .
cd "$OUT"
sha256sum ./* > SHA256SUMS.txt
ls -la
