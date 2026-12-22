package com.darkkyoung.bountyhunter.core;

import java.math.BigInteger;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/** A complete per-world snapshot, independent of Fabric and Minecraft. */
public record MatchState(UUID matchId, Stage stage, Map<UUID, Participant> participants, MatchRules rules, int remainingSeconds, Map<UUID, BigInteger> spent, Map<UUID, ShopUsage> shopUsage, MatchMetrics metrics) {
    public MatchState(UUID matchId, Stage stage, Map<UUID, Participant> participants, MatchRules rules, int remainingSeconds, Map<UUID, BigInteger> spent, Map<UUID, ShopUsage> shopUsage) {
        this(matchId,stage,participants,rules,remainingSeconds,spent,shopUsage,MatchMetrics.legacy(stage,rules,remainingSeconds));
    }
    public MatchState(UUID matchId, Stage stage, Map<UUID, Participant> participants, MatchRules rules, int remainingSeconds, Map<UUID, BigInteger> spent) {
        this(matchId, stage, participants, rules, remainingSeconds, spent, Map.of());
    }
    public MatchState(UUID matchId, Stage stage, Map<UUID, Participant> participants, MatchRules rules, int remainingSeconds) {
        this(matchId, stage, participants, rules, remainingSeconds, Map.of());
    }
    public MatchState(UUID matchId, Stage stage, Map<UUID, Participant> participants) {
        this(matchId,stage,participants,MatchRules.DEFAULT,-1);
    }
    public static final int MAX_PLAYERS = 1000;
    public enum Stage { WAITING, RUNNING, FINISHED }

    public record Participant(String name, Board board) {
        public Participant {
            if (name == null || name.length() > 16 || !name.matches("[\\p{L}\\p{N}_]{1,16}"))
                throw new IllegalArgumentException("Invalid player name");
        }
    }

    public record Standing(int rank, UUID player, String name, long score) {}

    public MatchState {
        Objects.requireNonNull(matchId);
        Objects.requireNonNull(stage);
        Objects.requireNonNull(rules);
        if (remainingSeconds < -1 || remainingSeconds > 86400) throw new IllegalArgumentException("Invalid remaining time");
        if (stage != Stage.WAITING && !rules.ready(participants.keySet())) throw new IllegalArgumentException("Invalid team assignment");
        participants = Map.copyOf(participants);
        spent = Map.copyOf(spent);
        shopUsage = Map.copyOf(shopUsage);
        Objects.requireNonNull(metrics);
        if (!participants.keySet().containsAll(metrics.players().keySet())
                || (stage==Stage.WAITING && (metrics.elapsedSeconds()!=0 || !metrics.players().isEmpty())))
            throw new IllegalArgumentException("Invalid match statistics");
        if ((stage == Stage.WAITING && !shopUsage.isEmpty()) || !participants.keySet().containsAll(shopUsage.keySet()))
            throw new IllegalArgumentException("Invalid shop history");
        if ((stage == Stage.WAITING && !spent.isEmpty()) || !participants.keySet().containsAll(spent.keySet())
                || spent.values().stream().anyMatch(value -> value.signum() < 0 || value.toString().length() > 22))
            throw new IllegalArgumentException("Invalid wallet history");
        if (!spent.isEmpty()) {
            var balances = new java.util.HashMap<Object, BigInteger>();
            var teams = rules.teams();
            for (var player : participants.entrySet()) {
                Object account = rules.teamCount() == 0 ? player.getKey() : teams.get(player.getKey());
                balances.merge(account, BigInteger.valueOf(score(player.getValue()))
                        .subtract(spent.getOrDefault(player.getKey(), BigInteger.ZERO)), BigInteger::add);
            }
            if (balances.values().stream().anyMatch(value -> value.signum() < 0))
                throw new IllegalArgumentException("Wallet overdrawn");
        }
        if (participants.size() > MAX_PLAYERS || (stage != Stage.WAITING && participants.isEmpty())
                || participants.values().stream().anyMatch(p -> (p.board() == null) != (stage == Stage.WAITING)))
            throw new IllegalArgumentException("Invalid match stage or participant data");
    }

    public static MatchState waiting(UUID matchId) {
        return new MatchState(matchId, Stage.WAITING, Map.of());
    }

    public ShopUsage usage(UUID player) {
        return shopUsage.getOrDefault(player, ShopUsage.NONE);
    }

    public BigInteger balance(UUID player) {
        var participant = participants.get(player);
        if (participant == null || participant.board() == null) return BigInteger.ZERO;
        if (rules.teamCount() == 0) return BigInteger.valueOf(participant.board().score())
                .subtract(spent.getOrDefault(player, BigInteger.ZERO));
        var team = rules.teams().get(player);
        return participants.entrySet().stream().filter(e -> Objects.equals(rules.teams().get(e.getKey()), team))
                .map(e -> BigInteger.valueOf(score(e.getValue())).subtract(spent.getOrDefault(e.getKey(), BigInteger.ZERO)))
                .reduce(BigInteger.ZERO, BigInteger::add);
    }

    public Map<UUID,BigInteger> balances() {
        var result=new java.util.HashMap<UUID,BigInteger>();
        if(rules.teamCount()==0) {
            participants.forEach((id,p)->result.put(id,BigInteger.valueOf(score(p)).subtract(spent.getOrDefault(id,BigInteger.ZERO))));
        } else {
            var totals=new java.util.HashMap<Integer,BigInteger>();
            participants.forEach((id,p)->{
                Integer team=rules.teams().get(id);
                if(team!=null) totals.merge(team,BigInteger.valueOf(score(p)).subtract(spent.getOrDefault(id,BigInteger.ZERO)),BigInteger::add);
            });
            participants.keySet().forEach(id->result.put(id,totals.getOrDefault(rules.teams().get(id),BigInteger.ZERO)));
        }
        return Map.copyOf(result);
    }

    public List<Standing> standings() {
        var sorted = participants.entrySet().stream()
                .sorted(Comparator.<Map.Entry<UUID, Participant>>comparingLong(e -> rankingScore(e.getKey(), e.getValue())).reversed()
                        .thenComparing(e -> e.getValue().name(), String.CASE_INSENSITIVE_ORDER)
                        .thenComparing(Map.Entry::getKey)).toList();
        var result = new ArrayList<Standing>(sorted.size());
        int rank = 0;
        long previous = -1;
        for (int i = 0; i < sorted.size(); i++) {
            var p = sorted.get(i);
            long score = rankingScore(p.getKey(), p.getValue());
            if (score != previous) rank = i + 1;
            result.add(new Standing(rank, p.getKey(), p.getValue().name(), score));
            previous = score;
        }
        return List.copyOf(result);
    }

    public record TeamStanding(int team, java.math.BigInteger score) {}
    public List<TeamStanding> teamStandings() {
        if (rules.teamCount() == 0) return List.of();
        var result = new ArrayList<TeamStanding>();
        for (int t = 0; t < rules.teamCount(); t++) {
            final int team = t;
            var total = participants.entrySet().stream()
                    .filter(p -> java.util.Objects.equals(rules.teams().get(p.getKey()), team))
                    .map(p -> BigInteger.valueOf(score(p.getValue())).subtract(spent.getOrDefault(p.getKey(), BigInteger.ZERO)))
                    .reduce(java.math.BigInteger.ZERO, java.math.BigInteger::add);
            result.add(new TeamStanding(t, total));
        }
        return result.stream().sorted(Comparator.comparing(TeamStanding::score).reversed().thenComparingInt(TeamStanding::team)).toList();
    }

    public List<Standing> winners() {
        return stage == Stage.FINISHED ? standings().stream().takeWhile(p -> p.rank() == 1).toList() : List.of();
    }

    // Team member rows describe earned contribution; the team owns the spendable wallet.
    private long rankingScore(UUID player, Participant participant) {
        return rules.teamCount() == 0 ? balance(player).longValueExact() : score(participant);
    }
    private static long score(Participant participant) {
        return participant.board() == null ? 0 : participant.board().score();
    }
}

