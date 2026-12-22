package com.darkkyoung.bountyhunter.fabric;

import com.darkkyoung.bountyhunter.core.Board;
import com.darkkyoung.bountyhunter.core.MatchRules;
import com.darkkyoung.bountyhunter.core.MatchState;
import com.darkkyoung.bountyhunter.core.MatchStore;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.server.MinecraftServer;

/** Test-only bridge; never packaged into the public mod JAR. */
public final class MatchProbeGameTest {
    private MatchProbeGameTest() {}

    public static void seedTeamMatch(Path path, UUID player, String name) {
        var catalog = PlaytestCatalog.load();
        var ids = List.of("minecraft:spruce_boat", "minecraft:cobblestone", "minecraft:beacon");
        var slots = ids.stream().map(id -> catalog.entries().stream().filter(entry -> entry.itemId().equals(id))
                .findFirst().map(entry -> new Board.Slot(entry, 1)).orElseThrow()).toList();
        UUID ally = new UUID(0, 11), rival = new UUID(0, 12), other = new UUID(0, 13);
        var rules = MatchRules.DEFAULT.mode(3).assign(player, 0).assign(ally, 0).assign(rival, 1).assign(other, 2);
        var state = new MatchState(new UUID(0, 20), MatchState.Stage.RUNNING, Map.of(
                player, new MatchState.Participant(name, new Board(slots, 150)),
                ally, new MatchState.Participant("RedScout", new Board(slots, 450)),
                rival, new MatchState.Participant("BlueScout", new Board(slots, 604)),
                other, new MatchState.Participant("GreenScout", new Board(slots, 300))), rules, -1);
        try {
            new MatchStore(path, catalog).write(state);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    public static void readyPlayer(MinecraftServer server) {
        if (!BountyServer.setReady(server, server.getPlayerList().getPlayers().getFirst(), BountyServer.revision(server)))
            throw new AssertionError("Cannot ready dedicated client");
    }

    public static void credit(MinecraftServer server, int amount) {
        if (!BountyServer.grantTestGold(server, server.getPlayerList().getPlayers().getFirst(), amount))
            throw new AssertionError("Cannot credit shop test fixture");
    }

    public static MatchState snapshot(MinecraftServer server) {
        var session = BountyServer.session(server);
        return session == null ? null : session.snapshot();
    }
}

