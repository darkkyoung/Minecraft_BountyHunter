package com.darkkyoung.bountyhunter.fabric;

import com.darkkyoung.bountyhunter.core.Board;
import com.darkkyoung.bountyhunter.core.MatchState;
import com.darkkyoung.bountyhunter.core.MatchState.Stage;
import com.darkkyoung.bountyhunter.core.MatchStore;
import com.darkkyoung.bountyhunter.core.SessionBoards;
import com.darkkyoung.bountyhunter.fabric.BountyPackets.Snapshot;
import com.darkkyoung.bountyhunter.fabric.BountyPackets.Submit;
import com.darkkyoung.bountyhunter.fabric.BountyPackets.View;
import java.io.IOException;
import java.util.concurrent.ConcurrentHashMap;
import java.util.Map;
import java.util.Random;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.storage.LevelResource;
import org.slf4j.LoggerFactory;

public final class BountyServer {
    public static final String MATCH_FILE = "bountyhunter-match.dat";
    private static final Map<MinecraftServer, WorldMatch> SESSIONS = new ConcurrentHashMap<>();

    private BountyServer() {}

    private static final class WorldMatch {
        private final MatchStore store;
        private final SessionBoards session;
        private MatchState persisted;
        private boolean faulted;

        private WorldMatch(MatchStore store, SessionBoards session, MatchState persisted) {
            this.store = store;
            this.session = session;
            this.persisted = persisted;
        }
    }

    public static void register() {
        BountyPackets.register();
        BountyCommands.register();
        ServerLifecycleEvents.SERVER_STARTED.register(BountyServer::load);
        ServerLifecycleEvents.AFTER_SAVE.register((server, flush, force) -> {
            if (force || !server.overworld().noSave()) save(server);
        });
        ServerLifecycleEvents.SERVER_STOPPED.register(SESSIONS::remove);
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            sync(server, handler.player, -1);
            BountyMenu.show(server, handler.player);
        });
        ServerPlayNetworking.registerGlobalReceiver(Submit.TYPE, (packet, context) -> {
            // Fabric invokes this callback on the server thread.
            var player = context.player();
            var server = player.level().getServer();
            if (server.getPlayerList().getPlayer(player.getUUID()) != player
                    || !canPlay(player)) return;
            var session = session(server);
            if (session != null && submit(session, player, packet, server.getTickCount())) sync(server, player, packet.slot());
        });
    }

    private static void load(MinecraftServer server) {
        var file = server.getWorldPath(LevelResource.ROOT).resolve(MATCH_FILE);
        try {
            var catalog = PlaytestCatalog.load();
            var store = new MatchStore(file, catalog);
            var state = store.load();
            SESSIONS.put(server, new WorldMatch(store, new SessionBoards(catalog, new Random(), state), state));
        } catch (IOException | RuntimeException e) {
            LoggerFactory.getLogger("bountyhunter").error(
                    "Bounty Hunter disabled for this world. Match data was not replaced: {}", file, e);
        }
    }

    private static void save(MinecraftServer server) {
        var world = SESSIONS.get(server);
        if (world == null || world.faulted) return;
        var state = world.session.snapshot();
        if (state == world.persisted) return;
        try {
            world.store.write(state);
            world.persisted = state;
        } catch (IOException | SecurityException e) {
            world.faulted = true;
            LoggerFactory.getLogger("bountyhunter").error("Bounty Hunter disabled after match save failure", e);
            syncAll(server);
        }
    }

    static SessionBoards session(MinecraftServer server) {
        var world = SESSIONS.get(server);
        return world == null || world.faulted ? null : world.session;
    }

    static boolean canPlay(ServerPlayer player) {
        return ServerPlayNetworking.canSend(player, Snapshot.TYPE);
    }

    static void syncAll(MinecraftServer server) {
        server.getPlayerList().getPlayers().forEach(player -> sync(server, player, -1));
    }

    private static void sync(MinecraftServer server, ServerPlayer player, int submittedSlot) {
        if (!canPlay(player)) return;
        var session = session(server);
        var board = session == null ? null : session.current(player.getUUID());
        if (board == null || session.snapshot().stage() != Stage.RUNNING) {
            ServerPlayNetworking.send(player, Snapshot.inactive());
            return;
        }
        var views = board.slots().stream().map(slot -> {
            var entry = slot.entry();
            return new View(entry.itemId(), koreanName(entry.itemId()), entry.tier(), entry.quantity(),
                    entry.reward(), slot.generation());
        }).toList();
        ServerPlayNetworking.send(player, new Snapshot(session.snapshot().matchId(), views, board.score(), submittedSlot));
    }

    static boolean submit(SessionBoards session, ServerPlayer player, Submit packet, int tick) {
        Board board = session.current(player.getUUID());
        if (board == null || !survival(player) || !player.isAlive()) return false;
        ItemStack main = player.getMainHandItem();
        if (packet.offHand() && !main.isEmpty()) return false;
        ItemStack held = packet.offHand() ? player.getOffhandItem() : main;
        if (held.isEmpty()) return false;
        return session.submit(player.getUUID(), packet.matchId(), new Board.Submission(itemId(held), held.getCount(),
                packet.slot(), packet.generation()), tick, held::shrink);
    }

    static boolean survival(ServerPlayer player) {
        return player.gameMode.getGameModeForPlayer() == GameType.SURVIVAL;
    }

    private static String itemId(ItemStack stack) {
        return BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
    }

    private static String koreanName(String id) {
        return switch (id) {
            case "minecraft:dirt" -> "흙";
            case "minecraft:cobblestone" -> "조약돌";
            case "minecraft:oak_log" -> "참나무 원목";
            case "minecraft:birch_log" -> "자작나무 원목";
            case "minecraft:sand" -> "모래";
            case "minecraft:stick" -> "막대기";
            case "minecraft:coal" -> "석탄";
            case "minecraft:iron_ingot" -> "철 주괴";
            default -> id;
        };
    }
}
