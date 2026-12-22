package com.darkkyoung.bountyhunter.core;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Bounded, server-owned match telemetry; no per-frame allocation or event log. */
public record MatchMetrics(int elapsedSeconds, boolean complete, Map<UUID, PlayerStats> players) {
    public static final MatchMetrics EMPTY = new MatchMetrics(0, false, Map.of());
    public static final MatchMetrics NEW = new MatchMetrics(0, true, Map.of());

    public record PlayerStats(List<Integer> tiers, int lucky, long adminGold) {
        public static final PlayerStats ZERO = new PlayerStats(List.of(0,0,0,0,0,0),0,0);
        public PlayerStats {
            tiers = List.copyOf(tiers);
            if (tiers.size()!=6 || tiers.stream().anyMatch(n->n<0) || lucky<0 || adminGold<0)
                throw new IllegalArgumentException("Invalid match statistics");
        }
        public long submissions() { return tiers.stream().mapToLong(Integer::longValue).sum(); }
        public String highest() {
            for (int i=5;i>=0;i--) if(tiers.get(i)>0) return String.valueOf((char)('F'-i));
            return "—";
        }
        PlayerStats submit(String tier) {
            int i='F'-tier.charAt(0);
            if(i<0 || i>=6) throw new IllegalArgumentException("Invalid tier");
            var next=new ArrayList<>(tiers);
            next.set(i,increment(next.get(i)));
            return new PlayerStats(next,lucky,adminGold);
        }
        PlayerStats luckyPurchase() { return new PlayerStats(tiers,increment(lucky),adminGold); }
        PlayerStats grant(long amount) { return new PlayerStats(tiers,lucky,Math.addExact(adminGold,amount)); }
    }

    public MatchMetrics {
        if(elapsedSeconds<0 || players.size()>MatchState.MAX_PLAYERS) throw new IllegalArgumentException("Invalid match statistics");
        players=Map.copyOf(players);
    }
    public static MatchMetrics legacy(MatchState.Stage stage, MatchRules rules, int remaining) {
        return new MatchMetrics(stage==MatchState.Stage.WAITING || remaining<0 ? 0 : Math.max(0,rules.minutes()*60-remaining),false,Map.of());
    }
    private static int increment(int n) { return n==Integer.MAX_VALUE ? n : n+1; }
    public PlayerStats player(UUID id) { return players.getOrDefault(id,PlayerStats.ZERO); }
    public MatchMetrics tick() { return new MatchMetrics(increment(elapsedSeconds),complete,players); }
    public MatchMetrics submit(UUID id,String tier) { return with(id,player(id).submit(tier)); }
    public MatchMetrics lucky(UUID id) { return with(id,player(id).luckyPurchase()); }
    public MatchMetrics grant(UUID id,long amount) { return with(id,player(id).grant(amount)); }
    private MatchMetrics with(UUID id,PlayerStats stats) {
        var copy=new HashMap<>(players);
        copy.put(id,stats);
        return new MatchMetrics(elapsedSeconds,complete,copy);
    }
}
