package ua.kpi.comsys.polyglot.kotlin;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import ua.kpi.comsys.polyglot.java.JavaServerLogRepository;

class ExtensionsKtTest {

    @Test
    void extensionFunctionIsCalledAsStaticMethod() {
        JavaServerLogRepository repository = new JavaServerLogRepository();

        assertEquals("=== CLUSTER: EU-WEST-COMSYS ===", ExtensionsKt.clusterBadge(repository));
    }

    @Test
    void extensionWorksWithCustomRepository() {
        JavaServerLogRepository repository = new JavaServerLogRepository(Map.of("srv", List.of("a")), 1, 2);

        assertEquals("=== CLUSTER: " + repository.getClusterRegion() + " ===", ExtensionsKt.clusterBadge(repository));
    }
}
