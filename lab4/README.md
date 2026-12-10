# Лабораторна робота №4
## Високопродуктивні сервіси на віртуальних потоках (Virtual Threads & Performance Benchmarking)

**Студент:** Штефанович Іван Миколайович
**Варіант:** 1 — Симулятор телеметрії та опитувач IoT-пристроїв

## Мета

Навчитися проєктувати I/O-bound сервіси на віртуальних потоках Java 25 LTS, вимірювати метрики продуктивності
(throughput, latency, кількість потоків ОС, Heap) і порівнювати три моделі: платформні потоки,
`CompletableFuture` та Virtual Threads.

## Розрахунок варіанта

`V = N mod 3`, `N = 16` (порядковий номер у списку групи) → `V = 16 mod 3 = 1`.

## Структура проєкту

```
lab4/
├── build.gradle.kts
├── settings.gradle.kts
├── gradle
│   ├── libs.versions.toml                // Version Catalog
│   └── wrapper                           // Gradle 9.2.0
└── src
    ├── main/java/ua/kpi/comsys/vthreads
    │   ├── SensorQuery.java, SensorPing.java, TelemetryReport.java       // моделі даних
    │   ├── NetworkTelemetryAggregator.java                               // інтерфейс із завдання
    │   ├── ManagedTelemetryAggregator.java                               // + close() для звільнення потоків
    │   ├── ThreadPoolTelemetryAggregator.java                            // підхід 1
    │   ├── CompletableFutureTelemetryAggregator.java                     // підхід 2
    │   ├── VirtualThreadTelemetryAggregator.java                         // підхід 3
    │   ├── ReplicaClient.java                                            // імітація блокуючого I/O
    │   ├── QueryValidator.java                                           // валідація SensorQuery
    │   ├── TelemetryReportFactory.java                                   // створення TelemetryReport
    │   ├── LatencyStatistics.java, BenchmarkResult.java
    │   └── PerformanceBenchmarkMain.java                                 // бенчмарк
    └── test/java/ua/kpi/comsys/vthreads                                  // 63 тести
```

## Вимоги до середовища

- **JDK 25** (`options.release = 25` у `build.gradle.kts`).
- **Gradle 9.2.0** (`gradle/wrapper/gradle-wrapper.properties`). Версії Gradle 8.x не працюють на JDK 25.
- JUnit і JaCoCo підключені через `gradle/libs.versions.toml`.

## Реалізація

### Сценарій

1. **Валідація** `SensorQuery`: `deviceId` має відповідати `DEV-[A-Z0-9]{4,8}`, а `metricType` має бути одним із
   `TEMPERATURE`, `HUMIDITY`, `PRESSURE`, `VOLTAGE`. Інакше — `IllegalArgumentException`.
2. **Паралельний запит** до трьох реплік: `Replica-A`, `Replica-B`, `Replica-C`.
3. **Затримка** кожної репліки — випадкова, від 100 до 600 мс (`Thread.sleep`). Значення метрики генерується
   в діапазоні для свого типу: Temp [-40, 85], Humidity [0, 100], Pressure [900, 1100], Voltage [3, 24].
4. **Скасування:** щойно відповіла перша репліка, дві інші скасовуються (`interrupt`).
5. **Звіт:** `TelemetryReport` з `traceId = "TRACE-IOT-" + UUID`, вхідним запитом, найшвидшою відповіддю
   та загальним часом очікування в мс.

### Три підходи

| Клас | Як працює | Як скасовуються повільні репліки |
|------|-----------|----------------------------------|
| `ThreadPoolTelemetryAggregator` | `ThreadPoolExecutor` з фіксованою кількістю потоків ОС + `ExecutorCompletionService`, який віддає результати в порядку завершення | `future.cancel(true)` для всіх задач |
| `CompletableFutureTelemetryAggregator` | `CompletableFuture.supplyAsync(..., executor)` на таких самих платформних потоках, перший успішний результат збирається в один `CompletableFuture` | `cancel(true)` не перериває потік сам, тому в `whenComplete` потік-виконавець перериваємо вручну |
| `VirtualThreadTelemetryAggregator` | `Executors.newVirtualThreadPerTaskExecutor()`, три блокуючі задачі | `executor.invokeAny(tasks)` повертає перший успішний результат і скасовує решту |

Якщо одна репліка впала, а інші ні, запит усе одно завершується успішно. Якщо впали всі три —
`IllegalStateException("All replicas failed")`.

## Бенчмарк

`PerformanceBenchmarkMain` для кожного підходу:

1. **Warm-up:** 1 000 запитів для прогріву JIT.
2. **Заміри:** 10 000 запитів, які надходять одночасно (кожен запит запускається у власному віртуальному потоці,
   однаково для всіх підходів, тому порівнюється лише сервісний шар).
3. Перед замірами викликається `System.gc()` і `ThreadMXBean.resetPeakThreadCount()`.
4. Метрики: загальний час, throughput (ops/sec), p50/p95/p99 latency, `getPeakThreadCount()`,
   Heap `(totalMemory - freeMemory) / (1024 * 1024)`.

Для платформних підходів пул має **200** потоків ОС (константа `PLATFORM_POOL_SIZE`). Це на порядок більше, ніж
звичайні 10 потоків із завдання: на 10 потоках повний прогін тривав би десятки хвилин.

### Результати

Середовище: Linux, 2 ядра CPU, 8 ГБ RAM, OpenJDK 25.0.5.

| Підхід | Загальний час, с | Throughput, ops/s | p50, мс | p95, мс | p99, мс | Peak threads | Heap, МБ |
|--------|------------------|-------------------|---------|---------|---------|--------------|----------|
| ThreadPool (200 потоків) | 33.97 | 294.4 | 17009.7 | 31948.1 | 33327.3 | 209 | 44 |
| CompletableFuture (200 потоків) | 33.92 | 294.8 | 16983.9 | 32028.6 | 33412.3 | 209 | 37 |
| **Virtual Threads** | **0.71** | **14041.2** | **245.1** | **454.1** | **527.7** | **10** | 77 |

> Значення залежать від машини, тому на вашому комп'ютері цифри будуть іншими, але співвідношення збережеться.

### Аналіз

- **Платформні потоки** (`ThreadPool`, `CompletableFuture`) показали майже однаковий результат. Кожен запит займає
  одразу три потоки, які більшість часу просто чекають у `Thread.sleep`. Пул із 200 потоків обслуговує лише
  близько 66 запитів одночасно, решта стоять у черзі, тому p50 = 17 с, а загальний час = 34 с.
  `CompletableFuture` не допомагає, бо всередині все одно блокуючий виклик: «асинхронність» лише змінює
  синтаксис, але не звільняє потік.
- **Virtual Threads** виконали ті самі 10 000 запитів за 0.71 с, що приблизно в **48 разів швидше**. Віртуальний потік,
  який чекає на `sleep`, відв'язується від потоку ОС, тому всі 30 000 задач стартують одночасно. Latency p50 = 245 мс
  близька до теоретичного мінімуму: найшвидша з трьох випадкових затримок 100–600 мс у середньому складає
  близько 225 мс.
- **Потоки ОС:** на піку 209 для платформних підходів (200 у пулі + службові) проти 10 для віртуальних,
  бо їх виконують кілька carrier-потоків.
- **Heap** у всіх випадків невеликий. Значення вимірюється одноразово після прогону, тому воно залежить від того,
  коли відпрацював збирач сміття, і не є піком. Для віртуальних потоків воно вище, бо під час прогону одночасно
  існує 30 000 легких об'єктів потоків.
- **Висновок:** для I/O-bound навантаження віртуальні потоки дозволяють писати простий блокуючий код і при цьому
  масштабуватися до десятків тисяч одночасних запитів без збільшення пулу потоків ОС.

## Тестування

JUnit 5, 63 тести:

- один набір тестів (`AbstractTelemetryAggregatorTest`) запускається для **всіх трьох реалізацій**: коректний звіт,
  формат `traceId`, діапазони значень для всіх типів метрик, перемога найшвидшої репліки, скасування повільних,
  запит усіх трьох реплік, відмова однієї та всіх реплік, 200 паралельних запитів, `null` і некоректні вхідні дані;
- `QueryValidatorTest`: допустимі та недопустимі `deviceId` і `metricType`;
- `ReplicaClientTest`: затримка, діапазони, переривання потоку;
- `LatencyStatisticsTest`: розрахунок p50/p95/p99.

## Запуск

Потрібні JDK 25 і Gradle wrapper.

```bash
./gradlew test    # тести
./gradlew run     # бенчмарк (займає близько 1-2 хвилин)
```

На Windows замість `./gradlew` використовуйте `gradlew.bat`. Бенчмарк також можна запустити в IntelliJ IDEA
кнопкою біля `PerformanceBenchmarkMain.main`.
Звіт JaCoCo: `build/reports/jacoco/test/html/index.html`.
