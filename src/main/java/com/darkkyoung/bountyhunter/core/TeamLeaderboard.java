package com.darkkyoung.bountyhunter.core;

import java.math.BigInteger;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Read-only scoreboard projection; it does not determine or change match results. */
public record TeamLeaderboard(List<Team> teams, Map<Integer, List<MatchState.Standing>> members) {
    public record Team(int rank, int id, BigInteger score) {}
    public record Preview(List<MatchState.Standing> members, int hidden) {}

    public static TeamLeaderboard of(MatchState match) {
        var teams = new ArrayList<Team>();
        BigInteger previous = null;
        int rank = 0;
        for (var team : match.teamStandings()) {
            if (!team.score().equals(previous)) rank = teams.size() + 1;
            teams.add(new Team(rank, team.team(), team.score()));
            previous = team.score();
        }
        var members = new HashMap<Integer, List<MatchState.Standing>>();
        if (!teams.isEmpty()) {
            for (var player : match.standings()) {
                Integer team = match.rules().teams().get(player.player());
                if (team != null) members.computeIfAbsent(team, ignored -> new ArrayList<>()).add(player);
            }
        }
        members.replaceAll((team, rows) -> List.copyOf(rows));
        return new TeamLeaderboard(List.copyOf(teams), Map.copyOf(members));
    }

    public List<MatchState.Standing> membersOf(int team) {
        return members.getOrDefault(team, List.of());
    }

    public Preview preview(int team, UUID local, int limit) {
        var all = membersOf(team);
        if (all.size() <= limit) return new Preview(all, 0);
        var shown = new ArrayList<>(all.subList(0, limit));
        if (shown.stream().noneMatch(row -> row.player().equals(local))) {
            all.stream().skip(limit).filter(row -> row.player().equals(local)).findFirst()
                    .ifPresent(row -> shown.set(limit - 1, row));
        }
        return new Preview(List.copyOf(shown), all.size() - shown.size());
    }
}
