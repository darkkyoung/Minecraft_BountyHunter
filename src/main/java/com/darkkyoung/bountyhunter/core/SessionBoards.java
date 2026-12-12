package com.darkkyoung.bountyhunter.core;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.IntConsumer;
import java.util.random.RandomGenerator;

/** Confined to the server thread. Entries survive disconnects, not server shutdown. */
public final class SessionBoards {
    private final Map<UUID, Board> boards = new HashMap<>();
    private final Map<UUID, Integer> lastSubmission = new HashMap<>();
    private final Catalog catalog;
    private final RandomGenerator random;

    public SessionBoards(Catalog catalog, RandomGenerator random) {
        this.catalog = catalog;
        this.random = random;
    }

    public Board join(UUID player) {
        return boards.computeIfAbsent(player, id -> Board.start(catalog, random));
    }

    public Board current(UUID player) {
        return boards.get(player);
    }

    public boolean submit(UUID player, Board.Submission submission, int tick, IntConsumer deduct) {
        Board before = current(player);
        Integer last = lastSubmission.get(player);
        if (before == null || (last != null && Integer.compareUnsigned(tick - last, 4) < 0)) return false;
        var transition = before.submit(submission, catalog, random);
        if (transition.isEmpty()) return false;
        var result = transition.get();
        // The adapter supplies the actual stack mutation, on the same server thread.
        deduct.accept(result.consumed());
        boards.put(player, result.board());
        lastSubmission.put(player, tick);
        return true;
    }
}
