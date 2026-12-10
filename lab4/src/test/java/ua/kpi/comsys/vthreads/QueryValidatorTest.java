package ua.kpi.comsys.vthreads;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class QueryValidatorTest {

    @Test
    void nullQueryIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> QueryValidator.validate(null));
    }

    @Test
    void validQueriesAreAccepted() {
        assertDoesNotThrow(() -> QueryValidator.validate(new SensorQuery("DEV-IOT01", "TEMPERATURE")));
        assertDoesNotThrow(() -> QueryValidator.validate(new SensorQuery("DEV-SENSOR99", "HUMIDITY")));
        assertDoesNotThrow(() -> QueryValidator.validate(new SensorQuery("DEV-ABCD", "PRESSURE")));
        assertDoesNotThrow(() -> QueryValidator.validate(new SensorQuery("DEV-1234", "VOLTAGE")));
    }

    @Test
    void wrongDeviceIdsAreRejected() {
        String[] wrongIds = {
                null, "", " ", "DEV-", "DEV-ABC", "DEV-ABCDEFGHI", "dev-iot01", "DEV-iot01",
                "DEV-IOT_1", "IOT01", "DEV IOT01", "DEV-IOT01 ", "XDEV-IOT01", "DEV-IOT01\n"
        };

        for (String id : wrongIds) {
            assertThrows(IllegalArgumentException.class,
                    () -> QueryValidator.validate(new SensorQuery(id, "TEMPERATURE")),
                    "id should be rejected: " + id);
        }
    }

    @Test
    void wrongMetricTypesAreRejected() {
        String[] wrongTypes = {null, "", " ", "temperature", "Temperature", "SPEED", "TEMPERATURE "};

        for (String type : wrongTypes) {
            assertThrows(IllegalArgumentException.class,
                    () -> QueryValidator.validate(new SensorQuery("DEV-IOT01", type)),
                    "type should be rejected: " + type);
        }
    }
}
