package com.darkkyoung.bountyhunter.client;

import com.darkkyoung.bountyhunter.fabric.BountyPackets.Snapshot;
import com.darkkyoung.bountyhunter.fabric.BountyPackets.Submit;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;

public final class BountyClient implements ClientModInitializer {
    private static Snapshot snapshot;
    private static boolean consumedPress;
    private static int flash;
    private static int insufficient;

    @Override public void onInitializeClient() {
        ClientPlayNetworking.registerGlobalReceiver(Snapshot.TYPE, (packet, context) -> {
            if (!packet.active()) {
                clearBoard();
                return;
            }
            if (snapshot == null || !snapshot.matchId().equals(packet.matchId())) clearBoard();
            snapshot = packet;
            if (packet.submittedSlot() >= 0) flash = 25;
        });
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> reset());
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (!client.options.keyUse.isDown()) consumedPress = false;
            if (flash > 0) flash--;
            if (insufficient > 0) insufficient--;
        });
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("bountyhunter", "hud"), BountyHud::render);
    }

    private static void reset() {
        clearBoard();
        consumedPress = false;
    }

    private static void clearBoard() {
        snapshot = null;
        flash = 0;
        insufficient = 0;
    }

    public static int bossBarOffset(GuiGraphicsExtractor graphics) { return BountyHud.bossBarOffset(graphics); }

    public static Snapshot snapshot() { return snapshot; }
    static int flash() { return flash; }
    static boolean insufficient() { return insufficient > 0; }

    public static boolean claimVanillaUse(Minecraft client) {
        if (client.player == null || client.gameMode == null || snapshot == null
                || client.gameMode.getPlayerMode() != GameType.SURVIVAL
                || !ClientPlayNetworking.canSend(Submit.TYPE)) return false;
        if (consumedPress) return true;
        ItemStack held = client.player.getMainHandItem();
        int slot = snapshot.indexOf(itemId(held));
        boolean offHand = held.isEmpty();
        if (offHand) {
            held = client.player.getOffhandItem();
            slot = snapshot.indexOf(itemId(held));
        }
        if (slot < 0) return false;

        consumedPress = true;
        var target = snapshot.slots().get(slot);
        if (held.getCount() < target.quantity()) {
            insufficient = 25;
        } else {
            insufficient = 0;
            ClientPlayNetworking.send(new Submit(snapshot.matchId(), slot, target.generation(), offHand));
        }
        return true;
    }

    private static String itemId(ItemStack stack) {
        return BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
    }
}
