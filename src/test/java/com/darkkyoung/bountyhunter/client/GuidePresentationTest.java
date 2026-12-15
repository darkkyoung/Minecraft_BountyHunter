package com.darkkyoung.bountyhunter.client;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.*;

final class GuidePresentationTest {
    @Test void hudCacheReusesPresentationAndEvictsOldEntries() {
        var cache = new HudCache<String, Object>(2);
        var first = cache.get("one", Object::new);
        cache.get("two", Object::new);
        assertSame(first, cache.get("one", Object::new));
        cache.get("three", Object::new);
        assertSame(first, cache.get("one", Object::new));
        var recent = cache.get("three", Object::new);
        assertSame(recent, cache.get("three", Object::new));
        cache.clear();
        assertNotSame(first, cache.get("one", Object::new));
    }

    @Test void draftContainsEveryReviewRowOnceAndDoesNotPriceTheExcludedEgg() {
        var rows = GuideCatalog.ENTRIES;
        assertEquals(1686, rows.size());
        assertEquals(1686, rows.stream().map(GuideCatalog.Entry::id).collect(Collectors.toSet()).size());
        assertEquals(28, rows.stream().filter(GuideCatalog.Entry::newItem).count());
        assertEquals(126, rows.stream().filter(e -> e.tier().equals("제외")).count());
        assertEquals(101, rows.stream().filter(e -> e.status().equals("검토 필요")).count());
        assertEquals(68, rows.stream().filter(e -> e.status().equals("출제 보류")).count());
        assertEquals(1391, rows.stream().filter(e -> e.status().equals("후보")).count());
        assertTrue(rows.stream().anyMatch(e -> e.id().equals("minecraft:frostbite_spawn_egg") && e.tier().equals("제외")));
        assertTrue(rows.stream().filter(e -> e.tier().equals("A")).allMatch(e -> e.quantity() == 1 && e.maximum() == 1));
        assertArrayEquals(new int[]{10, 50, 200, 800, 3500, 15000},
                java.util.stream.Stream.of("F","E","D","C","B","A").mapToInt(GuideCatalog::reward).toArray());
        assertTrue(rows.stream().filter(e -> e.quantity()>0).allMatch(e->e.quantity()==1 && e.maximum()==1));
        assertEquals(0, GuideCatalog.reward("제외"));
        assertTrue(rows.stream().allMatch(e -> e.quantity() > 0 || e.tier().equals("제외")));
    }

    @Test void rouletteMovesEveryCellTogetherAndStopsAtServerWinner() {
        int mid=153,stride=38,winner=40;
        assertEquals(0.0,RouletteMotion.position(0,1000,winner));
        assertEquals(winner,RouletteMotion.position(1000,1000,winner),0.00001);
        double pos=RouletteMotion.position(375,1000,winner);
        assertEquals(stride,RouletteMotion.x(mid,stride,5,pos)-RouletteMotion.x(mid,stride,4,pos));
        assertEquals(mid-stride/2,RouletteMotion.x(mid,stride,winner,winner));
        assertTrue(RouletteMotion.first(0,306,stride)<0);
        assertTrue(RouletteMotion.last(winner,306,stride)>winner);
        assertEquals(4,java.util.stream.IntStream.range(0,4).map(TeamColors::fill).distinct().count());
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

    @Test void rankHudHasIndependentPlacementAndTierColorsAreDistinct(@TempDir Path dir) throws Exception {
        var rank = new HudPlacement(0.13, 0.25, 1.2);
        var bounty = new HudPlacement(0.4, 0.05, 0.8);
        var layout = new HudPreferences.Layout(bounty, rank);
        var path = dir.resolve("hud.properties");
        HudPreferences.write(path, layout);
        assertEquals(layout, HudPreferences.loadLayout(path));
        for (int width : new int[]{320, 640, 960}) {
            var box = rank.box(width, 180, HudPlacement.RANK_WIDTH, HudPlacement.RANK_HEIGHT);
            assertTrue(box.right() <= width - HudPlacement.EDGE);
            assertTrue(box.bottom() <= 180 - HudPlacement.BOTTOM);
        }
        assertEquals(6, GuideCatalog.FILTERS.stream().filter(t -> t.matches("[A-F]"))
                .map(t -> TierPalette.of(t).rim()).distinct().count());
        Files.writeString(path, "horizontal=0.8\nvertical=0.5\nscale=1.1");
        assertEquals(HudPlacement.DEFAULT_RANK, HudPreferences.loadLayout(path).rankings());
        assertEquals(new HudPlacement(0.8, 0.5, 1.1), HudPreferences.load(path));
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
