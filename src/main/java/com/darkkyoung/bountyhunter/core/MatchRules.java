package com.darkkyoung.bountyhunter.core;

import java.util.*;
import java.util.random.RandomGenerator;

/** World-scoped, saved setup; frozen when the game starts. */
public record MatchRules(int minutes, boolean resetTime, int teamCount, Map<UUID,Integer> teams, Map<String,String> tiers, int pvp) {
    public static final int VANILLA=0, NO_FRIENDLY_FIRE=1, NO_PVP=2;
    public MatchRules(int minutes,boolean resetTime,int teamCount,Map<UUID,Integer> teams,Map<String,String> tiers) {
        this(minutes,resetTime,teamCount,teams,tiers,VANILLA);
    }
    public static final MatchRules DEFAULT = new MatchRules(0, false, 0, Map.of(), Map.of());
    public MatchRules {
        if (pvp<VANILLA || pvp>NO_PVP || minutes < 0 || minutes > 1440 || (teamCount != 0 && (teamCount < 2 || teamCount > 4)))
            throw new IllegalArgumentException("Invalid game rules");
        teams = Map.copyOf(teams); tiers = Map.copyOf(tiers);
        if (teams.size() > MatchState.MAX_PLAYERS || tiers.size() > 1686 ||
                teams.values().stream().anyMatch(t -> t < 0 || t >= teamCount) ||
                tiers.values().stream().anyMatch(t -> !t.matches("[A-F]")))
            throw new IllegalArgumentException("Invalid team/tier selection");
    }
    public MatchRules duration(int n) { return new MatchRules(n, resetTime, teamCount, teams, tiers,pvp); }
    public MatchRules adjustDuration(int delta) {
        return duration((int) Math.clamp((long) Math.max(1, minutes) + delta, 1L, 1440L));
    }
    public MatchRules timeReset(boolean value) { return new MatchRules(minutes, value, teamCount, teams, tiers,pvp); }
    public MatchRules mode(int n) { return new MatchRules(minutes, resetTime, n, Map.of(), tiers,pvp); }
    public MatchRules assign(UUID id, int team) {
        if (teamCount == 0) return this;
        var copy = new HashMap<>(teams); copy.put(id, team);
        return new MatchRules(minutes, resetTime, teamCount, copy, tiers,pvp);
    }
    public MatchRules randomize(Set<UUID> ids, RandomGenerator random) {
        if (teamCount == 0) return this;
        var shuffled = new ArrayList<>(ids); shuffled.sort(UUID::compareTo);
        for (int i = shuffled.size()-1; i > 0; i--) Collections.swap(shuffled, i, random.nextInt(i+1));
        var result = new HashMap<UUID,Integer>();
        for (int i=0;i<shuffled.size();i++) result.put(shuffled.get(i),i%teamCount);
        return new MatchRules(minutes,resetTime,teamCount,result,tiers,pvp);
    }
    public MatchRules restrict(Set<UUID> ids) {
        var copy = new HashMap<>(teams); copy.keySet().retainAll(ids);
        return new MatchRules(minutes,resetTime,teamCount,copy,tiers,pvp);
    }
    public boolean ready(Set<UUID> ids) {
        return teamCount == 0 || (ids.size() >= teamCount && teams.keySet().containsAll(ids)
                && ids.stream().map(teams::get).distinct().count() == teamCount);
    }
    public MatchRules combat(int mode) { return new MatchRules(minutes,resetTime,teamCount,teams,tiers,mode); }
    public boolean blocksAttack(UUID attacker, UUID victim) {
        if (attacker.equals(victim)) return false;
        return pvp==NO_PVP || (pvp==NO_FRIENDLY_FIRE && teamCount>0 &&
                teams.containsKey(attacker) && Objects.equals(teams.get(attacker),teams.get(victim)));
    }
    public boolean balanced(Set<UUID> ids) {
        if(!ready(ids)) return false;
        if(teamCount==0) return true;
        int[] counts=new int[teamCount];
        for(UUID id:ids) counts[teams.get(id)]++;
        return Arrays.stream(counts).max().orElse(0)-Arrays.stream(counts).min().orElse(0)<=1;
    }
    public static String combatName(int mode) {
        return switch(mode) {case NO_PVP -> "금지"; case NO_FRIENDLY_FIRE -> "팀킬 금지"; default -> "바닐라";};
    }
    public MatchRules tier(String id, String value) {
        var copy = new HashMap<>(tiers);
        if (value.equals("default")) copy.remove(id); else copy.put(id,value);
        return new MatchRules(minutes,resetTime,teamCount,teams,copy,pvp);
    }
    public static String teamName(int team) {
        return switch (team) { case 0 -> "레드"; case 1 -> "블루"; case 2 -> "그린"; case 3 -> "옐로"; default -> "미배정"; };
    }
}

