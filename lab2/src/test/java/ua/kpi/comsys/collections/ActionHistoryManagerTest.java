package ua.kpi.comsys.collections;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

class ActionHistoryManagerTest {

    @Test
    void constructorRejectsZeroCapacity() {
        IllegalArgumentException ex =
                assertThrows(IllegalArgumentException.class, () -> new ActionHistoryManager(0));

        assertEquals("maxCapacity must be greater than 0", ex.getMessage());
    }

    @Test
    void constructorRejectsNegativeCapacity() {
        IllegalArgumentException ex =
                assertThrows(IllegalArgumentException.class, () -> new ActionHistoryManager(-5));

        assertEquals("maxCapacity must be greater than 0", ex.getMessage());
    }

    @Test
    void constructorAcceptsCapacityOne() {
        ActionHistoryManager manager = new ActionHistoryManager(1);

        assertEquals(0, manager.getHistorySize());
    }

    @Test
    void performActionRejectsNull() {
        ActionHistoryManager manager = new ActionHistoryManager(3);

        IllegalArgumentException ex =
                assertThrows(IllegalArgumentException.class, () -> manager.performAction(null));

        assertEquals("Action cannot be null or blank", ex.getMessage());
    }

    @Test
    void performActionRejectsEmptyString() {
        ActionHistoryManager manager = new ActionHistoryManager(3);

        assertThrows(IllegalArgumentException.class, () -> manager.performAction(""));
    }

    @Test
    void performActionRejectsBlankString() {
        ActionHistoryManager manager = new ActionHistoryManager(3);

        assertThrows(IllegalArgumentException.class, () -> manager.performAction("   "));
    }

    @Test
    void invalidActionDoesNotChangeHistory() {
        ActionHistoryManager manager = new ActionHistoryManager(3);
        manager.performAction("copy");

        assertThrows(IllegalArgumentException.class, () -> manager.performAction(" "));

        assertEquals(1, manager.getHistorySize());
        assertEquals("copy", manager.peekRecentAction());
    }

    @Test
    void performActionAddsNewestActionFirst() {
        ActionHistoryManager manager = new ActionHistoryManager(5);

        manager.performAction("open");
        manager.performAction("edit");
        manager.performAction("save");

        assertEquals(List.of("save", "edit", "open"), manager.getHistory());
    }

    @Test
    void oldestActionIsRemovedWhenCapacityIsExceeded() {
        ActionHistoryManager manager = new ActionHistoryManager(3);

        manager.performAction("a");
        manager.performAction("b");
        manager.performAction("c");
        manager.performAction("d");

        assertEquals(3, manager.getHistorySize());
        assertEquals(List.of("d", "c", "b"), manager.getHistory());
    }

    @Test
    void historyWithCapacityOneKeepsOnlyLastAction() {
        ActionHistoryManager manager = new ActionHistoryManager(1);

        manager.performAction("first");
        manager.performAction("second");

        assertEquals(List.of("second"), manager.getHistory());
    }

    @Test
    void historyCanBeFilledExactlyToCapacity() {
        ActionHistoryManager manager = new ActionHistoryManager(2);

        manager.performAction("a");
        manager.performAction("b");

        assertEquals(List.of("b", "a"), manager.getHistory());
    }

    @Test
    void duplicateActionsAreAllStored() {
        ActionHistoryManager manager = new ActionHistoryManager(5);

        manager.performAction("same");
        manager.performAction("same");

        assertEquals(2, manager.getHistorySize());
    }

    @Test
    void undoReturnsAndRemovesNewestAction() {
        ActionHistoryManager manager = new ActionHistoryManager(5);
        manager.performAction("one");
        manager.performAction("two");

        String result = manager.undo();

        assertEquals("two", result);
        assertEquals(1, manager.getHistorySize());
        assertEquals("one", manager.peekRecentAction());
    }

    @Test
    void undoWorksInLifoOrder() {
        ActionHistoryManager manager = new ActionHistoryManager(5);
        manager.performAction("one");
        manager.performAction("two");
        manager.performAction("three");

        assertEquals("three", manager.undo());
        assertEquals("two", manager.undo());
        assertEquals("one", manager.undo());
    }

    @Test
    void undoOnEmptyHistoryReturnsNull() {
        ActionHistoryManager manager = new ActionHistoryManager(3);

        assertNull(manager.undo());
    }

    @Test
    void undoAfterAllActionsWereUndoneReturnsNull() {
        ActionHistoryManager manager = new ActionHistoryManager(3);
        manager.performAction("one");
        manager.undo();

        assertNull(manager.undo());
    }

    @Test
    void peekReturnsNewestActionWithoutRemovingIt() {
        ActionHistoryManager manager = new ActionHistoryManager(3);
        manager.performAction("one");
        manager.performAction("two");

        assertEquals("two", manager.peekRecentAction());
        assertEquals("two", manager.peekRecentAction());
        assertEquals(2, manager.getHistorySize());
    }

    @Test
    void peekOnEmptyHistoryReturnsNull() {
        ActionHistoryManager manager = new ActionHistoryManager(3);

        assertNull(manager.peekRecentAction());
    }

    @Test
    void getHistoryOnEmptyHistoryReturnsEmptyList() {
        ActionHistoryManager manager = new ActionHistoryManager(3);

        List<String> result = manager.getHistory();

        assertTrue(result.isEmpty());
    }

    @Test
    void changingReturnedListDoesNotChangeInternalHistory() {
        ActionHistoryManager manager = new ActionHistoryManager(3);
        manager.performAction("one");
        manager.performAction("two");

        List<String> copy = manager.getHistory();
        copy.clear();
        copy.add("hacked");

        assertEquals(List.of("two", "one"), manager.getHistory());
        assertEquals(2, manager.getHistorySize());
    }

    @Test
    void getHistorySizeStartsFromZero() {
        ActionHistoryManager manager = new ActionHistoryManager(3);

        assertEquals(0, manager.getHistorySize());
    }

    @Test
    void getHistorySizeNeverGoesAboveCapacity() {
        ActionHistoryManager manager = new ActionHistoryManager(2);

        manager.performAction("a");
        manager.performAction("b");
        manager.performAction("c");
        manager.performAction("d");

        assertEquals(2, manager.getHistorySize());
    }

    @Test
    void clearRemovesAllActions() {
        ActionHistoryManager manager = new ActionHistoryManager(3);
        manager.performAction("one");
        manager.performAction("two");

        manager.clear();

        assertEquals(0, manager.getHistorySize());
        assertTrue(manager.getHistory().isEmpty());
        assertNull(manager.peekRecentAction());
    }

    @Test
    void clearOnEmptyHistoryDoesNothing() {
        ActionHistoryManager manager = new ActionHistoryManager(3);

        manager.clear();

        assertEquals(0, manager.getHistorySize());
    }

    @Test
    void managerWorksAgainAfterClear() {
        ActionHistoryManager manager = new ActionHistoryManager(2);
        manager.performAction("old");
        manager.clear();

        manager.performAction("new");

        assertEquals(List.of("new"), manager.getHistory());
    }
}
