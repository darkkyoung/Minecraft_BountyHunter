package com.darkkyoung.bountyhunter.core;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;

/** Exact owner-reviewed item rows. No Fabric or client classes. */
public final class FullReview {
    public record Row(String id, String tier, int min, int max, String status, String condition) {
        public boolean candidate() { return status.equals("후보"); }
    }
    public static final List<Row> ROWS = load();
    private FullReview() {}
    public static int reward(String tier) {
        return switch (tier) {
            case "F" -> 10; case "E" -> 30; case "D" -> 100;
            case "C" -> 400; case "B" -> 1800; case "A" -> 9000;
            default -> 0;
        };
    }
    /** Alpha 17 single-item economy. Old reward() remains for saved bulk matches. */
    public static int singleReward(String tier) {
        return switch (tier) {
            case "F" -> 10; case "E" -> 50; case "D" -> 200;
            case "C" -> 800; case "B" -> 3500; case "A" -> 15000;
            default -> 0;
        };
    }
    private static List<Row> load() {
        var stream = FullReview.class.getResourceAsStream("/bountyhunter/guide/26.4-full.tsv");
        if (stream == null) throw new IllegalStateException("Missing 26.4 full review");
        try (var reader = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8))) {
            var rows = new ArrayList<Row>();
            var ids = new HashSet<String>();
            for (String line; (line = reader.readLine()) != null;) {
                if (line.isBlank() || line.startsWith("#")) continue;
                var f = line.split("\\t", -1);
                if (f.length != 6 || !ids.add(f[0])) throw new IOException("Invalid/duplicate review row: " + line);
                int min = Integer.parseInt(f[2]), max = Integer.parseInt(f[3]);
                if (!f[0].matches("minecraft:[a-z0-9_./-]{1,80}") || min < 0 || max < min || max > 64
                        || (f[1].equals("제외") ? min != 0 || max != 0 : min < 1 || reward(f[1]) == 0)
                        || (f[1].equals("A") && (min != 1 || max != 1)))
                    throw new IOException("Invalid review range: " + line);
                rows.add(new Row(f[0], f[1], min, max, f[4], f[5]));
            }
            if (rows.size() != 1686) throw new IOException("Expected 1686 item IDs");
            return List.copyOf(rows);
        } catch (IOException | IllegalArgumentException e) { throw new IllegalStateException("Invalid full review", e); }
    }
}
