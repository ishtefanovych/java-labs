# Лабораторна робота №5
## Двосторонній інтероп Java 25 та Kotlin

**Студент:** Штефанович Іван Миколайович
**Варіант:** 1 — Аналітика розподілених логів та телеметрії вузлів

## Мета

Спроєктувати бінарно сумісний ABI між Java 25 і Kotlin: моделі на Java records, контракт null-safety на
межі мов через JSpecify, паралельні корутини поверх віртуальних потоків, Java-friendly фасад
(`@JvmOverloads`, `@Throws`, `@JvmStatic`), extension-функції та мультимовна збірка Gradle.

## Розрахунок варіанта

`V = N mod 3`, `N = 16` (порядковий номер у списку групи) → `V = 16 mod 3 = 1`.

## Структура проєкту

```
lab5/
├── build.gradle.kts
├── settings.gradle.kts
├── gradle
│   ├── libs.versions.toml                           // Version Catalog
│   └── wrapper                                      // Gradle 9.2.0
└── src
    ├── main
    │   ├── java
    │   │   ├── ua/kpi/comsys/polyglot/java
    │   │   │   ├── package-info.java                // @NullMarked
    │   │   │   ├── LogChunkRequest.java             // record
    │   │   │   ├── LogAnalysisReport.java           // record
    │   │   │   └── JavaServerLogRepository.java     // репозиторій
    │   │   └── ua/kpi/comsys/java
    │   │       └── HybridApp.java                   // Java-клієнт
    │   └── kotlin/ua/kpi/comsys/polyglot/kotlin
    │       ├── Extensions.kt                        // extension-функція
    │       └── ServerTelemetryProcessor.kt          // сервіс на корутинах
    └── test/java/...                                // 47 тестів на JUnit 5
```

## Вимоги до середовища

- **JDK 25**, байткод Java 25 (`jvmToolchain(25)`).
- **Gradle 9.2.0** (`gradle/wrapper/gradle-wrapper.properties`), Kotlin 2.3.0.
- Версії всіх залежностей і плагінів задані у `gradle/libs.versions.toml`: Kotlin JVM, `kotlinx-coroutines-core`,
  `kotlinx-coroutines-jdk8`, JSpecify, JUnit, JaCoCo.

## Реалізація

### Java-шар

- `LogChunkRequest` та `LogAnalysisReport` — незмінні `record`-и. Компактний конструктор `LogChunkRequest`
  перевіряє `serverId != null` (`NullPointerException`) і межі: `startChunk >= 0` та `endChunk >= startChunk`
  (`IllegalArgumentException`).
- `JavaServerLogRepository.fetchLogChunk(serverId, chunkIndex)` імітує блокуючий I/O (`Thread.sleep` 150–250 мс)
  і повертає `null`, якщо сервер або фрагмент невідомий. Для демонстрації в конструкторі створюються
  три сервери (`server-alpha`, `server-beta`, `server-gamma`) по 10 фрагментів.
- `getClusterRegion()` повертає `"EU-WEST-COMSYS"`.

### Контракт null-safety (JSpecify)

- `package-info.java` містить `@NullMarked`: у всьому пакеті типи за замовчуванням не можуть бути `null`.
- `fetchLogChunk` повертає `@Nullable String`.
- Kotlin 2.x за замовчуванням сприймає анотації JSpecify строго, тому `fetchLogChunk` має тип `String?`, і
  передати результат у `countOccurrences(text: String, ...)` без обробки `null` не можна:

```kotlin
val chunk = repository.fetchLogChunk(request.serverId(), chunkIndex) ?: ""
```

Якщо прибрати `?: ""`, Kotlin-компіляція падає з помилкою
`argument type mismatch: actual type is 'String?', but 'String' was expected`.

### Kotlin-шар

`ServerTelemetryProcessor`:

- диспатчер створюється поверх віртуальних потоків:
  `Executors.newVirtualThreadPerTaskExecutor().asCoroutineDispatcher()`;
- `analyzeServerLogs(request)` у `coroutineScope` запускає по одному `async(loomDispatcher)` на кожен фрагмент
  з діапазону `startChunk..endChunk`, збирає результати через `awaitAll()`, замінює `null` на порожній
  рядок і рахує слова `ERROR` та `WARN` (без урахування регістру); потім сумує пари у `LogAnalysisReport`;
- сервіс реалізує `AutoCloseable`, щоб закривати диспатчер.

### Java-friendly ABI

| Елемент | Як використовується з Java |
|---------|----------------------------|
| `analyzeLogsAsync(serverId, startChunk = 0, endChunk = 5)` з `@JvmOverloads` | Java бачить три перевантаження: `analyzeLogsAsync("s")`, `analyzeLogsAsync("s", 2)`, `analyzeLogsAsync("s", 2, 4)` |
| `@Throws(IOException::class)` | У байткоді з'являється `throws IOException`, тому Java-код може писати `catch (IOException e)` (без цього javac видав би помилку). Поточна імітація I/O такої помилки не кидає, виняток оголошений як частина контракту |
| `@JvmStatic` у `companion object` (`create(repository)`) | `ServerTelemetryProcessor.create(repo)` без `.Companion` |
| Extension-функція `JavaServerLogRepository.clusterBadge()` у файлі `Extensions.kt` | Статичний метод `ExtensionsKt.clusterBadge(repo)` |
| `CompletableFuture<LogAnalysisReport>` | Результат фасаду через `CoroutineScope(loomDispatcher).future { ... }` |

Некоректні межі діапазону (`endChunk < startChunk`, від'ємний `startChunk`) викликають
`IllegalArgumentException` одразу при виклику фасаду, до запуску корутин.

### Java-клієнт `HybridApp`

```java
var repo = new JavaServerLogRepository();
String badge = ExtensionsKt.clusterBadge(repo);
try (var service = new ServerTelemetryProcessor(repo)) {
    CompletableFuture<LogAnalysisReport> future = service.analyzeLogsAsync("server-alpha");
    var result = future.join();
}
```

Приклад виводу:

```
=== Java 25 - Kotlin Polyglot Interop Application ===
Extension Result: === CLUSTER: EU-WEST-COMSYS ===
Processed result; LogAnalysisReport[serverId=server-alpha, totalErrors=6, totalWarnings=7, durationMs=251]
```

Усі 6 фрагментів читаються паралельно, тому `durationMs` близький до однієї затримки (150–250 мс), а не до їх суми.

## Верифікація байткоду

Після `./gradlew build`:

```powershell
javap -v build/classes/kotlin/main/ua/kpi/comsys/polyglot/kotlin/ServerTelemetryProcessor.class | Select-String "major version"
```

```bash
javap -v build/classes/kotlin/main/ua/kpi/comsys/polyglot/kotlin/*.class | grep "major version"
```

Очікуваний результат: `major version: 69` (Java 25). Те саме автоматично перевіряють тести `BytecodeVersionTest`.

## Тестування

JUnit 5, 47 тестів (самі тести написані на Java, тож вони одночасно перевіряють ABI з боку Java):

- `LogChunkRequestTest`, `LogAnalysisReportTest`: валідація та поведінка records;
- `JavaServerLogRepositoryTest`: відомі й невідомі фрагменти (`null`), затримка, копіювання вхідних даних, валідація,
  переривання потоку;
- `ServerTelemetryProcessorTest`: підрахунок `ERROR`/`WARN`, регістр, часткові збіги слів, відсутні фрагменти,
  невідомий сервер, значення за замовчуванням і перевантаження `@JvmOverloads`, **паралельність** (10 фрагментів
  по 200 мс виконуються менше ніж за 1200 мс), **виконання на віртуальних потоках**, `IllegalArgumentException`,
  `@Throws`, `@JvmStatic`-фабрика, кілька одночасних запитів;
- `ExtensionsKtTest`: виклик extension-функції як статичного методу;
- `HybridAppTest`: вивід `main`;
- `BytecodeVersionTest`: `major version` = 69.

### Запуск

Потрібен JDK 25.

```bash
./gradlew build   # збірка разом з тестами
./gradlew test    # лише тести
./gradlew run     # запуск HybridApp
```

На Windows замість `./gradlew` використовуйте `gradlew.bat`.
Звіт JaCoCo: `build/reports/jacoco/test/html/index.html`.

## Висновок

JSpecify переносить контракт «може бути `null`» з Java в типи Kotlin, тому помилки обробки `null` виявляє
компілятор. Корутини на диспатчері з віртуальних потоків поєднують зручний структурований паралелізм Kotlin з
легкими потоками Java 25. Анотації `@JvmOverloads`, `@Throws` і `@JvmStatic` та генерований клас `ExtensionsKt`
дозволяють викликати Kotlin-код з Java так само природно, як звичайний Java API.
