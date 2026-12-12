package com.darkkyoung.bountyhunter.client;

import com.darkkyoung.bountyhunter.core.Board;
import java.util.Locale;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

final class BountyHud {
    private static final int GOLD = 0xFFF1CD76;
    private static final int WHITE = 0xFFF6F4E9;
    private static final int MUTED = 0xFFBEBDB1;
    private static final int GREEN = 0xFF99E49D;
    private static final int WIDTH = 146;
    private static final int ROW_HEIGHT = 21;

    private BountyHud() {}

    static void render(GuiGraphicsExtractor graphics, DeltaTracker time) {
        var mc = Minecraft.getInstance();
        var snapshot = BountyClient.snapshot();
        if (snapshot == null || mc.player == null || mc.gui.screen() != null || mc.gui.hud.isHidden()) return;
        int screenWidth = mc.getWindow().getGuiScaledWidth();
        int screenHeight = mc.getWindow().getGuiScaledHeight();
        // When the screen is especially narrow, keep clear of the center boss-bar layer.
        int y = screenWidth < 420 ? 24 : 8;
        int x = Math.max(4, screenWidth - WIDTH - 8);
        int right = Math.min(x + WIDTH, screenWidth - 4);
        if (right - x < 104 || screenHeight < y + 104) return;

        var font = mc.font;
        graphics.fill(x, y, right, y + 97, 0xDE181910);
        graphics.fill(x, y, right, y + 1, GOLD);
        graphics.text(font, "BOUNTY HUNTER", x + 5, y + 4, GOLD, true);
        String score = String.format(Locale.ROOT, "%,d G", snapshot.score());
        String headline = "누적  " + score;
        if (font.width(headline) > right - x - 10) headline = score;
        graphics.text(font, headline, x + 5, y + 15, WHITE, true);
        for (int i = 0; i < Board.SLOT_COUNT; i++) {
            var view = snapshot.slots().get(i);
            int top = y + 27 + i * ROW_HEIGHT;
            boolean success = BountyClient.flash() > 0 && i == snapshot.submittedSlot();
            graphics.fill(x + 4, top, right - 4, top + 19, success ? 0xC036583D : 0xC0303026);
            var item = BuiltInRegistries.ITEM.getValue(Identifier.parse(view.itemId()));
            if (item != null) graphics.item(new ItemStack(item), x + 6, top + 1);
            graphics.text(font, view.koreanName(), x + 27, top + 1, WHITE, true);
            graphics.text(font, view.tier() + " · ×" + view.quantity(), x + 27, top + 10, MUTED, true);
            String reward = view.reward() + " G";
            graphics.text(font, reward, right - 8 - font.width(reward), top + 10, success ? GREEN : GOLD, true);
        }
        String status = BountyClient.insufficient() ? "제출 수량 부족" : BountyClient.flash() > 0 ? "제출 완료" : "";
        if (!status.isEmpty()) {
            graphics.fill(x, y + 97, right, y + 108, 0xDE181910);
            graphics.text(font, status, x + 5, y + 98, BountyClient.insufficient() ? GOLD : GREEN, true);
        }
    }
}
