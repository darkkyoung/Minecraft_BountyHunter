package com.darkkyoung.bountyhunter.client;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.*;

final class GuidePresentationTest {
    @Test void draftContainsEveryReviewRowOnceAndDoesNotPriceTheExcludedEgg() {
        var rows = GuideCatalog.ENTRIES;
        assertEquals(1686, rows.size());
        assertEquals(1686, rows.stream().map(GuideCatalog.Entry::id).collect(Collectors.toSet()).size());
        assertEquals(28, rows.stream().filter(GuideCatalog.Entry::newItem).count());
        assertEquals(126, rows.stream().filter(e -> e.tier().equals("제외")).count());
        assertEquals(1391, rows.stream().filter(e -> e.status().equals("후보")).count());
        assertTrue(rows.stream().anyMatch(e -> e.id().equals("minecraft:frostbite_spawn_egg") && e.tier().equals("제외")));
        assertTrue(rows.stream().filter(e -> e.tier().equals("A")).allMatch(e -> e.quantity() == 1 && e.maximum() == 1));
        assertEquals(9000, GuideCatalog.reward("A"));
        assertEquals(0, GuideCatalog.reward("제외"));
        assertTrue(rows.stream().allMatch(e -> e.quantity() > 0 || e.tier().equals("제외")));
    }

    @Test void positionsAndScaleStayInBoundsAtDifferentGuiSizes() {
        var center = HudPlacement.DEFAULT.box(427, 240);
        assertEquals(7, center.y());
        assertTrue(Math.abs(center.x() + center.right() - 427) <= 1);
        var pinned = HudPlacement.DEFAULT.at(10000, -10000, 427, 240);
        for (int width : new int[] {320, 427, 960}) {
            var box = pinned.resized(1.5, width, 240).box(width, 240);
            assertTrue(box.x() >= HudPlacement.EDGE && box.right() <= width - HudPlacement.EDGE);
            assertTrue(box.bottom() <= 240 - HudPlacement.BOTTOM);
        }
        assertEquals(HudPlacement.DEFAULT, new HudPlacement(Double.NaN, Double.NaN, Double.POSITIVE_INFINITY));
    }

    @Test void snapsToCenterAndEdges() {
        var draft = HudPlacement.DEFAULT;
        var box = draft.box(427, 240);
        assertEquals(0.5, draft.snappedAt(box.x()+3, box.y()+2, 427, 240).horizontal());
        assertEquals(0.0, draft.snappedAt(9, 9, 427, 240).horizontal());
        assertEquals(0.0, draft.snappedAt(9, 9, 427, 240).vertical());
        assertEquals(1.0, draft.snappedAt(427-HudPlacement.EDGE-box.width()-3, 240-HudPlacement.BOTTOM-box.height()-3, 427, 240).horizontal());
    }

    @Test void preferencesPersistAtomicallyAndMalformedDataFallsBack(@TempDir Path dir) throws Exception {
        var path = dir.resolve("config/bountyhunter-hud.properties");
        assertEquals(HudPlacement.DEFAULT, HudPreferences.load(path));
        var chosen = new HudPlacement(0.93, 0.21, 0.82);
        HudPreferences.write(path, chosen);
        assertEquals(chosen, HudPreferences.load(path));
        Files.writeString(path, "horizontal=invalid");
        assertEquals(HudPlacement.DEFAULT, HudPreferences.load(path));
    }
}
