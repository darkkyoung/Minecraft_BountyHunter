package com.darkkyoung.bountyhunter.client;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

final class GuideCatalog {
    record Entry(String id, String name, String tier, int quantity, String status, boolean newItem) {}

    static final List<String> FILTERS = List.of("전체", "F", "E", "D", "C", "B", "A", "제외");
    static final List<Entry> ENTRIES = read();

    static int reward(String tier) {
        return switch (tier) {
            case "F" -> 10;
            case "E" -> 30;
            case "D" -> 100;
            case "C" -> 400;
            case "B" -> 1800;
            case "A" -> 9000;
            default -> 0;
        };
    }

    private static List<Entry> read() {
        var stream = GuideCatalog.class.getResourceAsStream("/bountyhunter/guide/26.4.tsv");
        if (stream == null) return List.of();
        try (var reader = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8))) {
            var entries = new ArrayList<Entry>();
            for (String line; (line = reader.readLine()) != null;) {
                if (line.isBlank() || line.startsWith("#")) continue;
                var fields = line.split("\\t");
                if (fields.length != 6) throw new IOException("Invalid guide row");
                entries.add(new Entry(fields[0], fields[1], fields[2], Integer.parseInt(fields[3]), fields[4], fields[5].equals("26.4 추가")));
            }
            return List.copyOf(entries);
        } catch (IOException | IllegalArgumentException e) {
            org.slf4j.LoggerFactory.getLogger("bountyhunter").warn("Could not read the field guide", e);
            return List.of();
        }
    }
}
