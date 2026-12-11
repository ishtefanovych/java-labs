package ua.kpi.comsys.java;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.io.IOException;
import java.io.InputStream;
import org.junit.jupiter.api.Test;

class BytecodeVersionTest {

    private static final int JAVA_25_MAJOR_VERSION = 69;

    private int readMajorVersion(String resourcePath) throws IOException {
        try (InputStream stream = getClass().getResourceAsStream(resourcePath)) {
            assertNotNull(stream, "class file not found: " + resourcePath);
            byte[] header = stream.readNBytes(8);
            return ((header[6] & 0xFF) << 8) | (header[7] & 0xFF);
        }
    }

    @Test
    void kotlinClassesUseJava25Bytecode() throws IOException {
        int version = readMajorVersion("/ua/kpi/comsys/polyglot/kotlin/ServerTelemetryProcessor.class");

        assertEquals(JAVA_25_MAJOR_VERSION, version);
    }

    @Test
    void kotlinExtensionClassUsesJava25Bytecode() throws IOException {
        int version = readMajorVersion("/ua/kpi/comsys/polyglot/kotlin/ExtensionsKt.class");

        assertEquals(JAVA_25_MAJOR_VERSION, version);
    }

    @Test
    void javaClassesUseJava25Bytecode() throws IOException {
        int version = readMajorVersion("/ua/kpi/comsys/polyglot/java/JavaServerLogRepository.class");

        assertEquals(JAVA_25_MAJOR_VERSION, version);
    }
}
