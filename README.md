# CONTAINMENT PROTOCOL

**Minecraft Java 1.20.1 · Fabric · v0.1.0 Foundation**

Кооперативный survival-horror о группе исследователей, отправленных в закрытые биологические комплексы за ценными образцами.

## Что уже заложено в Foundation

- Fabric-мод с разделением common/client source sets.
- Серверная система состояния экспедиции: `IDLE`, `PREPARATION`, `DEPLOYMENT`, `EXPLORATION`, `EXTRACTION`, `RESULTS`, `TEAM_WIPE`.
- Сохраняемое состояние мира через `PersistentState`.
- Общий баланс и квота команды.
- Регистрация первых биологических образцов.
- Команды `/cp` для администрирования и тестирования.
- Серверный HUD через action bar.
- Базовая регистрация игроков и обработка входа/выхода.
- Скелет архитектуры для будущих систем монстров, контрактов, событий и комплексов.

## Требования

- JDK 17
- Gradle 8.x (проект использует Fabric Loom 1.6)
- Minecraft 1.20.1

## Сборка

```bash
gradle build
```

Готовый мод появится в `build/libs/containment-protocol-0.1.0.jar`.

## Установка

1. Установить Fabric Loader для Minecraft 1.20.1.
2. Установить Fabric API 0.92.2+1.20.1.
3. Скопировать JAR в папку `mods`.
4. Запустить игру.

## Команды

Все команды доступны операторам (permission level 2).

| Команда | Назначение |
|---|---|
| `/cp status` | Состояние экспедиции, баланс и квота |
| `/cp start` | Начать тестовую экспедицию |
| `/cp explore` | Перевести команду в фазу исследования |\n| `/cp extract` | Завершить исследование и перейти к результатам |
| `/cp reset` | Сбросить состояние экспедиции |
| `/cp quota set <amount>` | Установить командную квоту |
| `/cp money add <amount>` | Добавить деньги в общий баланс |
| `/cp money set <amount>` | Установить общий баланс |
| `/cp sample add <sample_id> [count]` | Добавить образцы в командный груз |
| `/cp sample sell` | Продать все собранные образцы |

Допустимые ID образцов: `tissue`, `blood`, `parasite`, `organ`, `infected_core`, `primary_culture`.

## Важное ограничение v0.1

Это фундамент систем, а не готовая игра: пока нет полноценной лаборатории, монстров, процедурной генерации, кастомных экранов и системы переноса игроков между измерениями/комплексами. Следующий этап — интерактивный терминал базы, реальная подготовка экипировки и первая тестовая лаборатория.

## Структура

```text
src/
  main/java/ru/containmentprotocol/
    ContainmentProtocol.java
    command/ModCommands.java
    data/ProtocolState.java
    economy/SampleRegistry.java
    item/ModItems.java
    expedition/ExpeditionPhase.java
  client/java/ru/containmentprotocol/client/
    ContainmentProtocolClient.java
```
