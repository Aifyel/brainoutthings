#!/bin/sh
cd "$(dirname "$0")"
if [ ! -f brainout-esp.jar ]; then
    echo "brainout-esp.jar not found - building first..."
    bash build.sh || {
        echo
        echo "Build failed. Make sure JDK 9+ is installed and java/javac are on PATH."
        exit 1
    }
fi
java --add-modules jdk.attach -cp brainout-esp.jar brainout.esp.QuickRun config.properties
