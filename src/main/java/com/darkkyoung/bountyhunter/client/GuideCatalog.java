package com.darkkyoung.bountyhunter.client;

import com.darkkyoung.bountyhunter.core.FullReview;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

final class GuideCatalog {
    record Entry(String id, String name, String tier, int quantity, int maximum, String status, String condition, boolean newItem) {}

    static final List<String> FILTERS = List.of("전체", "F", "E", "D", "C", "B", "A", "제외");
    static final List<Entry> ENTRIES = full();
    private static List<Entry> current = ENTRIES;
    private static boolean single = true;
    private static java.util.Map<String,String> savedOverrides = java.util.Map.of();
    static void setSingle(boolean value) { if(single==value)return; single = value; rebuild(savedOverrides); }
    private static final java.util.Map<String, Entry> BASE = ENTRIES.stream()
            .collect(java.util.stream.Collectors.toUnmodifiableMap(Entry::id, e -> e));
    static List<Entry> entries() { return current; }
    static Entry base(String id) { return BASE.get(id); }
    static String searchable(String text) {
        return java.text.Normalizer.normalize(text, java.text.Normalizer.Form.NFKC)
                .toLowerCase(java.util.Locale.ROOT).replaceAll("[\\s_\\-]+", "");
    }
    static void setOverrides(java.util.Map<String,String> overrides) {
        if(savedOverrides.equals(overrides))return;
        rebuild(overrides);
    }
    private static void rebuild(java.util.Map<String,String> overrides) {
        savedOverrides = java.util.Map.copyOf(overrides);
        var base = single ? ENTRIES : full(false);
        if (overrides.isEmpty()) { current = base; return; }
        current = base.stream().map(e -> {
            String tier = overrides.get(e.id());
            if (tier == null) return e;
            int cap = switch(tier) { case "A" -> 1; case "B" -> 4; case "C" -> 16; default -> 64; };
            return new Entry(e.id(), e.name(), tier, Math.min(e.quantity(), cap), Math.min(e.maximum(), cap), e.status(), e.condition(), e.newItem());
        }).sorted(java.util.Comparator.comparingInt((Entry e) -> FILTERS.indexOf(e.tier())).thenComparing(Entry::id)).toList();
    }
    private static List<Entry> full() { return full(true); }
    private static List<Entry> full(boolean single) {
        var old = new java.util.HashMap<String, Entry>();
        read().forEach(e -> old.put(e.id(), e));
        return FullReview.ROWS.stream().map(row -> {
            var before = old.get(row.id());
            return new Entry(row.id(), before == null ? row.id() : before.name(), row.tier(), single && row.min()>0 ? 1 : row.min(), single && row.max()>0 ? 1 : row.max(), row.status(), row.condition(), before != null && before.newItem());
        }).sorted(java.util.Comparator.comparingInt((Entry e) -> FILTERS.indexOf(e.tier())).thenComparing(Entry::id)).toList();
    }

    static int reward(String tier) {
        if (single) return FullReview.singleReward(tier);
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
                entries.add(new Entry(fields[0], fields[1], fields[2], Integer.parseInt(fields[3]), Integer.parseInt(fields[3]), fields[4], "", fields[5].equals("26.4 추가")));
            }
            return List.copyOf(entries);
        } catch (IOException | IllegalArgumentException e) {
            org.slf4j.LoggerFactory.getLogger("bountyhunter").warn("Could not read the field guide", e);
            return List.of();
        }
    }
}
