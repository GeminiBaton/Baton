#!/bin/sh

APP_HOME=$(CDPATH= cd -- "$(dirname -- "$0")" && pwd)
GRADLE_VERSION=8.10.2
GRADLE_DIST=gradle-$GRADLE_VERSION-bin
GRADLE_DIR=gradle-$GRADLE_VERSION
GRADLE_HOME=${GRADLE_USER_HOME:-$HOME/.gradle}/wrapper/dists/$GRADLE_DIR

GRADLE_BIN="$APP_HOME/.gradle/dist/$GRADLE_DIR/bin/gradle"
if [ ! -x "$GRADLE_BIN" ]; then
    GRADLE_BIN=$(find "$GRADLE_HOME" -type f -path "*/bin/gradle" -print -quit 2>/dev/null)
fi
if [ -z "$GRADLE_BIN" ]; then
    mkdir -p "$APP_HOME/.gradle/dist"
    if command -v curl >/dev/null 2>&1; then
        curl -fL "https://services.gradle.org/distributions/$GRADLE_DIST.zip" -o "$APP_HOME/.gradle/$GRADLE_DIST.zip"
    else
        wget -O "$APP_HOME/.gradle/$GRADLE_DIST.zip" "https://services.gradle.org/distributions/$GRADLE_DIST.zip"
    fi
    unzip -q -o "$APP_HOME/.gradle/$GRADLE_DIST.zip" -d "$APP_HOME/.gradle/dist"
    GRADLE_BIN="$APP_HOME/.gradle/dist/$GRADLE_DIR/bin/gradle"
fi

if [ -n "$JAVA_HOME" ]; then
    JAVACMD="$JAVA_HOME/bin/java"
    if [ ! -x "$JAVACMD" ]; then
        echo "ERROR: JAVA_HOME is set to an invalid directory: $JAVA_HOME" >&2
        exit 1
    fi
else
    JAVACMD=java
    if ! command -v java >/dev/null 2>&1; then
        echo "ERROR: JAVA_HOME is not set and no 'java' command could be found in your PATH." >&2
        exit 1
    fi
fi

exec "$GRADLE_BIN" "$@"
