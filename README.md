# Resource Unifier

NeoForge **1.21.1** мод, который унифицирует пересекающиеся базовые ресурсы тех-модов на канонические предметы и блоки `resource_unifier`.

## Установка

1. Установите [NeoForge](https://neoforge.net/) для Minecraft 1.21.1 (loader 21.1.x).
2. Скопируйте `resource_unifier-1.0.0.jar` в папку `mods/` вашей сборки.
3. Запустите игру / сервер.

Сборка из исходников:

```text
./gradlew build
```

Готовый jar: `build/libs/resource_unifier-1.0.0.jar`.

## Материалы

tin, lead, uranium, nickel, silver, aluminum (product-only; боксит не унифицируется), steel / bronze / electrum (product-only сплавы).

## Важно

- Автомиграция при установке **выключена** — только команды оператора.
- Перед apply-миграцией нужно подтверждение бэкапа (подтверждение ≠ создание бэкапа).
- Cancel ≠ rollback.
- AE2 / InfiniteStorageCell и Mekanism QIO **не** заявлены как поддерживаемые хранилища.

## Лицензия

MIT — см. `LICENSE`.
