package com.darkkyoung.bountyhunter.client;

import com.darkkyoung.bountyhunter.fabric.BountyPackets.Snapshot;
import com.darkkyoung.bountyhunter.fabric.BountyPackets.Submit;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import com.mojang.blaze3d.platform.InputConstants;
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
    private static KeyMapping fieldGuide;
    private static Snapshot snapshot;
    private static boolean consumedPress;
    private static int flash;
    private static int insufficient;
    private static long gain;
    static long gain() { return gain; }

    @Override public void onInitializeClient() {
        var category = KeyMapping.Category.register(Identifier.fromNamespaceAndPath("bountyhunter", "controls"));
        fieldGuide = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.bountyhunter.guide", InputConstants.KEY_B, category));
        ClientPlayNetworking.registerGlobalReceiver(Snapshot.TYPE, (packet, context) -> {
            if (!packet.active()) {
                clearBoard();
                return;
            }
            if (snapshot == null || !snapshot.matchId().equals(packet.matchId())) clearBoard();
            long previous = snapshot == null ? packet.score() : snapshot.score();
            snapshot = packet;
            if (packet.submittedSlot() >= 0 && packet.score() > previous) {
                gain = packet.score() - previous;
                flash = 12;
                // Server echoes the native 26.4 interaction swing on confirmed success.
            }
        });
        ClientPlayNetworking.registerGlobalReceiver(com.darkkyoung.bountyhunter.fabric.BountyPackets.MenuUi.TYPE, (packet, context) -> {
            var client = context.client();
            client.gui.hud.getChat().clearMessages(false);
            if (packet.closeChat() && client.gui.screen() instanceof net.minecraft.client.gui.screens.ChatScreen)
                client.gui.setScreen(null);
        });
        ClientPlayNetworking.registerGlobalReceiver(com.darkkyoung.bountyhunter.fabric.BountyPackets.TierConfig.TYPE,(packet,context)->GuideCatalog.setOverrides(packet.tiers()));
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> reset());
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (fieldGuide.consumeClick()) {
                if (client.player != null && client.level != null && client.gui.screen() == null)
                    client.gui.setScreen(new GuideScreen());
            }
            if (!client.options.keyUse.isDown()) consumedPress = false;
            if (flash > 0) flash--;
            if (insufficient > 0) insufficient--;
        });
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("bountyhunter", "hud"), BountyHud::render);
    }

    private static void reset() {
        clearBoard();
        consumedPress = false;
        GuideCatalog.setOverrides(java.util.Map.of());
    }

    private static void clearBoard() {
        snapshot = null;
        flash = 0;
        insufficient = 0;
    }

    public static int bossBarOffset(GuiGraphicsExtractor graphics) { return BountyHud.bossBarOffset(graphics); }

    static KeyMapping guideKey() { return fieldGuide; }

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
