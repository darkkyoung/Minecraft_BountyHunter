package com.darkkyoung.bountyhunter.fabric;

import com.darkkyoung.bountyhunter.core.MatchState;
import com.darkkyoung.bountyhunter.core.TeamLeaderboard;
import java.math.BigInteger;
import java.nio.file.Files;
import java.nio.file.StandardOpenOption;
import java.io.IOException;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.storage.LevelResource;
import org.slf4j.LoggerFactory;

/** Result projection and one-shot presentation; never modifies the winning balance. */
final class FinalResults {
    private FinalResults() {}

    static BountyPackets.Statistics statistics(MatchState state) {
        var rows=state.standings().stream().map(row->{
            var id=row.player();var p=state.participants().get(id);
            var stats=state.metrics().player(id);var usage=state.usage(id);
            return new BountyPackets.StatRow(id,row.name(),row.rank(),state.rules().teams().getOrDefault(id,-1),
                    p.board().score(),state.spent().getOrDefault(id,BigInteger.ZERO).toString(),
                    stats.tiers(),usage.track(),usage.refresh(),usage.eye(),usage.hunt(),stats.lucky(),stats.adminGold());
        }).toList();
        return new BountyPackets.Statistics(state.matchId(),state.metrics().elapsedSeconds(),state.metrics().complete(),
                BountyCommands.outcome(state),TeamLeaderboard.of(state).teams(),rows);
    }

    static void countdown(MinecraftServer server,MatchState state,int second) {
        for(var id:state.participants().keySet()) {
            var p=server.getPlayerList().getPlayer(id);
            if(p==null) continue;
            String name=p.getGameProfile().name();
            BountyServer.command(server,"title "+name+" times 0 20 0");
            BountyServer.command(server,"title "+name+" subtitle {\"text\":\"경기 종료까지\",\"color\":\"yellow\"}");
            BountyServer.command(server,"title "+name+" title {\"text\":\""+second+"\",\"color\":\""+(second<=3?"red":"gold")+"\",\"bold\":true}");
            BountyServer.command(server,"execute as "+name+" at @s run playsound minecraft:block.note_block.pling master @s ~ ~ ~ 0.85 "+(second<=3?1.45:0.9));
        }
    }

    static void celebrate(MinecraftServer server,MatchState state) {
        String result=BountyCommands.outcome(state);
        // Participant names are validated letters/numbers/underscore; outcome contains no JSON delimiters.
        for(var player:server.getPlayerList().getPlayers()) {
            if(!state.participants().containsKey(player.getUUID())) continue;
            String name=player.getGameProfile().name();
            BountyServer.command(server,"title "+name+" times 5 80 20");
            BountyServer.command(server,"title "+name+" subtitle {\"text\":\""+result+"\",\"color\":\"yellow\",\"bold\":true}");
            BountyServer.command(server,"title "+name+" title {\"text\":\"경기 종료!\",\"color\":\"gold\",\"bold\":true}");
            BountyServer.command(server,"execute as "+name+" at @s run playsound minecraft:ui.toast.challenge_complete master @s ~ ~ ~ 0.9 1.0");
        }
    }

    static void archive(MinecraftServer server,MatchState state) {
        var data=statistics(state);
        var result=new StringBuilder("match\t").append(data.match()).append("\nelapsed_seconds\t").append(data.elapsed())
                .append("\ncomplete_history\t").append(data.complete()).append("\nwinner\t").append(data.winner()).append("\n");
        result.append("team_rank\tteam\tbalance\n");
        for(var team:data.teams()) result.append(team.rank()).append('\t').append(team.id()).append('\t').append(team.score()).append('\n');
        result.append("rank\tplayer\tteam\tearned\tspent\tF\tE\tD\tC\tB\tA\tcompass\trefresh\teye\thunt\tlucky\tadmin_gold\n");
        for(var row:data.rows()) {
            result.append(row.rank()).append('\t').append(row.name()).append('\t').append(row.team()).append('\t')
                    .append(row.earned()).append('\t').append(row.spent());
            for(int n:row.tiers()) result.append('\t').append(n);
            result.append('\t').append(row.track()).append('\t').append(row.refresh()).append('\t').append(row.eye())
                    .append('\t').append(row.hunt()).append('\t').append(row.lucky()).append('\t').append(row.adminGold()).append('\n');
        }
        var directory=server.getWorldPath(LevelResource.ROOT).resolve("bountyhunter-results");
        try {
            Files.createDirectories(directory);
            var file=directory.resolve(data.match()+".tsv");
            if(!Files.exists(file)) Files.writeString(file,result.toString(),StandardOpenOption.CREATE_NEW);
        } catch(IOException | SecurityException failure) {
            LoggerFactory.getLogger("bountyhunter").warn("Could not archive match statistics",failure);
        }
    }
}
