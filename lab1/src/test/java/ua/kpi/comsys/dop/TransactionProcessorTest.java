package ua.kpi.comsys.dop;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class TransactionProcessorTest {

    private final TransactionProcessor processor = new TransactionProcessor();

    @Test
    void processesDeposit() {
        String result = processor.process(new Deposit("ACC-1", new BigDecimal("100.50")));

        assertEquals("""
                Transaction Type: DEPOSIT
                Account: ACC-1
                Amount: USD 100.50
                """, result);
    }

    @Test
    void processesWithdrawal() {
        String result = processor.process(new Withdrawal("ACC-2", new BigDecimal("25"), "Food"));

        assertEquals("""
                Transaction Type: WITHDRAWAL
                Account: ACC-2
                Category: Food
                Amount: USD 25
                """, result);
    }

    @Test
    void processesTransfer() {
        String result = processor.process(new Transfer("ACC-3", "ACC-4", new BigDecimal("1000.99")));

        assertEquals("""
                Transaction Type: TRANSFER
                From: ACC-3
                To: ACC-4
                Amount: USD 1000.99
                """, result);
    }

    @Test
    void nullTransactionThrowsWithMessage() {
        IllegalArgumentException ex =
                assertThrows(IllegalArgumentException.class, () -> processor.process(null));

        assertEquals("Transaction cannot be null", ex.getMessage());
    }
}
