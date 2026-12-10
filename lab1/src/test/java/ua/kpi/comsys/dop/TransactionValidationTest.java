package ua.kpi.comsys.dop;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

class TransactionValidationTest {

    private static final BigDecimal ONE = BigDecimal.ONE;

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", "   ", "\t", "\n"})
    void depositRejectsBadAccount(String account) {
        assertThrows(IllegalArgumentException.class, () -> new Deposit(account, ONE));
    }

    @Test
    void depositRejectsNullZeroAndNegativeAmount() {
        assertThrows(IllegalArgumentException.class, () -> new Deposit("A", null));
        assertThrows(IllegalArgumentException.class, () -> new Deposit("A", BigDecimal.ZERO));
        assertThrows(IllegalArgumentException.class, () -> new Deposit("A", new BigDecimal("-0.01")));
    }

    @Test
    void depositAcceptsSmallestPositiveAmount() {
        assertDoesNotThrow(() -> new Deposit("A", new BigDecimal("0.01")));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", "\t"})
    void withdrawalRejectsBadAccountOrCategory(String text) {
        assertThrows(IllegalArgumentException.class, () -> new Withdrawal(text, ONE, "Food"));
        assertThrows(IllegalArgumentException.class, () -> new Withdrawal("A", ONE, text));
    }

    @Test
    void withdrawalRejectsNullZeroAndNegativeAmount() {
        assertThrows(IllegalArgumentException.class, () -> new Withdrawal("A", null, "Food"));
        assertThrows(IllegalArgumentException.class, () -> new Withdrawal("A", BigDecimal.ZERO, "Food"));
        assertThrows(IllegalArgumentException.class, () -> new Withdrawal("A", new BigDecimal("-5"), "Food"));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", "\t"})
    void transferRejectsBadAccounts(String text) {
        assertThrows(IllegalArgumentException.class, () -> new Transfer(text, "B", ONE));
        assertThrows(IllegalArgumentException.class, () -> new Transfer("A", text, ONE));
    }

    @Test
    void transferRejectsNullZeroAndNegativeAmount() {
        assertThrows(IllegalArgumentException.class, () -> new Transfer("A", "B", null));
        assertThrows(IllegalArgumentException.class, () -> new Transfer("A", "B", BigDecimal.ZERO));
        assertThrows(IllegalArgumentException.class, () -> new Transfer("A", "B", new BigDecimal("-1")));
    }

    @Test
    void recordsExposeValuesAndHaveValueEquality() {
        Deposit a = new Deposit("A", new BigDecimal("10"));
        Deposit b = new Deposit("A", new BigDecimal("10"));

        assertEquals("A", a.accountId());
        assertEquals(new BigDecimal("10"), a.amount());
        assertEquals(a, b);
        assertEquals(a.hashCode(), b.hashCode());
    }
}
