package com.darkkyoung.bountyhunter.client;

import com.darkkyoung.bountyhunter.core.Board;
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
    private static final int WIDTH = 276;
    private static final int HEIGHT = 55;
    private static final int TOP = 7;
    private static final int TOAST_GAP = 5;
    private static final int VANILLA_BOSS_WIDTH = 182;

    private record Layout(int x, int y, int width) {
        int bottom() { return y + HEIGHT; }
    }

    private BountyHud() {}

    private static Layout layout(Minecraft mc, GuiGraphicsExtractor graphics) {
        if (BountyClient.snapshot() == null || mc.player == null || mc.level == null
                || mc.gui.screen() != null || mc.gui.hud.isHidden()
                || mc.getDebugOverlay().showDebugScreen() || mc.options.keyPlayerList.isDown()) return null;

        int screenWidth = graphics.guiWidth();
        int width = Math.min(WIDTH, screenWidth - 12);
        if (width < 144 || graphics.guiHeight() < TOP + HEIGHT) return null;
        int x = (screenWidth - width) / 2;
        int laneWidth = Math.max(width, VANILLA_BOSS_WIDTH);
        int laneLeft = (screenWidth - laneWidth) / 2;
        int y = TOP;
        for (Object instance : ((ToastManagerAccess) mc.gui.toastManager()).bountyhunter$visibleToasts()) {
            var view = (ToastInstanceAccess) instance;
            var toast = view.bountyhunter$toast();
            // Reserve the fully visible footprint until the toast exits, so the
            // board does not creep up and down with the sliding animation.
            float left = toast.xPos(screenWidth, 1);
            float top = toast.yPos(view.bountyhunter$firstSlot());
            if (left < laneLeft + laneWidth + TOAST_GAP && left + toast.width() > laneLeft - TOAST_GAP
                    && top < graphics.guiHeight() / 2f)
                y = Math.max(y, (int) Math.ceil(top + toast.height()) + TOAST_GAP);
        }
        return new Layout(x, y, width);
    }

    static int bossBarOffset(GuiGraphicsExtractor graphics) {
        var board = layout(Minecraft.getInstance(), graphics);
        // Vanilla's first boss name starts at y=3 (the bar is at y=12).
        // Translating the whole vanilla overlay leaves a 6 px name gap.
        return board == null ? 0 : board.bottom() + 3;
    }

    static void render(GuiGraphicsExtractor graphics) {
        var mc = Minecraft.getInstance();
        var board = layout(mc, graphics);
        if (board == null) return;
        var snapshot = BountyClient.snapshot();
        int x = board.x(), y = board.y(), width = board.width();
        int right = x + width;
        var font = mc.font;

        graphics.fill(x, y, right, board.bottom(), 0xDE181910);
        graphics.fill(x, y, right, y + 1, GOLD);
        String score = fit(font, String.format(Locale.ROOT, "%,d G", snapshot.score()), width - 93);
        graphics.text(font, "BOUNTY HUNTER", x + 5, y + 4, GOLD, true);
        graphics.text(font, score, right - 5 - font.width(score), y + 4, WHITE, true);

        int cardArea = width - 8;
        int top = y + 15;
        for (int i = 0; i < Board.SLOT_COUNT; i++) {
            var view = snapshot.slots().get(i);
            int left = x + 4 + i * cardArea / Board.SLOT_COUNT;
            int cardRight = x + 4 + (i + 1) * cardArea / Board.SLOT_COUNT - (i < Board.SLOT_COUNT - 1 ? 2 : 0);
            int cardWidth = cardRight - left;
            boolean success = BountyClient.flash() > 0 && i == snapshot.submittedSlot();
            graphics.fill(left, top, cardRight, top + 28, success ? 0xC036583D : 0xC0303026);
            graphics.text(font, fit(font, view.koreanName(), cardWidth - 6), left + 3, top + 1, WHITE, true);
            var item = BuiltInRegistries.ITEM.getValue(Identifier.parse(view.itemId()));
            if (item != null) graphics.item(new ItemStack(item), left + 3, top + 10);
            int textWidth = cardWidth - 24;
            graphics.text(font, fit(font, view.tier() + " · ×" + view.quantity(), textWidth), left + 21, top + 10, MUTED, true);
            graphics.text(font, fit(font, view.reward() + " G", textWidth), left + 21, top + 19, success ? GREEN : GOLD, true);
        }
        boolean insufficient = BountyClient.insufficient();
        String status = insufficient ? "제출 수량 부족" : BountyClient.flash() > 0 ? "제출 완료" : "";
        if (!status.isEmpty())
            graphics.text(font, status, x + (width - font.width(status)) / 2, y + 45, insufficient ? GOLD : GREEN, true);
    }

    private static String fit(Font font, String text, int width) {
        if (font.width(text) <= width) return text;
        return font.plainSubstrByWidth(text, Math.max(0, width - font.width("…"))) + "…";
    }
}
