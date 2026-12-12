package com.darkkyoung.bountyhunter.core;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/** A complete per-world snapshot, independent of Fabric and Minecraft. */
public record MatchState(UUID matchId, Stage stage, Map<UUID, Participant> participants) {
    public static final int MAX_PLAYERS = 1000;
    public enum Stage { WAITING, RUNNING, FINISHED }

    public record Participant(String name, Board board) {
        public Participant {
            if (name == null || !name.matches("[A-Za-z0-9_]{1,16}"))
                throw new IllegalArgumentException("Invalid player name");
        }
    }

    public record Standing(int rank, UUID player, String name, long score) {}

    public MatchState {
        Objects.requireNonNull(matchId);
        Objects.requireNonNull(stage);
        participants = Map.copyOf(participants);
        if (participants.size() > MAX_PLAYERS || (stage != Stage.WAITING && participants.isEmpty())
                || participants.values().stream().anyMatch(p -> (p.board() == null) != (stage == Stage.WAITING)))
            throw new IllegalArgumentException("Invalid match stage or participant data");
    }

    public static MatchState waiting(UUID matchId) {
        return new MatchState(matchId, Stage.WAITING, Map.of());
    }

    public List<Standing> standings() {
        var sorted = participants.entrySet().stream()
                .sorted(Comparator.<Map.Entry<UUID, Participant>>comparingLong(e -> score(e.getValue())).reversed()
                        .thenComparing(e -> e.getValue().name(), String.CASE_INSENSITIVE_ORDER)
                        .thenComparing(Map.Entry::getKey)).toList();
        var result = new ArrayList<Standing>(sorted.size());
        int rank = 0;
        long previous = -1;
        for (int i = 0; i < sorted.size(); i++) {
            var p = sorted.get(i);
            long score = score(p.getValue());
            if (score != previous) rank = i + 1;
            result.add(new Standing(rank, p.getKey(), p.getValue().name(), score));
            previous = score;
        }
        return List.copyOf(result);
    }

    public List<Standing> winners() {
        return stage == Stage.FINISHED ? standings().stream().takeWhile(p -> p.rank() == 1).toList() : List.of();
    }

    private static long score(Participant participant) {
        return participant.board() == null ? 0 : participant.board().score();
    }
}
