package com.darkkyoung.bountyhunter.client;

import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Properties;
import net.fabricmc.loader.api.FabricLoader;

final class HudPreferences {
    record Layout(HudPlacement bounty, HudPlacement rankings, HudPlacement timer, HudPlacement book, HudPlacement remote) {
        static final HudPlacement DEFAULT_REMOTE = new HudPlacement(0, 1, 1, true);
        Layout(HudPlacement bounty, HudPlacement rankings, HudPlacement timer, HudPlacement book) {
            this(bounty, rankings, timer, book, DEFAULT_REMOTE);
        }
        Layout(HudPlacement bounty, HudPlacement rankings) { this(bounty, rankings, HudPlacement.DEFAULT_TIMER, HudPlacement.DEFAULT_BOOK); }
        static final Layout DEFAULT = new Layout(HudPlacement.DEFAULT, HudPlacement.DEFAULT_RANK);
    }

    private static final class ClientState {
        private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("bountyhunter-hud.properties");
        private static Layout placement = loadLayout(FILE);
    }

    static HudPlacement get() { return layout().bounty(); }
    static Layout layout() { return ClientState.placement; }

    static boolean save(Layout value) {
        try {
            write(ClientState.FILE, value);
            ClientState.placement = value;
            return true;
        } catch (IOException | SecurityException failure) {
            org.slf4j.LoggerFactory.getLogger("bountyhunter").warn("Could not save HUD placement", failure);
            return false;
        }
    }

    static HudPlacement load(Path path) { return loadLayout(path).bounty(); }

    static Layout loadLayout(Path path) {
        try {
            if (!Files.exists(path) || Files.size(path) > 4096) return Layout.DEFAULT;
            var data = new Properties();
            try (var reader = Files.newBufferedReader(path)) { data.load(reader); }
            return new Layout(read(data, "", HudPlacement.DEFAULT), read(data, "rank.", HudPlacement.DEFAULT_RANK),
                    read(data, "timer.", HudPlacement.DEFAULT_TIMER), read(data, "book.", HudPlacement.DEFAULT_BOOK), read(data, "remote.", Layout.DEFAULT_REMOTE).full());
        } catch (IOException | IllegalArgumentException | SecurityException invalid) {
            return Layout.DEFAULT;
        }
    }

    private static HudPlacement read(Properties data, String prefix, HudPlacement fallback) {
        try {
            return new HudPlacement(Double.parseDouble(data.getProperty(prefix + "horizontal", Double.toString(fallback.horizontal()))),
                    Double.parseDouble(data.getProperty(prefix + "vertical", Double.toString(fallback.vertical()))),
                    Double.parseDouble(data.getProperty(prefix + "scale", Double.toString(fallback.scale()))),
                    Boolean.parseBoolean(data.getProperty(prefix + "fullScreen", Boolean.toString(fallback.fullScreen()))));
        } catch (IllegalArgumentException invalid) {
            return fallback;
        }
    }

    static void write(Path path, HudPlacement value) throws IOException {
        write(path, new Layout(value, HudPlacement.DEFAULT_RANK));
    }

    static void write(Path path, Layout value) throws IOException {
        var folder = path.toAbsolutePath().getParent();
        Files.createDirectories(folder);
        var temp = Files.createTempFile(folder, "bountyhunter-hud-", ".tmp");
        var data = new Properties();
        properties(data, "", value.bounty());
        properties(data, "rank.", value.rankings());
        properties(data, "timer.", value.timer());
        properties(data, "book.", value.book());
        properties(data, "remote.", value.remote());
        try {
            try (var writer = Files.newBufferedWriter(temp)) { data.store(writer, "Bounty Hunter client HUD"); }
            try { Files.move(temp, path, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING); }
            catch (AtomicMoveNotSupportedException ignored) { Files.move(temp, path, StandardCopyOption.REPLACE_EXISTING); }
        } finally {
            Files.deleteIfExists(temp);
        }
    }

    private static void properties(Properties data, String prefix, HudPlacement placement) {
        data.setProperty(prefix + "horizontal", Double.toString(placement.horizontal()));
        data.setProperty(prefix + "vertical", Double.toString(placement.vertical()));
        data.setProperty(prefix + "scale", Double.toString(placement.scale()));
        data.setProperty(prefix + "fullScreen", Boolean.toString(placement.fullScreen()));
    }
}
