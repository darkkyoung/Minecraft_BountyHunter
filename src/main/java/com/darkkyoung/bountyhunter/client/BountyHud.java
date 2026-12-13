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
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

final class BountyHud {
    private static final int GOLD = 0xFFF1CD76;
    private static final int WHITE = 0xFFF6F4E9;
    private static final int MUTED = 0xFFBEBDB1;
    private static final int GREEN = 0xFF99E49D;
    private static final int TOAST_GAP = 5;
    private static final int VANILLA_BOSS_WIDTH = 182;
    private static final Snapshot PREVIEW = new Snapshot(new UUID(0, 0), List.of(
            new View("minecraft:oak_log", "참나무 원목", "F", 2, 12, 0),
            new View("minecraft:coal", "석탄", "E", 2, 24, 0),
            new View("minecraft:cobblestone", "조약돌", "F", 4, 10, 0)), 0, -1);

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
        if (board != null) drawBoard(mc, graphics, board, BountyClient.snapshot(), false);
    }

    private static void drawShortcut(Minecraft mc, GuiGraphicsExtractor graphics) {
        int x = graphics.guiWidth() / 2 + 95, y = graphics.guiHeight() - 23;
        if (mc.player.getMainArm() == HumanoidArm.LEFT) {
            if (!mc.player.getOffhandItem().isEmpty()) x += 29;
            else if (mc.options.attackIndicator().get() == AttackIndicatorStatus.HOTBAR) x += 23;
        }
        if (x + 23 > graphics.guiWidth()) return;
        graphics.fill(x, y, x + 22, y + 22, 0xDE252417);
        graphics.fill(x, y, x + 22, y + 1, GOLD);
        graphics.fill(x + 4, y + 4, x + 17, y + 15, 0xFFAA691E);
        graphics.fill(x + 5, y + 3, x + 16, y + 13, 0xFFFFCB42);
        graphics.fill(x + 7, y + 5, x + 14, y + 11, 0xFFF1AA2D);
        graphics.fill(x + 6, y + 12, x + 16, y + 14, 0xFFFFECB0);
        String key = BountyClient.guideKey().getTranslatedKeyMessage().getString().toUpperCase(Locale.ROOT);
        key = fit(mc.font, key, 21);
        graphics.fill(x + 4, y + 13, x + 22, y + 22, 0xF21E1D16);
        graphics.text(mc.font, key, x + 20 - mc.font.width(key), y + 13, WHITE, true);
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
        int x = 0, y = 0, width = HudPlacement.WIDTH, right = width;
        var font = mc.font;

        graphics.fill(x, y, right, HudPlacement.HEIGHT, 0xDE181910);
        graphics.fill(x, y, right, y + 1, GOLD);
        String score = fit(font, String.format(Locale.ROOT, "%,d G", snapshot.score()), width - 93);
        boolean insufficient = !preview && BountyClient.insufficient();
        boolean submitted = !preview && BountyClient.flash() > 0;
        String label = insufficient ? "제출 수량 부족" : submitted ? "제출 완료" : "BOUNTY HUNTER";
        graphics.text(font, label, x + 5, y + 4, !insufficient && submitted ? GREEN : GOLD, true);
        graphics.text(font, score, right - 5 - font.width(score), y + 4, WHITE, true);

        int cardArea = width - 8;
        int top = y + 15;
        for (int i = 0; i < Board.SLOT_COUNT; i++) {
            var view = snapshot.slots().get(i);
            int left = x + 4 + i * cardArea / Board.SLOT_COUNT;
            int cardRight = x + 4 + (i + 1) * cardArea / Board.SLOT_COUNT - (i < Board.SLOT_COUNT - 1 ? 2 : 0);
            int cardWidth = cardRight - left;
            boolean success = submitted && i == snapshot.submittedSlot();
            graphics.fill(left, top, cardRight, top + 28, success ? 0xC036583D : 0xC0303026);
            graphics.text(font, fit(font, view.koreanName(), cardWidth - 6), left + 3, top + 1, WHITE, true);
            var item = BuiltInRegistries.ITEM.getValue(Identifier.parse(view.itemId()));
            if (item != null) graphics.item(new ItemStack(item), left + 3, top + 10);
            int textWidth = cardWidth - 24;
            graphics.text(font, fit(font, view.tier() + " · ×" + view.quantity(), textWidth), left + 21, top + 10, MUTED, true);
            graphics.text(font, fit(font, view.reward() + " G", textWidth), left + 21, top + 19, success ? GREEN : GOLD, true);
        }
    }

    static String fit(Font font, String text, int width) {
        if (font.width(text) <= width) return text;
        return font.plainSubstrByWidth(text, Math.max(0, width - font.width("…"))) + "…";
    }
}
