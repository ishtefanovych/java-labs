# java-labs

Репозиторій лабораторних робіт з Java.
**Студент:** Штефанович Іван Миколайович

| Лабораторна | Тема | Статус |
|-------------|------|--------|
| [lab1](lab1) | Сучасні можливості Java та Data-Oriented Programming (Records, Sealed Types, Switch Expressions, Text Blocks) | ✅ |
| [lab2](lab2) | Збірка проєкту за допомогою Gradle (Version Catalog) та Java Collections Framework | ✅ |
| [lab3](lab3) | Нескінченні потоки, Optional та Stream Gatherers | ✅ |

## Розрахунок варіанта

`V = N mod 3`, де `N` — порядковий номер студента у списку групи (залікової книжки немає).

`N = 16` → `V = 16 mod 3 = 1` (16 = 5·3 + 1).

Для всіх лабораторних робіт варіант однаковий: **V = 1**.

## Лабораторна робота 1

Варіант 1: фінансова система транзакцій.

- дані — незмінні `record`-и, об'єднані в `sealed interface Transaction`
  (`Deposit`, `Withdrawal`, `Transfer`);
- логіка — клас `TransactionProcessor`, який через `switch` expression з pattern matching
  перетворює транзакцію на текстовий звіт (Text Block).

Пакет: `ua.kpi.comsys.dop`. Детальний звіт: [lab1/README.md](lab1/README.md).

## Лабораторна робота 2

Варіант 1: менеджер історії дій з обмеженням ємності.

Клас `ActionHistoryManager` зберігає дії в `Deque`. Нові дії додаються на початок, а коли історія
переповнюється, найстаріша дія видаляється з кінця. Залежності підключені через Version Catalog
(`gradle/libs.versions.toml`).

Пакет: `ua.kpi.comsys.collections`. Детальний звіт: [lab2/README.md](lab2/README.md).

## Лабораторна робота 3

Варіант 1: телеметрія IoT-пристроїв у реальному часі.

Клас `TelemetryStreamAnalyzer` працює з нескінченними потоками `Stream<SensorMetric>`:
шукає першу аномалію (`findFirst`), пропускає стабільні значення на початку (`dropWhile` + `limit`)
і рахує ковзне середнє за допомогою власного `Gatherer`.

Пакет: `ua.kpi.comsys.streams`. Детальний звіт: [lab3/README.md](lab3/README.md).

## Запуск тестів

Потрібен **JDK 21** для lab1 та lab2 і **JDK 24 або новіший** для lab3 (там використовується `Gatherer`).

```bash
cd lab1          # або lab2, lab3
./gradlew test   # Linux / macOS
gradlew.bat test # Windows
```

Звіт про покриття (JaCoCo): `labN/build/reports/jacoco/test/html/index.html`.
