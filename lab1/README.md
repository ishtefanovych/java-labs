# Лабораторна робота №1
## Сучасні можливості Java та підхід Data-Oriented Programming (DOP)

**Студент:** Штефанович Іван Миколайович
**Варіант:** 1 — Фінансова система транзакцій

## Мета

Навчитися моделювати незмінні дані за допомогою Records та Sealed Types, розділяти дані й алгоритми,
реалізовувати вичерпну бізнес-логіку через Switch Expressions та Pattern Matching, а також
використовувати Text Blocks.

## Розрахунок варіанта

`V = N mod 3`, `N = 16` (порядковий номер у списку групи) → `V = 16 mod 3 = 1`.

## Структура проєкту

```
lab1/
├── build.gradle.kts
├── settings.gradle.kts
└── src
    ├── main/java/ua/kpi/comsys/dop
    │   ├── Transaction.java            // sealed interface
    │   ├── Deposit.java                // record
    │   ├── Withdrawal.java             // record
    │   ├── Transfer.java               // record
    │   ├── Validation.java             // спільні перевірки (package-private)
    │   └── TransactionProcessor.java   // бізнес-логіка
    └── test/java/ua/kpi/comsys/dop
        ├── TransactionProcessorTest.java
        └── TransactionValidationTest.java
```

## Реалізація

### Ієрархія даних

```java
public sealed interface Transaction permits Deposit, Withdrawal, Transfer { }

public record Deposit(String accountId, BigDecimal amount) implements Transaction { }
public record Withdrawal(String accountId, BigDecimal amount, String category) implements Transaction { }
public record Transfer(String fromAccount, String toAccount, BigDecimal amount) implements Transaction { }
```

Records незмінні за побудовою (усі поля `final`, немає сеттерів, `BigDecimal` і `String` теж незмінні).

### Валідація (compact constructors)

| Поле | Правило | Помилка |
|------|---------|---------|
| `amount` (усі records) | `!= null` і `> 0` | `IllegalArgumentException` |
| `accountId`, `category`, `fromAccount`, `toAccount` | не `null` і не `isBlank()` | `IllegalArgumentException` |

Перевірки винесені в пакетно-приватний клас `Validation`, щоб не дублювати код.

### Обробник

`TransactionProcessor.process(Transaction)`:

- `null` → `IllegalArgumentException("Transaction cannot be null")`;
- `switch` expression з pattern matching **без `default`** — компілятор гарантує вичерпність,
  бо `Transaction` є `sealed`;
- результат формується через Text Blocks (`"""`) і `String.formatted(...)`.

Приклад виводу для `new Transfer("ACC-3", "ACC-4", new BigDecimal("1000.99"))`:

```
Transaction Type: TRANSFER
From: ACC-3
To: ACC-4
Amount: USD 1000.99
```

> Кожен Text Block закінчується символом нового рядка (закриваючі `"""` стоять на окремому рядку).

## Тестування

JUnit 5 (+ `@ParameterizedTest`). Покрито:

- усі три гілки `switch` (Deposit, Withdrawal, Transfer) — точне порівняння тексту;
- `null` у `process` (тип винятку і повідомлення);
- валідацію кожного record: `null`, порожній рядок, рядок із пробілів/табуляцій, `amount` = `null`, `0`, від'ємний;
- граничне значення `0.01` (приймається);
- value-семантику records (`equals`/`hashCode`).

### Запуск

Потрібен JDK 21. Якщо немає `gradlew`, виконайте один раз `gradle wrapper` або запустіть тести з IntelliJ IDEA (Gradle → Tasks → verification → test).

```bash
./gradlew test
```

Звіт JaCoCo: `build/reports/jacoco/test/html/index.html`.

## Висновок

Модель даних відокремлена від логіки: `record`-и та `sealed interface` описують допустимі стани,
а `switch` з pattern matching перевіряється компілятором на вичерпність — додавання нового типу
транзакції без оновлення обробника призведе до помилки компіляції. Text Blocks зробили шаблони
виводу читабельними без ручної конкатенації та `\n`.
