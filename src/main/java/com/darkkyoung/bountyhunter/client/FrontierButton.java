package com.darkkyoung.bountyhunter.client;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.Font;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/** Shared stitched-leather and brass controls. Hit testing and narration stay native. */
final class FrontierButton extends Button {
    private final Font font;
    private final boolean brass;
    ItemStack icon = ItemStack.EMPTY;
    boolean selected;

    FrontierButton(Font font, String label, int x, int y, int width, int height, boolean brass, Runnable action) {
        super(x, y, width, height, Component.literal(label), b -> action.run(), DEFAULT_NARRATION);
        this.font = font;
        this.brass = brass;
    }

    @Override protected void extractContents(GuiGraphicsExtractor g) {
        int x = getX(), y = getY(), w = getWidth(), h = getHeight();
        boolean hot = active && (isHovered() || isFocused());
        boolean gold = selected || brass;
        int edge = hot ? 0xFFFFF6BB : gold ? 0xFFFFCE6B : 0xFFC48747;
        int face = !active ? 0xFF493F38 : gold ? (hot ? 0xFFFFDE87 : 0xFFEFB752)
                : (hot ? 0xFF934828 : 0xFF58291D);
        g.fill(x + 1, y, x + w - 1, y + h, 0xFF2A150F);
        g.fill(x, y + 1, x + w, y + h - 1, 0xFF2A150F);
        g.fill(x + 1, y + 1, x + w - 1, y + h - 2, active ? edge : 0xFF84705B);
        g.fill(x + 2, y + 2, x + w - 2, y + h - 3, face);
        if (!icon.isEmpty()) g.item(icon, x + 3, y + (h - 16) / 2);
        String text = BountyHud.fit(font, getMessage().getString(), w - (icon.isEmpty() ? 6 : 24));
        g.text(font, text, x + (icon.isEmpty() ? (w - font.width(text)) / 2 : 21), y + (h - 8) / 2 - 1,
                !active ? 0xFFD1C3B1 : gold ? 0xFF391D0C : 0xFFFFECC5, false);
    }
}
