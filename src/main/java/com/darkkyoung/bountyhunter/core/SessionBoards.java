package com.darkkyoung.bountyhunter.core;

import com.darkkyoung.bountyhunter.core.MatchState.Participant;
import com.darkkyoung.bountyhunter.core.MatchState.Stage;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.IntConsumer;
import java.util.function.Predicate;
import java.util.function.Function;
import java.util.random.RandomGenerator;

/** Mutable aggregate confined to one server thread. Persist its immutable snapshot on world save. */
public final class SessionBoards {
    private final Map<UUID, Integer> lastSubmission = new HashMap<>();
    private final Catalog catalog;
    private final RandomGenerator random;
    private MatchState state;

    public SessionBoards(Catalog catalog, RandomGenerator random, MatchState state) {
        this.catalog = catalog;
        this.random = random;
        this.state = state;
    }

    public MatchState snapshot() { return state; }
    public Catalog catalog() { return catalog; }

    public boolean register(UUID player, String name) {
        if (state.stage() != Stage.WAITING || state.participants().containsKey(player)
                || state.participants().size() >= MatchState.MAX_PLAYERS) return false;
        replace(player, new Participant(name, null));
        return true;
    }

    public boolean unregister(UUID player) {
        if (state.stage() != Stage.WAITING || !state.participants().containsKey(player)) return false;
        var players = new HashMap<>(state.participants());
        players.remove(player);
        state = new MatchState(state.matchId(), Stage.WAITING, players);
        return true;
    }

    public boolean start() { return start(id -> e -> true); }
    public boolean start(Function<UUID, Predicate<Catalog.Entry>> eligibility) {
        if (state.stage() != Stage.WAITING || state.participants().isEmpty()) return false;
        var players = new HashMap<UUID, Participant>();
        state.participants().forEach((id, p) -> players.put(id, new Participant(p.name(), Board.start(catalog, random, eligibility.apply(id)))));
        state = new MatchState(state.matchId(), Stage.RUNNING, players);
        return true;
    }

    public boolean finish() {
        if (state.stage() != Stage.RUNNING) return false;
        state = new MatchState(state.matchId(), Stage.FINISHED, state.participants());
        return true;
    }

    public boolean reset() {
        if (state.stage() != Stage.FINISHED) return false;
        state = MatchState.waiting(UUID.randomUUID());
        lastSubmission.clear();
        return true;
    }

    public Board current(UUID player) {
        var participant = state.participants().get(player);
        return participant == null ? null : participant.board();
    }

    public boolean submit(UUID player, UUID matchId, Board.Submission submission, int tick, IntConsumer deduct) {
        return submit(player, matchId, submission, tick, deduct, e -> true);
    }
    public boolean submit(UUID player, UUID matchId, Board.Submission submission, int tick, IntConsumer deduct, Predicate<Catalog.Entry> allowed) {
        if (state.stage() != Stage.RUNNING || !state.matchId().equals(matchId)) return false;
        Board before = current(player);
        Integer last = lastSubmission.get(player);
        if (before == null || (last != null && Integer.compareUnsigned(tick - last, 4) < 0)) return false;
        var transition = before.submit(submission, catalog, random, allowed);
        if (transition.isEmpty()) return false;
        var result = transition.get();
        // The adapter supplies the actual stack mutation, on the same server thread.
        var next = new Participant(state.participants().get(player).name(), result.board());
        deduct.accept(result.consumed());
        replace(player, next);
        lastSubmission.put(player, tick);
        return true;
    }

    private void replace(UUID player, Participant participant) {
        var players = new HashMap<>(state.participants());
        players.put(player, participant);
        state = new MatchState(state.matchId(), state.stage(), players);
    }
}
