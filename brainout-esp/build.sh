#!/usr/bin/env bash
# Build brainout-esp.jar (agent + one-click launcher). Requires JDK 9+.
# Finds JDK via $JAVA_HOME, PATH, or standard install dirs.
set -e

cd "$(dirname "$0")"

JAVAC=""
JAR=""

# 1) JAVA_HOME
if [ -n "$JAVA_HOME" ] && [ -x "$JAVA_HOME/bin/javac" ]; then
    JAVAC="$JAVA_HOME/bin/javac"
    JAR="$JAVA_HOME/bin/jar"
fi

# 2) PATH
if [ -z "$JAVAC" ] && command -v javac >/dev/null 2>&1; then
    JAVAC="javac"
    JAR="jar"
fi

# 3) standard install dirs
if [ -z "$JAVAC" ]; then
    for d in \
        /usr/lib/jvm/* \
        /usr/java/* \
        /usr/local/jdk-* \
        /opt/java/* \
        /opt/jdk-* \
        "$HOME/.jdks"/* \
        "$HOME/.sdkman/candidates/java"/* \
        "$HOME/.java"/* \
        /Library/Java/JavaVirtualMachines/*/Contents/Home; do
        if [ -x "$d/bin/javac" ]; then
            JAVAC="$d/bin/javac"
            JAR="$d/bin/jar"
            break
        fi
    done
fi

if [ -z "$JAVAC" ]; then
    echo "ERROR: JDK not found." >&2
    echo "Set JAVA_HOME to the JDK folder (e.g. export JAVA_HOME=/usr/lib/jvm/jdk-27)" >&2
    echo "or add its bin/ to PATH." >&2
    exit 1
fi

echo "Using: $JAVAC"

OUT=out
rm -rf "$OUT"
mkdir -p "$OUT"

echo "Compiling..."
"$JAVAC" --add-modules jdk.attach -encoding UTF-8 -d "$OUT" $(find src -name '*.java')

echo "Packaging..."
{
  echo "Premain-Class: brainout.esp.Agent"
  echo "Agent-Class: brainout.esp.Agent"
  echo "Main-Class: brainout.esp.QuickRun"
  echo "Can-Redefine-Classes: true"
  echo "Can-Retransform-Classes: true"
} > "$OUT/manifest.txt"

"$JAR" cfm brainout-esp.jar "$OUT/manifest.txt" -C "$OUT" .

echo "Done: brainout-esp.jar"
echo "Keep config.properties next to the jar. See README.md for usage."
