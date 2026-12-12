package com.darkkyoung.bountyhunter.fabric;

import com.darkkyoung.bountyhunter.core.Board;
import com.darkkyoung.bountyhunter.core.SessionBoards;
import com.darkkyoung.bountyhunter.fabric.BountyPackets.Snapshot;
import com.darkkyoung.bountyhunter.fabric.BountyPackets.Submit;
import com.darkkyoung.bountyhunter.fabric.BountyPackets.View;
import java.util.IdentityHashMap;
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

public final class BountyServer {
    private static final Map<MinecraftServer, SessionBoards> SESSIONS = new IdentityHashMap<>();

    private BountyServer() {}

    public static void register() {
        BountyPackets.register();
        ServerLifecycleEvents.SERVER_STARTED.register(server ->
                SESSIONS.put(server, new SessionBoards(PlaytestCatalog.load(), new Random())));
        ServerLifecycleEvents.SERVER_STOPPED.register(SESSIONS::remove);
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            if (ServerPlayNetworking.canSend(handler.player, Snapshot.TYPE)) {
                var board = SESSIONS.get(server).join(handler.player.getUUID());
                send(handler.player, board, -1);
            }
        });
        ServerPlayNetworking.registerGlobalReceiver(Submit.TYPE, (packet, context) -> {
            // Fabric invokes this callback on the server thread.
            var player = context.player();
            var server = player.level().getServer();
            if (server.getPlayerList().getPlayer(player.getUUID()) != player
                    || !ServerPlayNetworking.canSend(player, Snapshot.TYPE)) return;
            var session = SESSIONS.get(server);
            if (session != null && submit(session, player, packet, server.getTickCount()))
                send(player, session.current(player.getUUID()), packet.slot());
        });
    }

    static boolean submit(SessionBoards session, ServerPlayer player, Submit packet, int tick) {
        Board board = session.current(player.getUUID());
        if (board == null || !survival(player) || !player.isAlive()) return false;
        ItemStack main = player.getMainHandItem();
        if (packet.offHand() && !main.isEmpty()) return false;
        ItemStack held = packet.offHand() ? player.getOffhandItem() : main;
        if (held.isEmpty()) return false;
        return session.submit(player.getUUID(), new Board.Submission(itemId(held), held.getCount(),
                packet.slot(), packet.generation()), tick, held::shrink);
    }

    static boolean survival(ServerPlayer player) {
        return player.gameMode.getGameModeForPlayer() == GameType.SURVIVAL;
    }

    private static String itemId(ItemStack stack) {
        return BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
    }

    static Board current(MinecraftServer server, ServerPlayer player) {
        SessionBoards session = SESSIONS.get(server);
        return session == null ? null : session.current(player.getUUID());
    }

    private static void send(ServerPlayer player, Board board, int submittedSlot) {
        var views = board.slots().stream().map(slot -> {
            var entry = slot.entry();
            return new View(entry.itemId(), koreanName(entry.itemId()), entry.tier(), entry.quantity(),
                    entry.reward(), slot.generation());
        }).toList();
        ServerPlayNetworking.send(player, new Snapshot(views, board.score(), submittedSlot));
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
