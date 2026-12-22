package com.darkkyoung.bountyhunter.client;

import com.darkkyoung.bountyhunter.fabric.BountyPackets;
import com.darkkyoung.bountyhunter.fabric.BountyPackets.Snapshot;
import com.darkkyoung.bountyhunter.fabric.BountyPackets.Submit;
import com.darkkyoung.bountyhunter.fabric.BountyPackets.Rankings;
import com.darkkyoung.bountyhunter.fabric.BountyPackets.TeamRankings;
import com.darkkyoung.bountyhunter.fabric.BountyPackets.View;
import com.darkkyoung.bountyhunter.core.Board;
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
    private static KeyMapping fieldGuide, shopKey, editorKey;
    private static Snapshot snapshot;
    private static boolean consumedPress;
    private static int flash, presentationTicks;
    private static int insufficient;
    private static long gain;
    static final int CONFIRM_HOLD = 9, CONFIRM_DURATION = 24;
    record SubmissionVisual(View completed, int age, boolean refresh) {}
    private static final SubmissionVisual[] submitted = new SubmissionVisual[Board.SLOT_COUNT];
    private static Rankings rankings = Rankings.empty();

    private static TeamRankings teamRankings;
    private static BountyPackets.Wallet wallet;
    private static java.math.BigInteger balance=java.math.BigInteger.ZERO;
    private static String balanceLabel="— G";

    static BountyPackets.Receipt receipt;
    static int receiptTicks;
    static View receiptTarget;
    private static BountyPackets.Lobby pendingLobby;
    static BountyPackets.Lobby latestLobby;

    public static BountyPackets.Wallet wallet() { return wallet; }
    static String balanceLabel() { return balanceLabel; }
    static boolean canPurchase(long price) { return wallet!=null && balance.compareTo(java.math.BigInteger.valueOf(price))>=0; }
    static boolean purchase(int product, int index, long generation) {
        if (wallet == null || snapshot == null || !snapshot.matchId().equals(wallet.match())
                || !ClientPlayNetworking.canSend(BountyPackets.PurchaseRequest.TYPE)) return false;
        ClientPlayNetworking.send(new BountyPackets.PurchaseRequest(wallet.match(), wallet.token(), product, index, generation));
        return true;
    }

    public static Rankings rankings() { return rankings; }
    public static TeamRankings teamRankings() { return teamRankings; }
    static SubmissionVisual submission(int slot) { return submitted[slot]; }
    static long gain() { return gain; }

    @Override public void onInitializeClient() {
        var category = KeyMapping.Category.register(Identifier.fromNamespaceAndPath("bountyhunter", "controls"));
        fieldGuide = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.bountyhunter.guide", InputConstants.KEY_B, category));
        editorKey = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.bountyhunter.editor", InputConstants.KEY_U, category));
        shopKey = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.bountyhunter.shop", InputConstants.KEY_N, category));
        ClientPlayNetworking.registerGlobalReceiver(Snapshot.TYPE, (packet, context) -> {
            if (!packet.active()) {
                if(snapshot!=null && (context.client().gui.screen() instanceof BountyShopScreen
                        || context.client().gui.screen() instanceof LuckyRouletteScreen))
                    context.client().gui.setScreen(null);
                clearBoard();
                return;
            }
            if (snapshot == null || !snapshot.matchId().equals(packet.matchId())) clearBoard();
            Snapshot before = snapshot;
            long previous = before == null ? packet.score() : before.score();
            snapshot = packet;
            int slot = packet.submittedSlot();
            if (before != null && slot >= 0 && slot < submitted.length && packet.score() > previous
                    && packet.slots().get(slot).generation() > before.slots().get(slot).generation()) {
                submitted[slot] = new SubmissionVisual(before.slots().get(slot), 0, false);
                gain = packet.score() - previous;
                flash = CONFIRM_DURATION;
                // Server echoes the native 26.4 interaction swing on confirmed success.
            } else if (before != null && slot == -1 && packet.score() == previous) {
                for (int i = 0; i < submitted.length; i++) {
                    if (packet.slots().get(i).generation() > before.slots().get(i).generation())
                        submitted[i] = new SubmissionVisual(before.slots().get(i), 0, true);
                }
            }
        });
        ClientPlayNetworking.registerGlobalReceiver(com.darkkyoung.bountyhunter.fabric.BountyPackets.MenuUi.TYPE, (packet, context) -> {
            var client = context.client();
            client.gui.hud.getChat().clearMessages(false);
            if (packet.closeChat()) {
                pendingLobby=latestLobby=null;
                if (client.gui.screen() instanceof net.minecraft.client.gui.screens.ChatScreen
                        || client.gui.screen() instanceof LobbyScreen || client.gui.screen() instanceof NicknameScreen
                        || client.gui.screen() instanceof GuideScreen || client.gui.screen() instanceof TeamRouletteScreen
                        || (client.gui.screen() instanceof HudEditorScreen editor && editor.fromLobby())) client.gui.setScreen(null);
            }
        });
        ClientPlayNetworking.registerGlobalReceiver(com.darkkyoung.bountyhunter.fabric.BountyPackets.TierConfig.TYPE,(packet,context)->GuideCatalog.setOverrides(packet.tiers()));
        ClientPlayNetworking.registerGlobalReceiver(Rankings.TYPE, (packet, context) -> {
            rankings = packet;
            teamRankings = null;
        });
        ClientPlayNetworking.registerGlobalReceiver(TeamRankings.TYPE, (packet, context) -> {
            teamRankings = packet;
            rankings = Rankings.empty();
        });
        ClientPlayNetworking.registerGlobalReceiver(BountyPackets.Wallet.TYPE, (packet, context) -> {
            if (snapshot != null && packet.match().equals(snapshot.matchId()) && packet.gold().matches("[0-9]{1,22}")) {
                if(wallet==null || !wallet.gold().equals(packet.gold()) || wallet.shared()!=packet.shared()){
                    balance=new java.math.BigInteger(packet.gold());
                    balanceLabel=(packet.shared()?"팀 공용 ":"")+String.format(java.util.Locale.ROOT,"%,d G",balance);
                }
                wallet=packet;
            }
        });
        ClientPlayNetworking.registerGlobalReceiver(BountyPackets.Statistics.TYPE,(packet,context)->context.client().gui.setScreen(new StatisticsScreen(packet)));
        ClientPlayNetworking.registerGlobalReceiver(BountyPackets.Receipt.TYPE, (packet, context) -> {
            receipt = packet;
            receiptTarget = null;
            for (int i = 0; i < submitted.length; i++) {
                var animation = submitted[i];
                if (packet.success() && packet.text().startsWith("바운티 #" + (i+1) + " 교체") && animation != null && animation.refresh())
                    receiptTarget = animation.completed();
            }
            receiptTicks = 44;
            var player = context.client().player;
            if (player != null) player.playSound(packet.success() ? net.minecraft.sounds.SoundEvents.EXPERIENCE_ORB_PICKUP
                    : net.minecraft.sounds.SoundEvents.VILLAGER_NO, 0.8f, packet.success() ? 1.25f : 0.95f);
        });
        ClientPlayNetworking.registerGlobalReceiver(BountyPackets.LuckyStart.TYPE,(packet,context)->{
            var client=context.client();
            if(snapshot!=null && packet.match().equals(snapshot.matchId()))
                client.gui.setScreen(new LuckyRouletteScreen(packet));
        });
        ClientPlayNetworking.registerGlobalReceiver(BountyPackets.LuckyDone.TYPE,(packet,context)->{
            if(context.client().gui.screen() instanceof LuckyRouletteScreen screen) screen.delivered(packet);
        });
        ClientPlayNetworking.registerGlobalReceiver(BountyPackets.Tracking.TYPE, (packet, context) -> {
            if (packet.dimension().isEmpty()) TrackingCompass.clear(); else TrackingCompass.start(packet);
        });
        ClientPlayNetworking.registerGlobalReceiver(BountyPackets.OpenGuide.TYPE,
                (packet, context) -> context.client().gui.setScreen(new GuideScreen(packet.match()).returnTo(context.client().gui.screen())));
        ClientPlayNetworking.registerGlobalReceiver(BountyPackets.Economy.TYPE,(packet,context)->GuideCatalog.setSingle(packet.single()));
        ClientPlayNetworking.registerGlobalReceiver(BountyPackets.Lobby.TYPE,(packet,context)->{
            var client=context.client();
            var old=client.gui.screen();
            latestLobby=packet;
            if (packet.page()==BountyPackets.Lobby.UPDATE) {
                if (old instanceof LobbyScreen lobby) lobby.update(packet);
                return;
            }
            pendingLobby=null;
            if(client.player!=null && client.level!=null && (old instanceof LobbyScreen || old instanceof NicknameScreen
                    || old instanceof GuideScreen || old instanceof net.minecraft.client.gui.screens.ChatScreen))
                client.gui.setScreen(new LobbyScreen(packet).retainPage(old instanceof LobbyScreen lobby ? lobby.teamPage() : 0));
            else pendingLobby=packet;
        });
        ClientPlayNetworking.registerGlobalReceiver(BountyPackets.TeamRoll.TYPE,(packet,context)->{
            var client=context.client();
            if(snapshot!=null || client.player==null || client.level==null) return;
            var old=client.gui.screen();
            if(old instanceof TeamRouletteScreen rolling) old=rolling.returnTo();
            client.gui.setScreen(new TeamRouletteScreen(packet,old));
        });
        ClientPlayNetworking.registerGlobalReceiver(BountyPackets.OpenNickname.TYPE,
                (packet, context) -> context.client().gui.setScreen(new NicknameScreen(packet, context.client().gui.screen())));
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> reset());
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (fieldGuide.consumeClick()) {
                if (client.player != null && client.level != null && client.gui.screen() == null)
                    client.gui.setScreen(new GuideScreen());
            }
            while (editorKey.consumeClick()) {
                if (client.player != null && client.level != null && client.gui.screen() == null)
                    client.gui.setScreen(new HudEditorScreen(null));
            }
            while (shopKey.consumeClick()) {
                if (client.player != null && client.level != null && client.gui.screen() == null
                        && snapshot != null && wallet != null && ClientPlayNetworking.canSend(BountyPackets.PurchaseRequest.TYPE))
                    client.gui.setScreen(new BountyShopScreen(null, 0));
            }
            if(pendingLobby!=null && client.player!=null && client.level!=null && client.gui.screen()==null) {
                var menu=pendingLobby;pendingLobby=null;client.gui.setScreen(new LobbyScreen(menu));
            }
            if (++presentationTicks >= 20) {
                presentationTicks = 0;
                BountyHud.clearPresentation();
            }
            TrackingCompass.tick(client);
            if (receiptTicks > 0) receiptTicks--;
            if (!client.options.keyUse.isDown()) consumedPress = false;
            if (flash > 0) flash--;
            if (insufficient > 0) insufficient--;
            for (int i = 0; i < submitted.length; i++) {
                var entry = submitted[i];
                if (entry != null) submitted[i] = entry.age() + 1 < CONFIRM_DURATION
                        ? new SubmissionVisual(entry.completed(), entry.age() + 1, entry.refresh()) : null;
            }
        });
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("bountyhunter", "hud"), BountyHud::render);
    }

    private static void reset() {
        clearBoard();
        consumedPress = false;
        pendingLobby=latestLobby=null;
        GuideCatalog.setSingle(true);
        GuideCatalog.setOverrides(java.util.Map.of());
    }

    private static void clearBoard() {
        BountyHud.clearPresentation();
        snapshot = null;
        wallet = null;balance=java.math.BigInteger.ZERO;balanceLabel="— G";
        receipt = null;
        receiptTarget = null;
        receiptTicks = 0;
        TrackingCompass.clear();
        rankings = Rankings.empty();
        teamRankings = null;
        java.util.Arrays.fill(submitted, null);
        flash = 0;
        insufficient = 0;
    }

    public static int bossBarOffset(GuiGraphicsExtractor graphics) { return BountyHud.bossBarOffset(graphics); }

    static KeyMapping guideKey() { return fieldGuide; }
    static KeyMapping editorKey() { return editorKey; }
    static KeyMapping shopKey() { return shopKey; }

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
            // The vanilla use method normally sends the selected slot before its use packet.
            // Our HEAD cancellation bypasses that, so explicitly synchronize it first.
            ((com.darkkyoung.bountyhunter.mixin.CarriedItemAccess)client.gameMode).bountyhunter$syncCarriedItem();
            ClientPlayNetworking.send(new Submit(snapshot.matchId(), slot, target.generation(), offHand));
        }
        return true;
    }

    private static String itemId(ItemStack stack) {
        return BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
    }
}

