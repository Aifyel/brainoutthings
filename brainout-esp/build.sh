#!/usr/bin/env bash
# Build brainout-esp.jar (agent + injector) using the JDK on PATH.
# Requires JDK 9+ (the runtime injector uses the jdk.attach module).
set -e

cd "$(dirname "$0")"

OUT=out
rm -rf "$OUT"
mkdir -p "$OUT"

echo "Compiling..."
javac --add-modules jdk.attach -d "$OUT" $(find src -name '*.java')

echo "Packaging..."
{
  echo "Premain-Class: brainout.esp.Agent"
  echo "Agent-Class: brainout.esp.Agent"
  echo "Main-Class: brainout.esp.QuickRun"
  echo "Can-Redefine-Classes: true"
  echo "Can-Retransform-Classes: true"
} > "$OUT/manifest.txt"

jar cfm brainout-esp.jar "$OUT/manifest.txt" -C "$OUT" .

echo "Done: brainout-esp.jar"
echo "Keep config.properties next to the jar. See README.md for usage."
