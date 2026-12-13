package com.darkkyoung.bountyhunter.client;

import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Properties;
import net.fabricmc.loader.api.FabricLoader;

final class HudPreferences {
    private static final class ClientState {
        private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("bountyhunter-hud.properties");
        private static HudPlacement placement = load(FILE);
    }

    static HudPlacement get() { return ClientState.placement; }

    static boolean save(HudPlacement value) {
        try {
            write(ClientState.FILE, value);
            ClientState.placement = value;
            return true;
        } catch (IOException | SecurityException failure) {
            org.slf4j.LoggerFactory.getLogger("bountyhunter").warn("Could not save HUD placement", failure);
            return false;
        }
    }

    static HudPlacement load(Path path) {
        try {
            if (!Files.exists(path) || Files.size(path) > 4096) return HudPlacement.DEFAULT;
            var data = new Properties();
            try (var reader = Files.newBufferedReader(path)) { data.load(reader); }
            return new HudPlacement(Double.parseDouble(data.getProperty("horizontal", "0.5")),
                    Double.parseDouble(data.getProperty("vertical", "0")), Double.parseDouble(data.getProperty("scale", "1")));
        } catch (IOException | IllegalArgumentException | SecurityException invalid) {
            return HudPlacement.DEFAULT;
        }
    }

    static void write(Path path, HudPlacement value) throws IOException {
        var folder = path.toAbsolutePath().getParent();
        Files.createDirectories(folder);
        var temp = Files.createTempFile(folder, "bountyhunter-hud-", ".tmp");
        var data = new Properties();
        data.setProperty("horizontal", Double.toString(value.horizontal()));
        data.setProperty("vertical", Double.toString(value.vertical()));
        data.setProperty("scale", Double.toString(value.scale()));
        try {
            try (var writer = Files.newBufferedWriter(temp)) { data.store(writer, "Bounty Hunter client HUD"); }
            try { Files.move(temp, path, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING); }
            catch (AtomicMoveNotSupportedException ignored) { Files.move(temp, path, StandardCopyOption.REPLACE_EXISTING); }
        } finally {
            Files.deleteIfExists(temp);
        }
    }
}
