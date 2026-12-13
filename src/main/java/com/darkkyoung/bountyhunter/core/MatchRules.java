package com.darkkyoung.bountyhunter.core;

import java.util.*;
import java.util.random.RandomGenerator;

/** World-scoped, saved setup; frozen when the game starts. */
public record MatchRules(int minutes, boolean resetTime, int teamCount, Map<UUID,Integer> teams, Map<String,String> tiers) {
    public static final MatchRules DEFAULT = new MatchRules(0, false, 0, Map.of(), Map.of());
    public MatchRules {
        if (minutes < 0 || minutes > 1440 || (teamCount != 0 && (teamCount < 2 || teamCount > 4)))
            throw new IllegalArgumentException("Invalid game rules");
        teams = Map.copyOf(teams); tiers = Map.copyOf(tiers);
        if (teams.size() > MatchState.MAX_PLAYERS || tiers.size() > 1686 ||
                teams.values().stream().anyMatch(t -> t < 0 || t >= teamCount) ||
                tiers.values().stream().anyMatch(t -> !t.matches("[A-F]")))
            throw new IllegalArgumentException("Invalid team/tier selection");
    }
    public MatchRules duration(int n) { return new MatchRules(n, resetTime, teamCount, teams, tiers); }
    public MatchRules adjustDuration(int delta) {
        return duration((int) Math.clamp((long) Math.max(1, minutes) + delta, 1L, 1440L));
    }
    public MatchRules timeReset(boolean value) { return new MatchRules(minutes, value, teamCount, teams, tiers); }
    public MatchRules mode(int n) { return new MatchRules(minutes, resetTime, n, Map.of(), tiers); }
    public MatchRules assign(UUID id, int team) {
        if (teamCount == 0) return this;
        var copy = new HashMap<>(teams); copy.put(id, team);
        return new MatchRules(minutes, resetTime, teamCount, copy, tiers);
    }
    public MatchRules randomize(Set<UUID> ids, RandomGenerator random) {
        if (teamCount == 0) return this;
        var shuffled = new ArrayList<>(ids); shuffled.sort(UUID::compareTo);
        for (int i = shuffled.size()-1; i > 0; i--) Collections.swap(shuffled, i, random.nextInt(i+1));
        var result = new HashMap<UUID,Integer>();
        for (int i=0;i<shuffled.size();i++) result.put(shuffled.get(i),i%teamCount);
        return new MatchRules(minutes,resetTime,teamCount,result,tiers);
    }
    public MatchRules restrict(Set<UUID> ids) {
        var copy = new HashMap<>(teams); copy.keySet().retainAll(ids);
        return new MatchRules(minutes,resetTime,teamCount,copy,tiers);
    }
    public boolean ready(Set<UUID> ids) {
        return teamCount == 0 || (ids.size() >= teamCount && teams.keySet().containsAll(ids)
                && ids.stream().map(teams::get).distinct().count() == teamCount);
    }
    public MatchRules tier(String id, String value) {
        var copy = new HashMap<>(tiers);
        if (value.equals("default")) copy.remove(id); else copy.put(id,value);
        return new MatchRules(minutes,resetTime,teamCount,teams,copy);
    }
    public static String teamName(int team) {
        return switch (team) { case 0 -> "레드"; case 1 -> "블루"; case 2 -> "그린"; case 3 -> "옐로"; default -> "미배정"; };
    }
}
