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
    private static final Snapshot PREVIEW = new Snapshot(new UUID(0, 0), List.of(
            new View("minecraft:oak_log", "참나무 원목", "F", 32, 10, 0),
            new View("minecraft:diamond", "다이아몬드", "C", 3, 400, 0),
            new View("minecraft:beacon", "신호기", "A", 1, 9000, 0)), 0, -1);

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
        int limit = height - HudPlacement.BOTTOM - board.height();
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
        if (!mc.player.isSpectator()) drawShortcut(mc, graphics);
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
        }
    }

    private static void drawShortcut(Minecraft mc, GuiGraphicsExtractor graphics) {
        int x = graphics.guiWidth() / 2 + 93, y = graphics.guiHeight() - 20;
        if (mc.player.getMainArm() == HumanoidArm.LEFT) {
            if (!mc.player.getOffhandItem().isEmpty()) x += 29;
            else if (mc.options.attackIndicator().get() == AttackIndicatorStatus.HOTBAR) x += 23;
        }
        if (x + 20 > graphics.guiWidth()) return;
        graphics.blitSprite(GuiPipeline.TEXTURED, Identifier.fromNamespaceAndPath("bountyhunter", "field_journal"), x, y, 18, 18);
        String key = BountyClient.guideKey().getTranslatedKeyMessage().getString().toUpperCase(Locale.ROOT);
        key = fit(mc.font, key, 21);
        var pose = graphics.pose();
        pose.pushMatrix();
        try {
            pose.translate(x + 20, y + 12);
            pose.scale(0.74f);
            graphics.text(mc.font, key, -mc.font.width(key), 0, WHITE, true);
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
        String score = String.format(Locale.ROOT, "%,d G", snapshot.score());
        String title = fit(font, (insufficient ? "수량 부족" : submitted ? "+" + BountyClient.gain() + " G" : "WANTED") + " · " + score, width - 8);
        graphics.text(font, title, (width - font.width(title)) / 2, 4, submitted && !insufficient ? GREEN : GOLD, true);
        for (int i = 0; i < Board.SLOT_COUNT; i++) {
            var effect = preview ? null : BountyClient.submission(i);
            boolean holding = effect != null && effect.age() < BountyClient.CONFIRM_HOLD;
            drawPoster(mc, graphics, 2 + i * 77, 14, holding ? effect.completed() : snapshot.slots().get(i), holding);
        }
        for (int i = 0; i < Board.SLOT_COUNT; i++) {
            var effect = preview ? null : BountyClient.submission(i);
            if (effect == null || effect.age() < BountyClient.CONFIRM_HOLD) continue;
            float t = (effect.age() - BountyClient.CONFIRM_HOLD + 1f)
                    / (BountyClient.CONFIRM_DURATION - BountyClient.CONFIRM_HOLD);
            var pose = graphics.pose();
            graphics.nextStratum();
            pose.pushMatrix();
            try {
                pose.translate(39 + i * 77 + 22 * t, 26 + 10 * t - 56 * t * t);
                pose.rotate(0.6f * t);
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
        if (success) g.fill(x + 2, y + 2, x + 73, y + 25, 0xF73F8954);
        g.fill(x + 3, y + 4, x + 22, y + 23, success ? GREEN : tier.rim());
        g.fill(x + 4, y + 5, x + 21, y + 22, success ? 0xFF225E43 : 0xFF55433B);
        var item = BuiltInRegistries.ITEM.getValue(Identifier.parse(view.itemId()));
        var icon = item == null ? ItemStack.EMPTY : new ItemStack(item);
        if (!icon.isEmpty()) g.item(icon, x + 4, y + 5);
        String name = view.koreanName().isEmpty() && !icon.isEmpty() ? icon.getHoverName().getString() : view.koreanName();
        var font = mc.font;
        var pose = g.pose();
        pose.pushMatrix();
        try {
            pose.translate(x + 24, y + 6);
            pose.scale(0.90f);
            g.text(font, fit(font, name, 53), 0, 0, success ? WHITE : INK, false);
        } finally { pose.popMatrix(); }
        pose.pushMatrix();
        try {
            pose.translate(x + 24, y + 17);
            String requirement = success ? "✓ 완료" : view.tier() + " ×" + view.quantity();
            String reward = String.format(Locale.ROOT, "%,d G", view.reward());
            int rewardWidth = font.width(reward), lineWidth = font.width(requirement) + 3 + rewardWidth;
            float scale = Math.min(0.83f, 47f / lineWidth);
            pose.scale(scale);
            g.text(font, requirement, 0, 0, success ? WHITE : tier.ink(), false);
            g.text(font, reward, (int) (47f / scale) - rewardWidth, 0, success ? WHITE : 0xFF4B3118, false);
        } finally { pose.popMatrix(); }
    }

    static String fit(Font font, String text, int width) {
        if (font.width(text) <= width) return text;
        return font.plainSubstrByWidth(text, Math.max(0, width - font.width("…"))) + "…";
    }
}
