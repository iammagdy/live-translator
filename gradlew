#!/bin/sh
# Minimal Gradle wrapper (no wrapper jar needed): downloads Gradle 8.7 once
# into ~/.gradle/wrapper/dists and runs it. Used by CI and by developers
# without a local Gradle install.
set -e
GRADLE_VERSION="8.7"
GRADLE_USER_HOME="${GRADLE_USER_HOME:-$HOME/.gradle}"
GRADLE_BIN="$GRADLE_USER_HOME/wrapper/dists/gradle-$GRADLE_VERSION/bin/gradle"
if [ ! -x "$GRADLE_BIN" ]; then
  echo "Downloading Gradle $GRADLE_VERSION..."
  mkdir -p "$GRADLE_USER_HOME/wrapper/dists"
  TMP_ZIP="$(mktemp).zip"
  if command -v curl >/dev/null 2>&1; then
    curl -L -o "$TMP_ZIP" "https://services.gradle.org/distributions/gradle-$GRADLE_VERSION-bin.zip"
  else
    wget -O "$TMP_ZIP" "https://services.gradle.org/distributions/gradle-$GRADLE_VERSION-bin.zip"
  fi
  unzip -q -o "$TMP_ZIP" -d "$GRADLE_USER_HOME/wrapper/dists"
  rm -f "$TMP_ZIP"
fi
exec "$GRADLE_BIN" "$@"
