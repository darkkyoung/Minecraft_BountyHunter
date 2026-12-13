package com.darkkyoung.bountyhunter.core;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

final class BoardTest {
    private static Catalog.Entry entry(String name, int amount, long reward, int weight) {
        return new Catalog.Entry("minecraft:" + name, "F", amount, reward, weight);
    }

    private static final Catalog CATALOG = new Catalog(List.of(
            entry("dirt", 4, 12, 1), entry("oak_log", 2, 20, 2), entry("coal", 3, 25, 3),
            entry("stick", 1, 5, 1), entry("cobblestone", 4, 12, 1)));

    private static Board.Submission request(Board board, int slot) {
        var target = board.slots().get(slot);
        return new Board.Submission(target.entry().itemId(), target.entry().quantity(), slot, target.generation());
    }

    @Test void fillsDistinctSlotsAndReplacesOnlySubmittedSlot() {
        var rng = new Random(19);
        var original = Board.start(CATALOG, rng);
        assertEquals(3, original.slots().stream().map(s -> s.entry().itemId()).distinct().count());
        for (int i = 0; i < Board.SLOT_COUNT; i++) {
            var target = original.slots().get(i);
            var result = original.submit(request(original, i), CATALOG, rng).orElseThrow();
            assertEquals(target.entry().reward(), result.board().score());
            assertEquals(target.entry().quantity(), result.consumed());
            assertEquals(target.generation() + 1, result.board().slots().get(i).generation());
            assertNotEquals(target.entry().itemId(), result.board().slots().get(i).entry().itemId());
            for (int j = 0; j < Board.SLOT_COUNT; j++) if (i != j)
                assertSame(original.slots().get(j), result.board().slots().get(j));
        }
    }

    @Test void wrongItemQuantitySlotGenerationAndOverflowDoNotCommit() {
        var rng = new Random(20);
        var board = Board.start(CATALOG, rng);
        var good = request(board, 0);
        assertTrue(board.submit(new Board.Submission("minecraft:diamond", 64, 0, 1), CATALOG, rng).isEmpty());
        assertTrue(board.submit(new Board.Submission(good.heldItemId(), good.heldCount() - 1, 0, 1), CATALOG, rng).isEmpty());
        assertTrue(board.submit(new Board.Submission(good.heldItemId(), good.heldCount(), 3, 1), CATALOG, rng).isEmpty());
        assertTrue(board.submit(new Board.Submission(good.heldItemId(), good.heldCount(), 0, 0), CATALOG, rng).isEmpty());
        assertTrue(new Board(board.slots(), Long.MAX_VALUE).submit(good, CATALOG, rng).isEmpty());
        var changed = new ArrayList<>(board.slots());
        changed.set(0, new Board.Slot(changed.getFirst().entry(), Long.MAX_VALUE));
        var maxGeneration = new Board(changed, 0);
        assertTrue(maxGeneration.submit(request(maxGeneration, 0), CATALOG, rng).isEmpty());
    }

    @Test void sessionKeepsBoardsIndependentAndReplaysCannotPayTwice() {
        var id = UUID.randomUUID();
        var states = new SessionBoards(CATALOG, new Random(7), MatchState.waiting(id));
        var a = UUID.randomUUID();
        var b = UUID.randomUUID();
        assertTrue(states.register(a, "PlayerA"));
        assertTrue(states.register(b, "PlayerB"));
        assertTrue(states.start());
        var first = states.current(a);
        var second = states.current(b);
        var deducted = new AtomicInteger();
        var req = request(first, 1);
        assertFalse(states.submit(UUID.randomUUID(), id, req, 0, deducted::addAndGet));
        assertTrue(states.submit(a, id, req, 50, deducted::addAndGet));
        var paid = states.current(a);
        assertFalse(states.submit(a, id, request(paid, 0), 51, deducted::addAndGet));
        assertFalse(states.submit(a, id, req, 100, deducted::addAndGet));
        assertEquals(req.heldCount(), deducted.get());
        assertSame(second, states.current(b));
        assertSame(paid, states.current(a));
        assertFalse(paid.equals(first));
    }

    @Test void catalogRejectsBadInputs() {
        assertThrows(IllegalArgumentException.class, () -> new Catalog(CATALOG.entries().subList(0, 3)));
        assertThrows(IllegalArgumentException.class, () -> new Catalog(List.of(
                entry("dirt", 1, 1, 1), entry("dirt", 2, 1, 1), entry("stick", 1, 1, 1), entry("coal", 1, 1, 1))));
        assertThrows(IllegalArgumentException.class, () -> new Catalog.Entry("another:dirt", "F", 1, 1, 1));
        assertThrows(IllegalArgumentException.class, () -> new Catalog.Entry("minecraft:dirt", "Z", 1, 1, 1));
        assertThrows(IllegalArgumentException.class, () -> entry("dirt", 0, 1, 1));
        assertThrows(IllegalArgumentException.class, () -> entry("dirt", 1, 0, 1));
        assertThrows(IllegalArgumentException.class, () -> entry("dirt", 1, 1, 0));
        assertThrows(ArithmeticException.class, () -> new Catalog(List.of(
                entry("dirt", 1, 1, Integer.MAX_VALUE), entry("stick", 1, 1, 1),
                entry("coal", 1, 1, 1), entry("sand", 1, 1, 1))));
    }

    @Test void fullCatalogRandomAmountsRespectRangeAndSavedBoard(@org.junit.jupiter.api.io.TempDir Path dir) throws Exception {
        var entries = List.of(entry("dirt", 32, 10, 100), entry("stick", 32, 10, 100),
                entry("sand", 32, 10, 100), entry("cobblestone", 32, 10, 100));
        var ranges = new java.util.HashMap<String, Catalog.Range>();
        for (var e : entries) ranges.put(e.itemId(), new Catalog.Range(64, "오버월드"));
        var catalog = new Catalog(entries, ranges);
        var random = new Random(9);
        var quantities = new java.util.HashSet<Integer>();
        for (int i = 0; i < 100; i++) {
            var b = Board.start(catalog, random);
            for (var s : b.slots()) {
                assertTrue(s.entry().quantity() >= 32 && s.entry().quantity() <= 64);
                quantities.add(s.entry().quantity());
            }
        }
        assertTrue(quantities.size() > 5);
        var session = new SessionBoards(catalog, random, MatchState.waiting(UUID.randomUUID()));
        session.register(UUID.randomUUID(), "Tester");
        assertTrue(session.start());
        var store = new MatchStore(dir.resolve("match.dat"), catalog);
        store.write(session.snapshot());
        assertEquals(session.snapshot(), store.load());
    }

    @Test void coreCompilesWithJdkOnly() throws Exception {
        var compiler = javax.tools.ToolProvider.getSystemJavaCompiler();
        assertNotNull(compiler);
        Path root = Path.of("src/main/java/com/darkkyoung/bountyhunter/core");
        try (var files = Files.list(root)) {
            var sources = files.filter(p -> p.toString().endsWith(".java")).sorted().toList();
            assertFalse(sources.isEmpty());
            var work = Files.createTempDirectory("bounty-jdk-only");
            try {
                var args = new ArrayList<>(List.of("-classpath", work.toString(), "-d", work.toString()));
                sources.forEach(file -> args.add(file.toString()));
                assertEquals(0, compiler.run(null, null, null, args.toArray(String[]::new)));
            } finally {
                try (var contents = Files.walk(work)) {
                    for (Path path : contents.sorted(java.util.Comparator.reverseOrder()).toList()) Files.delete(path);
                }
            }
        }
    }
}
