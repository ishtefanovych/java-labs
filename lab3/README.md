# Лабораторна робота №3
## Нескінченні потоки, Optional та Stream Gatherers

**Студент:** Штефанович Іван Миколайович
**Варіант:** 1 — Телеметрія IoT-пристроїв у реальному часі

## Мета

Опанувати нескінченні потоки (`Stream.generate`, `Stream.iterate`), керувати виконанням за допомогою
короткого замикання (`findFirst`, `dropWhile`, `limit`), безпечно працювати з `Optional` та
реалізувати власну проміжну операцію через `java.util.stream.Gatherer`.

## Розрахунок варіанта

`V = N mod 3`, `N = 16` (порядковий номер у списку групи) → `V = 16 mod 3 = 1`.

## Структура проєкту

```
lab3/
├── build.gradle.kts
├── settings.gradle.kts
├── gradle
│   ├── libs.versions.toml          // Version Catalog
│   └── wrapper
└── src
    ├── main/java/ua/kpi/comsys/streams
    │   ├── SensorMetric.java
    │   ├── MovingAverageGatherer.java
    │   └── TelemetryStreamAnalyzer.java
    └── test/java/ua/kpi/comsys/streams
        ├── TelemetryStreamAnalyzerTest.java
        └── MovingAverageGathererTest.java
```

## Вимоги до середовища

`Gatherer` став стабільним у **Java 24**, тому проєкт збирається на **JDK 24** (у `build.gradle.kts` задано
`JavaLanguageVersion.of(24)`). Gradle wrapper має версію 8.14.3, яка працює з JDK до 24 включно.
Версії JUnit і JaCoCo задані у `gradle/libs.versions.toml`.

## Реалізація

### Модель даних

```java
public record SensorMetric(String deviceId, String metricType, double value, Instant timestamp) { }
```

### TelemetryStreamAnalyzer

| Метод | Як працює |
|-------|-----------|
| `findFirstAnomaly(stream, targetDeviceId, criticalThreshold)` | `filter` за пристроєм, `filter` за `value > criticalThreshold`, потім `findFirst()`. Повертає `Optional`, а `Optional.empty()` — якщо нічого не знайдено. Працює на нескінченних потоках, бо `findFirst` зупиняє обробку |
| `streamActiveMetrics(stream, normalThreshold, maxCount)` | `dropWhile(value <= normalThreshold)` пропускає стабільні метрики на початку, `limit(maxCount)` бере перші N після цього |
| `calculateMovingAverages(stream, metricType, windowSize, outputLimit)` | `filter` за типом метрики, `map` на значення, власний `Gatherer`, потім `limit(outputLimit)` |

Валідація: для `null` у `stream` чи обов'язкових аргументах, а також для `windowSize <= 0` метод кидає
`IllegalArgumentException`. Від'ємні `maxCount` та `outputLimit` теж некоректні, а нуль дозволений і дає порожній список.

### Власний Gatherer

`MovingAverageGatherer.create(windowSize)` повертає `Gatherer`, створений через `Gatherer.ofSequential`:

- **стан** — `ArrayDeque<Double>` з останніми значеннями;
- **для кожного нового значення** воно додається у кінець, якщо у вікні більше ніж `windowSize` елементів, найстаріше
  видаляється, потім обчислюється середнє і передається далі через `downstream.push(...)`.

Поки у вікні менше ніж `windowSize` значень, середнє рахується за тими, що вже є.
Приклад для `windowSize = 3` і значень `1, 2, 3, 4, 5`: `1.0, 1.5, 2.0, 3.0, 4.0`.

Оскільки `Gatherer` ледачий, `limit(outputLimit)` після `gather(...)` зупиняє нескінченний потік.

### Безпечна робота з Optional

У коді немає `Optional.get()` без перевірки. Результат `findFirstAnomaly` повертається як `Optional`,
а в тестах використовуються `isEmpty()`, `orElseThrow()` та порівняння з `Optional.of(...)`.

## Тестування

JUnit 5, 36 тестів. Усі тести на нескінченних потоках мають `@Timeout(2)`, тож зависання буде помічене.

- `findFirstAnomaly`: перша збіжність, інший пристрій, значення рівне порогу, порожній результат, порожній потік,
  **нескінченні потоки** (`Stream.iterate`), `null`-аргументи;
- `streamActiveMetrics`: пропуск стабільних на початку, значення рівне порогу, стабільні після першої активної,
  усі стабільні, `maxCount = 0`, короткий потік, **нескінченний потік**, `null`, від'ємний `maxCount`;
- `calculateMovingAverages`: розмір вікна, фільтр за типом, вікно 1, `outputLimit`, `outputLimit = 0`,
  нема збігів, **нескінченні потоки** (звичайний і зі змішаними типами), `null`, `windowSize <= 0`, від'ємний `outputLimit`;
- `MovingAverageGatherer`: вікно заповнюється, порожній потік, вікно більше за потік, від'ємні числа,
  нескінченний потік з `limit`, некоректний `windowSize`.

### Запуск

Потрібен JDK 24.

```bash
./gradlew test
```

На Windows замість `./gradlew` використовуйте `gradlew.bat`.
Звіт JaCoCo: `build/reports/jacoco/test/html/index.html`.

## Висновок

Ледачі операції `findFirst`, `dropWhile` і `limit` дозволяють безпечно працювати з нескінченними потоками, бо
обробка припиняється, щойно знайдено потрібний результат. `Gatherer` дозволяє описати власну проміжну операцію зі
станом (ковзне середнє), яку не можна виразити стандартними методами `Stream`.
