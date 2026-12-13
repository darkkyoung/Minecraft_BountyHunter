package com.darkkyoung.bountyhunter.fabric;

import com.darkkyoung.bountyhunter.core.Board;
import com.darkkyoung.bountyhunter.core.Catalog;
import java.util.function.Predicate;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.level.Level;
import com.darkkyoung.bountyhunter.core.MatchState;
import com.darkkyoung.bountyhunter.core.TeamLeaderboard;
import com.darkkyoung.bountyhunter.core.MatchRules;
import java.util.UUID;
import java.util.HashMap;
import java.util.function.UnaryOperator;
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
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.network.chat.Component;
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
        private MatchStore store;
        private SessionBoards session;
        private boolean legacy;
        private int countdownTicks;
        private int countdownSeconds = 5;
        private int playTicks;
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
        ServerTickEvents.END_SERVER_TICK.register(BountyServer::tickCountdown);
        ServerTickEvents.END_SERVER_TICK.register(BountyServer::tickGame);
        ServerLifecycleEvents.AFTER_SAVE.register((server, flush, force) -> {
            if (force || !server.overworld().noSave()) save(server);
        });
        ServerLifecycleEvents.SERVER_STOPPING.register(BountyServer::cancelCountdown);
        ServerLifecycleEvents.SERVER_STOPPED.register(SESSIONS::remove);
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
            var session = session(server);
            boolean participant = session != null && session.snapshot().participants().containsKey(handler.player.getUUID());
            restoreCountdownMode(handler.player);
            if (participant && countingDown(server)) cancelCountdown(server);
        });
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            restoreCountdownMode(handler.player);
            if (countingDown(server)) cancelCountdown(server);
            syncTiers(server,handler.player);
            sync(server, handler.player, -1);
            syncRankings(server, java.util.List.of(handler.player));
            BountyMenu.show(server, handler.player);
        });
        ServerPlayNetworking.registerGlobalReceiver(Submit.TYPE, (packet, context) -> {
            // Fabric invokes this callback on the server thread.
            var player = context.player();
            var server = player.level().getServer();
            if (server.getPlayerList().getPlayer(player.getUUID()) != player
                    || !canPlay(player)) return;
            var session = session(server);
            if (session != null && submit(session, player, packet, server.getTickCount())) {
                sync(server, player, packet.slot());
                syncRankings(server, server.getPlayerList().getPlayers());
                player.swing(packet.offHand() ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND,
                        net.minecraft.world.item.component.SwingAnimation.DEFAULT, true);
                String name = player.getGameProfile().name();
                command(server, "execute as " + name + " at @s run playsound minecraft:entity.experience_orb.pickup master @s ~ ~ ~ 0.8 1.4");
                command(server, "execute as " + name + " at @s run particle minecraft:happy_villager ~ ~1 ~ 0.25 0.25 0.25 0 8 normal @s");
            }
        });
    }

    private static void load(MinecraftServer server) {
        var file = server.getWorldPath(LevelResource.ROOT).resolve(MATCH_FILE);
        try {
            var catalog = PlaytestCatalog.load();
            var store = new MatchStore(file, catalog);
            MatchState state;
            boolean legacy = false;
            try {
                state = store.load();
            } catch (IOException mismatch) {
                // Only the known previous catalog is a valid fallback; corruption remains fatal.
                if (!"Match catalog mismatch".equals(mismatch.getMessage())) throw mismatch;
                catalog = PlaytestCatalog.loadBulk();
                store = new MatchStore(file, catalog);
                try { state = store.load(); }
                catch (IOException bulkMismatch) {
                    if (!"Match catalog mismatch".equals(bulkMismatch.getMessage())) throw bulkMismatch;
                    catalog = PlaytestCatalog.loadLegacy();
                    store = new MatchStore(file, catalog);
                    state = store.load();
                }
                legacy = true;
            }
            var world = new WorldMatch(store, new SessionBoards(catalog, new Random(), state), state);
            world.legacy = legacy;
            SESSIONS.put(server, world);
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

    // The tag travels with vanilla player data; an interrupted countdown can be
    // recovered on login even after a crash. Only tagged survival participants change mode.
    private static final String COUNTDOWN_TAG = "bountyhunter.countdown_survival";
    private static void restoreCountdownMode(ServerPlayer player) {
        if (player.removeTag(COUNTDOWN_TAG)) {
            if (player.gameMode.getGameModeForPlayer() == GameType.ADVENTURE)
                player.setGameMode(GameType.SURVIVAL);
        }
    }

    static int countdownSeconds(MinecraftServer server) {
        var world = SESSIONS.get(server);
        return world == null ? 5 : world.countdownSeconds;
    }
    static boolean setCountdownSeconds(MinecraftServer server, int seconds) {
        var world = SESSIONS.get(server);
        if (world == null || world.faulted || countingDown(server)
                || world.session.snapshot().stage() != Stage.WAITING
                || (seconds != 3 && seconds != 5 && seconds != 10)) return false;
        world.countdownSeconds = seconds;
        return true;
    }
    private static void restoreCountdownPlayers(MinecraftServer server, SessionBoards session) {
        for (var id : session.snapshot().participants().keySet()) {
            var player = server.getPlayerList().getPlayer(id);
            if (player != null) restoreCountdownMode(player);
        }
    }

    static boolean countingDown(MinecraftServer server) {
        var world = SESSIONS.get(server);
        return world != null && world.countdownTicks > 0;
    }

    static Map<UUID,String> online(MinecraftServer server) {
        var result = new HashMap<UUID,String>();
        for (var player : server.getPlayerList().getPlayers())
            result.put(player.getUUID(), player.getGameProfile().name());
        return result;
    }
    static boolean configure(MinecraftServer server, UnaryOperator<MatchRules> change) {
        var session = session(server);
        if (session == null || countingDown(server) || session.snapshot().stage() != Stage.WAITING) return false;
        try {
            if(!session.configure(change.apply(session.snapshot().rules()).restrict(online(server).keySet())))return false;
            server.getPlayerList().getPlayers().forEach(p->syncTiers(server,p));
            return true;
        }
        catch (IllegalArgumentException failure) { return false; }
    }
    static boolean beginCountdown(MinecraftServer server) {
        var world = SESSIONS.get(server);
        var session = session(server);
        if (world == null || session == null || world.countdownTicks != 0 ||
                session.snapshot().stage() != Stage.WAITING) return false;
        var online = online(server);
        if (online.isEmpty() || !session.roster(online) || !session.snapshot().rules().ready(online.keySet())
                || !allReady(server, session, false)) return false;
        world.countdownTicks = world.countdownSeconds * 20;
        try {
            for (var id : session.snapshot().participants().keySet()) {
                var player = server.getPlayerList().getPlayer(id);
                if (!player.addTag(COUNTDOWN_TAG)) throw new IllegalStateException("Could not mark countdown participant");
                player.setGameMode(GameType.ADVENTURE);
                BountyMenu.clearMenu(player, true);
            }
        } catch (RuntimeException failure) {
            cancelCountdown(server);
            return false;
        }
        countdownTitle(server, session, world.countdownSeconds);
        return true;
    }

    static boolean cancelCountdown(MinecraftServer server) {
        var world = SESSIONS.get(server);
        if (world == null || world.countdownTicks <= 0) return false;
        world.countdownTicks = 0;
        restoreCountdownPlayers(server, world.session);
        for (var id : world.session.snapshot().participants().keySet()) {
            var player = server.getPlayerList().getPlayer(id);
            if (player != null) command(server, "title " + player.getGameProfile().name() + " clear");
        }
        return true;
    }

    private static boolean allReady(MinecraftServer server, SessionBoards session, boolean countdown) {
        return session.snapshot().participants().keySet().stream().allMatch(id -> {
            var player = server.getPlayerList().getPlayer(id);
            return player != null && player.isAlive() && canPlay(player) && (countdown
                    ? player.gameMode.getGameModeForPlayer() == GameType.ADVENTURE
                    : survival(player));
        });
    }

    private static void tickCountdown(MinecraftServer server) {
        var world = SESSIONS.get(server);
        if (world == null || world.countdownTicks <= 0) return;
        var session = session(server);
        if (session == null || session.snapshot().stage() != Stage.WAITING || !allReady(server, session, true)) {
            cancelCountdown(server);
            server.getPlayerList().getPlayers().forEach(p -> p.sendSystemMessage(Component.literal("[바운티 헌터] 참가 상태가 변경되어 시작을 취소했습니다.")));
            return;
        }
        int remaining = --world.countdownTicks;
        if (remaining == 0) {
            restoreCountdownPlayers(server, session);
            try {
                if (!session.start(id -> eligible(session.catalog(), server.getPlayerList().getPlayer(id)))) return;
                world.playTicks = 0;
                if (session.snapshot().rules().resetTime()) command(server, "time of minecraft:overworld set 0");
            } catch (RuntimeException failure) {
                LoggerFactory.getLogger("bountyhunter").error("Game start failed", failure);
                server.getPlayerList().getPlayers().forEach(p -> p.sendSystemMessage(Component.literal("[바운티 헌터] 게임 시작 실패 · /bountyhunter")));
                return;
            }
            // No menu or chat announcement after closing the countdown screen.
            syncAll(server);
            countdownTitle(server, session, 0);
        } else if (remaining % 20 == 0) {
            countdownTitle(server, session, remaining / 20);
        }
    }

    private static void tickGame(MinecraftServer server) {
        var world = SESSIONS.get(server);
        var session = session(server);
        if (world == null || session == null || session.snapshot().stage() != Stage.RUNNING) return;
        if (++world.playTicks < 20) return;
        world.playTicks = 0;
        boolean ended = session.tickSecond();
        var state = session.snapshot();
        if (ended) {
            syncAll(server);
            server.getPlayerList().getPlayers().forEach(p -> {
                BountyMenu.show(server,p);
                p.sendSystemMessage(Component.literal("[바운티 헌터] 제한 시간 종료 · " + BountyCommands.outcome(state)));
            });
            save(server);
            return;
        }
        if (state.remainingSeconds() < 0 && state.rules().teamCount() == 0) return;
        var scores = state.teamStandings();
        for (var id : state.participants().keySet()) {
            var p = server.getPlayerList().getPlayer(id);
            if (p == null) continue;
            int time = state.remainingSeconds();
            String label = time < 0 ? "시간 무제한" : String.format(java.util.Locale.ROOT,"%02d:%02d:%02d",time/3600,time/60%60,time%60);
            Integer team = state.rules().teams().get(id);
            if (team != null) label += " · " + MatchRules.teamName(team) + " " + scores.stream().filter(t -> t.team()==team).findFirst().orElseThrow().score() + " G";
            p.sendSystemMessage(Component.literal(label),true);
        }
    }

    private static void countdownTitle(MinecraftServer server, SessionBoards session, int second) {
        // AllBlocks BlockRaceSetupManager: five gold numbers, ascending pling, green start.
        float pitch = switch (second) { case 5 -> 0.65F; case 4 -> 0.78F; case 3 -> 0.93F; case 2 -> 1.10F; case 1 -> 1.30F; case 0 -> 1.65F; default -> 0.65F; };
        String title = second == 0 ? "시작!" : Integer.toString(second);
        String color = second == 0 ? "green" : "gold";
        for (var id : session.snapshot().participants().keySet()) {
            var player = server.getPlayerList().getPlayer(id);
            if (player == null) continue;
            String name = player.getGameProfile().name();
            command(server, "title " + name + " times " + (second == 0 ? "0 30 10" : "0 20 0"));
            command(server, "title " + name + " title {\"text\":\"" + title + "\",\"color\":\"" + color + "\",\"bold\":true}");
            command(server, "execute as " + name + " at @s run playsound minecraft:block.note_block.pling master @s ~ ~ ~ " + (second == 0 ? "1.0 " : "0.9 ") + pitch);
        }
    }

    private static void command(MinecraftServer server, String command) {
        server.getCommands().performPrefixedCommand(server.createCommandSourceStack().withSuppressedOutput(), command);
    }

    static void useLatestCatalogAfterReset(MinecraftServer server) {
        var world = SESSIONS.get(server);
        if (world == null || !world.legacy) return;
        var catalog = PlaytestCatalog.load();
        world.store = new MatchStore(server.getWorldPath(LevelResource.ROOT).resolve(MATCH_FILE), catalog);
        world.session = new SessionBoards(catalog, new Random(), world.session.snapshot());
        world.legacy = false;
    }

    static SessionBoards session(MinecraftServer server) {
        var world = SESSIONS.get(server);
        return world == null || world.faulted ? null : world.session;
    }

    private static void syncTiers(MinecraftServer server,ServerPlayer p) {
        var session=session(server);
        if(session!=null && ServerPlayNetworking.canSend(p,BountyPackets.TierConfig.TYPE))
            ServerPlayNetworking.send(p,new BountyPackets.TierConfig(session.snapshot().rules().tiers()));
    }

    static boolean canPlay(ServerPlayer player) {
        return ServerPlayNetworking.canSend(player, Snapshot.TYPE);
    }

    static void syncAll(MinecraftServer server) {
        var players = server.getPlayerList().getPlayers();
        players.forEach(player -> sync(server, player, -1));
        syncRankings(server, players);
    }

    private static void syncRankings(MinecraftServer server, java.util.Collection<ServerPlayer> players) {
        var session = session(server);
        var state = session == null ? null : session.snapshot();
        var standing = state != null && state.stage() == Stage.RUNNING ? state.standings() :
                java.util.List.<MatchState.Standing>of();
        var teamBoard = state != null && state.stage() == Stage.RUNNING && state.rules().teamCount() > 0
                ? TeamLeaderboard.of(state) : null;
        var top = standing.stream().limit(BountyPackets.Rankings.TOP).map(BountyServer::rankRow).toList();
        var tail = new HashMap<UUID, BountyPackets.RankRow>();
        for (int i = top.size(); i < standing.size(); i++) {
            var row = standing.get(i);
            tail.put(row.player(), rankRow(row));
        }
        for (var player : players) {
            if (!ServerPlayNetworking.canSend(player, BountyPackets.Rankings.TYPE)) continue;
            if (state == null || state.stage() != Stage.RUNNING || !state.participants().containsKey(player.getUUID())) {
                ServerPlayNetworking.send(player, BountyPackets.Rankings.empty());
                continue;
            }
            if (teamBoard != null && ServerPlayNetworking.canSend(player, BountyPackets.TeamRankings.TYPE)) {
                int team = state.rules().teams().get(player.getUUID());
                var preview = teamBoard.preview(team, player.getUUID(), BountyPackets.TeamRankings.MEMBER_LIMIT);
                ServerPlayNetworking.send(player, new BountyPackets.TeamRankings(team, teamBoard.teams(),
                        preview.members().stream().map(row -> new BountyPackets.RankRow(0, row.player(), row.name(), row.score())).toList(),
                        preview.hidden()));
                continue;
            }
            var rows = new java.util.ArrayList<>(top);
            var outside = tail.get(player.getUUID());
            if (outside != null) rows.add(outside);
            ServerPlayNetworking.send(player, new BountyPackets.Rankings(state.rules().teamCount() > 0, rows));
        }
    }

    private static BountyPackets.RankRow rankRow(MatchState.Standing row) {
        return new BountyPackets.RankRow(row.rank(), row.player(), row.name(), row.score());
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
                packet.slot(), packet.generation()), tick, held::shrink, eligible(session.catalog(), player));
    }

    // Draw-time progression gate. Existing assignments remain valid after travel.
    private static Predicate<Catalog.Entry> eligible(Catalog catalog, ServerPlayer player) {
        if (!catalog.expanded()) return e -> true;
        var possessed = new java.util.HashSet<String>();
        if (player != null) {
            var inventory = player.getInventory();
            for (int i = 0; i < inventory.getContainerSize(); i++) {
                var stack = inventory.getItem(i);
                if (!stack.isEmpty()) possessed.add(itemId(stack));
            }
        }
        boolean nether = player != null && player.level().dimension().equals(Level.NETHER);
        boolean end = player != null && player.level().dimension().equals(Level.END);
        return e -> {
            String condition = catalog.condition(e);
            if (condition.equals("오버월드") || condition.equals("해당 바이옴/목재 확보")) return true;
            if (condition.startsWith("네더") && nether) return true;
            if (condition.startsWith("엔드 접근") && end) return true;
            return possessed.contains(e.itemId());
        };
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
            default -> "";
        };
    }
}
