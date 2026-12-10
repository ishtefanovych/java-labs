# Лабораторна робота №2
## Збірка проєкту за допомогою Gradle та робота з Java Collections Framework

**Студент:** Штефанович Іван Миколайович
**Варіант:** 1 — Менеджер історії дій з обмеженням ємності

## Мета

Навчитися конфігурувати систему збірки Gradle (із використанням Version Catalogs),
застосовувати стандартні колекції Java та обробляти граничні випадки.

## Розрахунок варіанта

`V = N mod 3`, `N = 16` (порядковий номер у списку групи) → `V = 16 mod 3 = 1`.

## Структура проєкту

```
lab2/
├── build.gradle.kts
├── settings.gradle.kts
├── gradle
│   ├── libs.versions.toml          // Version Catalog
│   └── wrapper
└── src
    ├── main/java/ua/kpi/comsys/collections
    │   └── ActionHistoryManager.java
    └── test/java/ua/kpi/comsys/collections
        └── ActionHistoryManagerTest.java
```

## Gradle і Version Catalog

Версії та залежності описані в `gradle/libs.versions.toml`:

```toml
[versions]
junit = "5.11.4"

[libraries]
junit-bom = { module = "org.junit:junit-bom", version.ref = "junit" }
junit-jupiter = { module = "org.junit.jupiter:junit-jupiter" }
junit-platform-launcher = { module = "org.junit.platform:junit-platform-launcher" }
```

У `build.gradle.kts` вони підключаються через `libs`:

```kotlin
dependencies {
    testImplementation(platform(libs.junit.bom))
    testImplementation(libs.junit.jupiter)
    testRuntimeOnly(libs.junit.platform.launcher)
}
```

Сторонні бібліотеки для колекцій не використовуються, тільки `java.util.*`.

## Реалізація

Клас `ActionHistoryManager` зберігає дії в `Deque<String>` (реалізація `ArrayDeque`) і поле `maxCapacity`.

| Метод | Що робить |
|-------|-----------|
| `ActionHistoryManager(int maxCapacity)` | Задає ємність. Якщо `maxCapacity <= 0` — `IllegalArgumentException("maxCapacity must be greater than 0")` |
| `performAction(String action)` | Додає дію на початок. Для `null` або порожнього/пробільного рядка — `IllegalArgumentException("Action cannot be null or blank")`. Якщо історія переповнена, найстаріша дія видаляється з кінця |
| `undo()` | Видаляє і повертає найновішу дію (LIFO). Для порожньої історії повертає `null` |
| `peekRecentAction()` | Повертає найновішу дію без видалення. Для порожньої історії повертає `null` |
| `getHistory()` | Повертає копію історії від найновішої до найстарішої. Зміна копії не впливає на об'єкт |
| `getHistorySize()` | Кількість збережених дій |
| `clear()` | Повністю очищає історію |

Приклад:

```java
ActionHistoryManager manager = new ActionHistoryManager(3);
manager.performAction("a");
manager.performAction("b");
manager.performAction("c");
manager.performAction("d");

manager.getHistory();   // [d, c, b]  ("a" видалено, бо ємність 3)
manager.undo();         // "d"
manager.peekRecentAction(); // "c"
```

## Тестування

JUnit 5, 25 тестів. Покрито:

- конструктор: `0`, від'ємне число, мінімальна ємність `1`;
- `performAction`: `null`, `""`, `"   "`, порядок «найновіша перша», видалення найстарішої, ємність `1`, дублікати;
- `undo`: LIFO-порядок, порожня історія, повторний виклик після очищення історії;
- `peekRecentAction`: не видаляє елемент, порожня історія;
- `getHistory`: порожня історія, зміна поверненого списку не змінює історію;
- `getHistorySize` та `clear`: розмір ніколи не перевищує ємність, очищення, повторне використання після `clear`.

### Запуск

Потрібен JDK 21.

```bash
./gradlew build   # збірка разом з тестами
./gradlew test    # лише тести
```

На Windows замість `./gradlew` використовуйте `gradlew.bat`.

## Висновок

`ArrayDeque` дозволяє додавати й видаляти елементи з обох кінців за постійний час, тому він добре
підходить для історії з обмеженою ємністю. Version Catalog зберігає версії залежностей в одному
місці, і їх не потрібно дублювати в `build.gradle.kts`.
