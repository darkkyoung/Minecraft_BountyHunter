package com.darkkyoung.bountyhunter.client;

import com.darkkyoung.bountyhunter.core.Board;
import com.darkkyoung.bountyhunter.fabric.BountyPackets.Snapshot;
import com.darkkyoung.bountyhunter.fabric.BountyPackets.View;
import com.darkkyoung.bountyhunter.client.HudPlacement.Box;
import java.util.List;
import java.util.UUID;
import net.minecraft.client.AttackIndicatorStatus;
import net.minecraft.world.entity.HumanoidArm;
import com.darkkyoung.bountyhunter.mixin.ToastInstanceAccess;
import com.darkkyoung.bountyhunter.mixin.ToastManagerAccess;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

final class BountyHud {
    private static final int GOLD = 0xFFF1CD76;
    private static final int WHITE = 0xFFF6F4E9;
    private static final int INK = 0xFF26180F;
    private static final int GREEN = 0xFF99E49D;
    private static final Identifier POSTER = Identifier.fromNamespaceAndPath("bountyhunter", "wanted_parchment");
    private static final int TOAST_GAP = 5;
    private static final int VANILLA_BOSS_WIDTH = 182;
    private static final String MISS_DETAIL = "1,000 블록 범위 내 없음";
    private static final Identifier FIELD_JOURNAL = Identifier.fromNamespaceAndPath("bountyhunter", "field_journal");
    private static final Identifier HUD_MOVE = Identifier.fromNamespaceAndPath("bountyhunter", "hud_move");
    private record PosterData(ItemStack icon, String name, String reward, int rewardWidth, String requirement) {}
    private static final HudCache<View, PosterData> POSTERS = new HudCache<>(12);
    private static int timerSeconds = Integer.MIN_VALUE;
    private static String timerText;

    // Refresh font-dependent layout periodically, including after a resource/language reload.
    static void clearPresentation() { POSTERS.clear(); RankHud.clearPresentation(); }
    static String missDetail() { return MISS_DETAIL; }

    private static PosterData posterData(Minecraft mc, View view) {
        return POSTERS.get(view, () -> {
            var item = BuiltInRegistries.ITEM.getValue(Identifier.parse(view.itemId()));
            var icon = item == null ? ItemStack.EMPTY : new ItemStack(item);
            var name = view.koreanName().isEmpty() && !icon.isEmpty() ? icon.getHoverName().getString() : view.koreanName();
            var reward = String.format(Locale.ROOT, "%,d G", view.reward());
            return new PosterData(icon, fit(mc.font, name, 47), reward, mc.font.width(reward), posterRequirement(view.quantity(), false));
        });
    }
    private static final Snapshot PREVIEW = new Snapshot(new UUID(0, 0), List.of(
            new View("minecraft:oak_log", "참나무 원목", "F", 1, 10, 0),
            new View("minecraft:diamond", "다이아몬드", "C", 1, 800, 0),
            new View("minecraft:beacon", "신호기", "A", 1, 15000, 0)), 0, -1);

    private BountyHud() {}

    private static boolean visible(Minecraft mc) {
        return mc.player != null && mc.level != null && mc.gui.screen() == null
                && !mc.gui.hud.isHidden() && !mc.getDebugOverlay().showDebugScreen() && !mc.options.keyPlayerList.isDown();
    }

    private static Box layout(Minecraft mc, GuiGraphicsExtractor graphics) {
        if (BountyClient.snapshot() == null || !visible(mc)) return null;
        var board = HudPreferences.get().box(graphics.guiWidth(), graphics.guiHeight());
        // Reserve the fully visible toast rectangle. A user-placed board outside
        // that rectangle stays where it was dragged.
        var toasts = ((ToastManagerAccess) mc.gui.toastManager()).bountyhunter$visibleToasts();
        int top = board.y(), width = graphics.guiWidth(), height = graphics.guiHeight();
        for (int pass = 0; pass < toasts.size(); pass++) {
            int before = top;
            for (Object instance : toasts) {
                var view = (ToastInstanceAccess) instance;
                var toast = view.bountyhunter$toast();
                float left = toast.xPos(width, 1);
                float toastTop = toast.yPos(view.bountyhunter$firstSlot());
                if (left < board.right() + TOAST_GAP && left + toast.width() > board.x() - TOAST_GAP
                        && toastTop < top + board.height() && toastTop + toast.height() > top)
                    top = Math.max(top, (int) Math.ceil(toastTop + toast.height()) + TOAST_GAP);
            }
            if (top == before) break;
        }
        int limit = height - HudPreferences.get().bottomMargin() - board.height();
        return board.atY(Math.min(top, Math.max(board.y(), limit)));
    }

    static int bossBarOffset(GuiGraphicsExtractor graphics) {
        var board = layout(Minecraft.getInstance(), graphics);
        if (board == null) return 0;
        int left = (graphics.guiWidth() - VANILLA_BOSS_WIDTH) / 2;
        if (board.right() <= left || board.x() >= left + VANILLA_BOSS_WIDTH || board.y() >= graphics.guiHeight() / 3) return 0;
        // Vanilla's first boss name starts at y=3. Translate the whole stack.
        return board.bottom() + 3;
    }

    static void render(GuiGraphicsExtractor graphics) {
        var mc = Minecraft.getInstance();
        if (!visible(mc)) return;
        if (!mc.player.isSpectator()) drawShortcut(mc, graphics, bookBox(mc, HudPreferences.layout().book(),
                graphics.guiWidth(), graphics.guiHeight(), false));
        var board = layout(mc, graphics);
        if (board != null) {
            drawBoard(mc, graphics, board, BountyClient.snapshot(), false);
            var rankPlacement = HudPreferences.layout().rankings();
            var teams = BountyClient.teamRankings();
            int rankHeight = RankHud.height(teams);
            var rank = rankPlacement.box(graphics.guiWidth(), graphics.guiHeight(), HudPlacement.RANK_WIDTH, rankHeight);
            if (rankPlacement.equals(HudPlacement.DEFAULT_RANK) && rank.x() < board.right() && rank.right() > board.x()
                    && rank.y() < board.bottom() && rank.bottom() > board.y()) {
                int limit = graphics.guiHeight() - HudPlacement.BOTTOM - rank.height();
                if (teams != null && limit < board.bottom() + 4 && graphics.guiHeight() - HudPlacement.BOTTOM > board.bottom() + 4) {
                    int available = graphics.guiHeight() - HudPlacement.BOTTOM - board.bottom() - 4;
                    // Keep the new leaderboard below a wide bounty board at high GUI scales.
                    rank = rankPlacement.box(graphics.guiWidth(), available + HudPlacement.EDGE + HudPlacement.BOTTOM,
                            HudPlacement.RANK_WIDTH, rankHeight).atY(board.bottom() + 4);
                } else {
                    rank = rank.atY(Math.min(limit, board.bottom() + 4));
                }
            }
            RankHud.draw(mc, graphics, rank, BountyClient.rankings(), teams, false);
            var wallet = BountyClient.wallet();
            if (wallet != null && wallet.seconds() >= 0)
                drawTimer(mc, graphics, HudPreferences.layout().timer().box(graphics.guiWidth(), graphics.guiHeight(),
                        HudPlacement.TIMER_WIDTH, HudPlacement.TIMER_HEIGHT), wallet.seconds());
        }
        if (BountyClient.receiptTicks == 0 && (BountyClient.insufficient() || BountyClient.flash() > 0)) {
            String notice = BountyClient.insufficient() ? "수량 부족" : "+" + BountyClient.gain() + " G";
            graphics.text(mc.font, notice, (graphics.guiWidth() - mc.font.width(notice)) / 2,
                    graphics.guiHeight() / 2 + 16, BountyClient.insufficient() ? 0xFFFFA287 : GREEN, true);
        }
        if (BountyClient.receiptTicks > 0) {
            graphics.nextStratum();
            var receipt = BountyClient.receipt;
            int alpha = Math.min(255, BountyClient.receiptTicks * 30);
            int accent = (alpha << 24) | (receipt.success() ? 0xFFDC84 : 0xFFA287);
            int x = graphics.guiWidth() / 2, y = graphics.guiHeight() / 2;
            String raw = receipt.text();
            int chargeStart = raw.lastIndexOf("  −");
            String charge = chargeStart >= 0 ? raw.substring(chargeStart).strip() : "";
            String message = chargeStart >= 0 ? raw.substring(0, chargeStart) : raw;
            if (message.startsWith("방향 발견")) {
                message = "방향 발견!";
                y = Math.round(graphics.guiHeight() * 0.39f);
            }
            boolean refreshed = message.startsWith("바운티 #") && message.contains("교체 완료");
            boolean missed = message.startsWith("꽝");
            boolean moved=receipt.success() && message.startsWith("엔더의 눈") && message.contains("이동 완료");
            if (refreshed || missed || moved) {
                drawSpecialReceipt(mc, graphics, refreshed, missed, moved, charge, alpha);
                return;
            }
            String text = fit(mc.font, message, graphics.guiWidth() - 30);
            int half = Math.max(mc.font.width(text), (int) Math.ceil(mc.font.width(charge) * 0.75f)) / 2;
            int bottom = y + (charge.isEmpty() ? 9 : 19);
            graphics.fill(x - half - 9, y - 9, x + half + 9, bottom, (alpha * 9 / 10 << 24) | 0x241711);
            graphics.fill(x - half - 7, bottom - 1, x + half + 7, bottom, accent);
            graphics.text(mc.font, text, x - mc.font.width(text) / 2, y - 4, accent, true);
            if (!charge.isEmpty()) {
                var pose = graphics.pose();
                pose.pushMatrix();
                try {
                    pose.translate(x, y + 7);
                    pose.scale(0.75f);
                    graphics.text(mc.font, charge, -mc.font.width(charge) / 2, 0, (alpha << 24) | 0xFFA287, true);
                } finally { pose.popMatrix(); }
            }
        }
    }

    static Box bookBox(Minecraft mc, HudPlacement placement, int width, int height, boolean preview) {
        if (!HudPlacement.DEFAULT_BOOK.equals(placement))
            return placement.box(width, placement.fullScreen() ? height : height + HudPlacement.BOTTOM - 1, HudPlacement.SHORTCUT_WIDTH, HudPlacement.BOOK_SIZE);
        int x = width / 2 + 93;
        if (mc.player != null && mc.player.getMainArm() == HumanoidArm.LEFT) {
            if (!mc.player.getOffhandItem().isEmpty()) x += 29;
            else if (mc.options.attackIndicator().get() == AttackIndicatorStatus.HOTBAR) x += 23;
        }
        float scale = (float) Math.min(1, Math.max(1, width - x - 1) / (double) HudPlacement.SHORTCUT_WIDTH);
        int w = (int) Math.ceil(HudPlacement.SHORTCUT_WIDTH * scale);
        int h = (int) Math.ceil(HudPlacement.BOOK_SIZE * scale);
        return new Box(Math.max(1, Math.min(x, width - w - 1)), height - h - 1, w, h, scale);
    }

    static void drawShortcut(Minecraft mc, GuiGraphicsExtractor g, Box box) {
        var pose = g.pose();
        pose.pushMatrix();
        try {
            pose.translate(box.x(), box.y());
            pose.scale(box.scale());
            InventoryFrame.slot(g, 0, 0, 20, InventoryFrame.Palette.HUD, false);
            g.blitSprite(GuiPipeline.TEXTURED, FIELD_JOURNAL, 1, 1, 17, 17);
            InventoryFrame.slot(g, 22, 0, 20, InventoryFrame.Palette.HUD, false);
            // Pixel-art frontier storefront, separate from the key label and the original journal.
            int x = 24, y = 2;
            g.fill(x+2,y+1,x+14,y+15,0xFF462C19);
            g.fill(x+3,y+2,x+13,y+15,0xFF9C6635);
            g.fill(x+4,y+3,x+12,y+14,0xFFD19A54);
            g.fill(x+1,y+4,x+15,y+9,0xFF57351E);
            g.fill(x+2,y+3,x+14,y+7,0xFFDFA856);
            for (int i=0;i<3;i++) g.fill(x+2+i*4,y+3,x+4+i*4,y+8,0xFF8D3826);
            g.fill(x+2,y+7,x+14,y+8,0xFFF6CC76);
            g.fill(x+5,y+9,x+11,y+14,0xFF38281D);
            g.fill(x+6,y+9,x+10,y+13,0xFFFFCA52);
            g.fill(x+6,y+9,x+8,y+10,0xFFFFF0A3);
            if (BountyClient.wallet() == null && mc.gui.screen() == null)
                g.fill(23, 1, 41, 19, 0x40000000);
            InventoryFrame.slot(g, 44, 0, 20, InventoryFrame.Palette.HUD, false);
            g.blitSprite(GuiPipeline.TEXTURED, HUD_MOVE, 46, 2, 16, 16);
            drawShortcutKey(mc, g, 63, BountyClient.editorKey());
            drawShortcutKey(mc, g, 19, BountyClient.guideKey());
            drawShortcutKey(mc, g, 41, BountyClient.shopKey());
        } finally { pose.popMatrix(); }
    }

    private static void drawShortcutKey(Minecraft mc, GuiGraphicsExtractor g, int x, net.minecraft.client.KeyMapping mapping) {
        if (mapping == null) return;
        String key = fit(mc.font, mapping.getTranslatedKeyMessage().getString().toUpperCase(Locale.ROOT), 21);
        var pose = g.pose();
        pose.pushMatrix();
        try {
            pose.translate(x, 12);
            pose.scale(0.74f);
            g.text(mc.font, key, -mc.font.width(key), 0, WHITE, true);
        } finally { pose.popMatrix(); }
    }

    static void drawTimer(Minecraft mc, GuiGraphicsExtractor g, Box box, int seconds) {
        var pose = g.pose();
        pose.pushMatrix();
        try {
            pose.translate(box.x(), box.y());
            pose.scale(box.scale());
            if (timerSeconds != seconds) {
                timerSeconds = seconds;
                timerText = String.format(Locale.ROOT, "%02d:%02d:%02d", seconds / 3600, seconds / 60 % 60, seconds % 60);
            }
            var text = timerText;
            InventoryFrame.panel(g, 0, 0, HudPlacement.TIMER_WIDTH, HudPlacement.TIMER_HEIGHT, InventoryFrame.Palette.HUD);
            g.text(mc.font, text, (HudPlacement.TIMER_WIDTH - mc.font.width(text)) / 2, 3,
                    seconds < 60 ? 0xFFFFA190 : GOLD, true);
        } finally { pose.popMatrix(); }
    }

    static void drawPreview(Minecraft mc, GuiGraphicsExtractor graphics, Box board) {
        var snapshot = BountyClient.snapshot();
        drawBoard(mc, graphics, board, snapshot == null ? PREVIEW : snapshot, true);
    }

    private static void drawBoard(Minecraft mc, GuiGraphicsExtractor graphics, Box board, Snapshot snapshot, boolean preview) {
        var pose = graphics.pose();
        pose.pushMatrix();
        try {
            pose.translate(board.x(), board.y());
            pose.scale(board.scale());
            drawContents(mc, graphics, snapshot, preview);
        } finally {
            pose.popMatrix();
        }
    }

    private static void drawContents(Minecraft mc, GuiGraphicsExtractor graphics, Snapshot snapshot, boolean preview) {
        int width = HudPlacement.WIDTH;
        graphics.fill(0, 0, width, HudPlacement.HEIGHT, 0xFC221917);
        graphics.fill(1, 1, width - 1, 2, 0xFFA07A44);
        graphics.fill(1, 2, width - 1, 13, 0xFF38271D);
        var font = mc.font;
        boolean insufficient = !preview && BountyClient.insufficient();
        boolean submitted = !preview && BountyClient.flash() > 0;
        String title = "WANTED";
        graphics.text(font, title, (width - font.width(title)) / 2, 4, submitted && !insufficient ? GREEN : GOLD, true);
        for (int i = 0; i < Board.SLOT_COUNT; i++) {
            var effect = preview ? null : BountyClient.submission(i);
            boolean holding = effect != null && !effect.refresh() && effect.age() < BountyClient.CONFIRM_HOLD;
            drawPoster(mc, graphics, 2 + i * 77, 14, holding ? effect.completed() : snapshot.slots().get(i), holding);
        }
        for (int i = 0; i < Board.SLOT_COUNT; i++) {
            var effect = preview ? null : BountyClient.submission(i);
            int hold = effect != null && effect.refresh() ? 0 : BountyClient.CONFIRM_HOLD;
            if (effect == null || effect.age() < hold) continue;
            float t = (effect.age() - hold + 1f) / (BountyClient.CONFIRM_DURATION - hold);
            var pose = graphics.pose();
            graphics.nextStratum();
            pose.pushMatrix();
            try {
                pose.translate(39 + i * 77 + 22 * t, 26 + 10 * t - 56 * t * t);
                pose.rotate(0.6f * t);
                if (effect.refresh()) {
                    pose.scale(1 - 0.9f * t, 1 - 0.9f * t);
                    drawPoster(mc, graphics, -37, -13, effect.completed(), false);
                    continue;
                }
                pose.scale(1 - 0.47f * t, 1 - 0.27f * t);
                graphics.blitSprite(GuiPipeline.TEXTURED, POSTER, -37, -14, 75, 27, Math.max(0, 1 - t));
                int alpha = (int) (220 * (1 - t));
                graphics.fill(-34, -12, 35, 10, (alpha << 24) | 0x318A54);
                if (t < 0.78f) graphics.text(font, "✓", -4, -5, (Math.max(8, alpha) << 24) | 0xF3FFE6, false);
            } finally { pose.popMatrix(); }
        }
    }

    private static void drawPoster(Minecraft mc, GuiGraphicsExtractor g, int x, int y, View view, boolean success) {
        var tier = TierPalette.of(view.tier());
        g.blitSprite(GuiPipeline.TEXTURED, POSTER, x, y, 75, 27);
        if (success) g.fill(x + 1, y + 1, x + 74, y + 26, 0xE744915E);
        g.fill(x + 2, y + 3, x + 24, y + 25, success ? 0xFF225E43 : tier.ink());
        g.fill(x + 4, y + 5, x + 22, y + 23, success ? GREEN : tier.light());
        for (int dy = 0; dy < 17; dy += 4)
            for (int dx = (dy / 4 % 2) * 3; dx < 16; dx += 6)
                g.fill(x + 4 + dx, y + 5 + dy, x + 6 + dx, y + 6 + dy, 0x353F2A19);
        var data = posterData(mc, view);
        if (!data.icon().isEmpty()) drawCenteredItem(g, data.icon(), x + 2, y + 3, 22);
        g.text(mc.font, data.name(), x + 25, y + 7, success ? WHITE : INK, false);
        String requirement = success ? "✓ 완료" : data.requirement();
        if (!requirement.isEmpty()) g.text(mc.font, requirement, x + 25, y + 16, success ? WHITE : tier.ink(), false);

        // Each badge hangs over the edge of its card by roughly a quarter.
        g.fill(x + 62, y - 3, x + 75, y + 7, tier.ink());
        g.text(mc.font, view.tier(), x + 68 - mc.font.width(view.tier()) / 2, y - 2, tier.light(), false);
        String reward = data.reward();
        int rewardWidth = data.rewardWidth() + 4;
        g.fill(x + 75 - rewardWidth, y + 22, x + 75, y + 32, success ? 0xFF225E43 : tier.ink());
        g.text(mc.font, reward, x + 73 - data.rewardWidth(), y + 23, success ? GREEN : tier.light(), false);
    }

    static String posterRequirement(int quantity, boolean success) {
        return success ? "✓ 완료" : quantity > 1 ? "×" + quantity : "";
    }

    private static void drawCenteredItem(GuiGraphicsExtractor g, ItemStack item, int x, int y, int size) {
        var pose = g.pose();
        pose.pushMatrix();
        try {
            pose.translate(x + (size - 16) / 2f, y + (size - 16) / 2f);
            g.item(item, 0, 0);
        } finally { pose.popMatrix(); }
    }

    private static void drawSpecialReceipt(Minecraft mc, GuiGraphicsExtractor g, boolean refresh, boolean missed, boolean moved, String charge, int alpha) {
        var font = mc.font;
        int cx = g.guiWidth()/2, cy = g.guiHeight()/2;
        var target = BountyClient.receiptTarget;
        ItemStack item = ItemStack.EMPTY;
        String name = "";
        if (target != null) {
            var type = BuiltInRegistries.ITEM.getValue(Identifier.parse(target.itemId()));
            if (type != null) item = new ItemStack(type);
            name = target.koreanName().isEmpty() ? item.getHoverName().getString() : target.koreanName();
        }
        String label = moved ? "이동 완료!" : missed ? "꽝!" : name.isEmpty() ? "바운티 교체" : name + " 바운티 교체";
        int available = Math.max(35, g.guiWidth()/2 - 24);
        label = fit(font, label, available - (item.isEmpty() ? 0 : 22));
        int textW = font.width(label), iconW = item.isEmpty() ? 0 : 22;
        int half = Math.max(54, textW + iconW + 8);
        String missDetail = missed ? fit(font, missDetail(), Math.max(1, g.guiWidth() - 24)) : "";
        if (missed) half = Math.max(half, (font.width(missDetail) + 1) / 2 + 8);
        int height = missed ? 45 : 31;
        int color = (alpha << 24) | (moved ? 0x9BE6A5 : missed ? 0xFF9B85 : 0xFFDC84);
        var pose = g.pose();
        pose.pushMatrix();
        try {
            // The outgoing refresh notice also flies away; the HUD card has its own existing flight.
            float t = refresh ? Math.max(0, (12 - BountyClient.receiptTicks)/12f) : 0;
            pose.translate(cx + 25*t, cy - 65*t*t);
            pose.rotate(0.32f*t);
            pose.scale(1 - 0.65f*t);
            g.fill(-half,-18,half,height,(alpha*9/10<<24)|0x241711);
            g.fill(-half+2,height-1,half-2,height,color);
            pose.pushMatrix();
            try {
                pose.translate(-textW-iconW, -12);
                pose.scale(2f);
                if (!item.isEmpty()) g.item(item, 0, -3);
                if (missed) g.text(font, "×", -11, 0, color, true);
                g.text(font,label,iconW,0,color,true);
            } finally { pose.popMatrix(); }
            if (missed) g.text(font,missDetail,-font.width(missDetail)/2,13,color,true);
            if (!charge.isEmpty()) {
                pose.pushMatrix();
                try {
                    pose.translate(0,missed ? 28 : 14);
                    pose.scale(1.5f);
                    g.text(font,charge,-font.width(charge)/2,0,(alpha<<24)|0xFFA287,true);
                } finally { pose.popMatrix(); }
            }
        } finally { pose.popMatrix(); }
    }

    static String fit(Font font, String text, int width) {
        if (font.width(text) <= width) return text;
        return font.plainSubstrByWidth(text, Math.max(0, width - font.width("…"))) + "…";
    }
}
