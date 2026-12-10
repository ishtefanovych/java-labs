# java-labs

Репозиторій лабораторних робіт з Java.
**Студент:** Штефанович Іван Миколайович

| Лабораторна | Тема | Статус |
|-------------|------|--------|
| [lab1](lab1) | Сучасні можливості Java та Data-Oriented Programming (Records, Sealed Types, Switch Expressions, Text Blocks) | ✅ |

---

## Лабораторна робота 1

### Опис проєкту

Фінансова система транзакцій, реалізована за підходом **Data-Oriented Programming**:

- дані — незмінні `record`-и, об'єднані в `sealed interface Transaction`
  (`Deposit`, `Withdrawal`, `Transfer`);
- логіка — окремий клас `TransactionProcessor`, який через `switch` expression з pattern matching
  (без `default`) перетворює транзакцію на текстовий звіт (Text Block).

Пакет: `ua.kpi.comsys.dop`. Детальний звіт — у [lab1/README.md](lab1/README.md).

### Розрахунок варіанта

`V = N mod 3`, де `N` — порядковий номер студента у списку групи (залікової книжки немає).

`N = 16` → `V = 16 mod 3 = 1` (16 = 5·3 + 1) → **Варіант 1: Фінансова система транзакцій**.

### Запуск тестів

Потрібен **JDK 21** (Gradle wrapper можна згенерувати командою `gradle wrapper`, або відкрити `lab1` в IntelliJ IDEA — вона зробить це сама).

```bash
cd lab1
./gradlew test          # Linux / macOS
gradlew.bat test        # Windows
```

Звіт про покриття (JaCoCo): `lab1/build/reports/jacoco/test/html/index.html`.
