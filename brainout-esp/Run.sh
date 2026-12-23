#!/bin/sh
# Запуск без консоли не требуется — консоль просто показывается. Можно
# обернуть в двойной щелчок ярлыком (Linux/macOS).
cd "$(dirname "$0")"
if [ ! -f brainout-esp.jar ]; then
    echo "brainout-esp.jar не найден — сначала запусти build.sh"
    exit 1
fi
java --add-modules jdk.attach -cp brainout-esp.jar brainout.esp.QuickRun config.properties
