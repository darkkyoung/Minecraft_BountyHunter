package com.darkkyoung.bountyhunter;

import com.google.gson.JsonParser;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.jar.JarFile;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

final class FirstBootContractTest {
    @Test void packagedArtifactCanBootOnBothSidesWithoutDraftOrTestMod() throws Exception {
        try (var jar = new JarFile(System.getProperty("bountyhunter.productionJar"))) {
            var metadata = JsonParser.parseReader(new InputStreamReader(jar.getInputStream(
                    jar.getJarEntry("fabric.mod.json")), StandardCharsets.UTF_8)).getAsJsonObject();
            assertEquals("bountyhunter", metadata.get("id").getAsString());
            assertEquals(System.getProperty("bountyhunter.expectedVersion"), metadata.get("version").getAsString());
            assertEquals("*", metadata.get("environment").getAsString());
            var entry = metadata.getAsJsonObject("entrypoints").getAsJsonArray("main").get(0).getAsString();
            assertNotNull(jar.getJarEntry(entry.replace('.', '/') + ".class"));
            assertFalse(jar.stream().anyMatch(f -> f.getName().contains("GameTest") || f.getName().contains("catalog.draft")));
        }
    }

    @Test void versionCommandReportsActuallyLoadedVersions() {
        String report = BountyHunter.bootReport();
        assertTrue(report.contains(System.getProperty("bountyhunter.expectedVersion")));
        assertTrue(report.contains("Minecraft " + System.getProperty("bountyhunter.expectedMinecraft")));
        assertTrue(report.contains("Fabric Loader " + System.getProperty("bountyhunter.expectedLoader")));
        assertTrue(report.contains("개발 빌드"));
    }
}
