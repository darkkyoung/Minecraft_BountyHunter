package com.darkkyoung.bountyhunter.client;

import net.minecraft.client.gui.GuiGraphicsExtractor;

/** Pixel bevels like vanilla's inventory, with a darker palette for the persistent HUD. */
final class InventoryFrame {
    enum Palette {
        INVENTORY(0xFF171717, 0xFFC6C6C6, 0xFFF7F7F7, 0xFF555555, 0xFF8B8B8B, 0xFFBABABA),
        HUD(0xFF161719, 0xFF303136, 0xFF9A9BA0, 0xFF54565D, 0xFF424348, 0xFF424348);

        final int outline, surface, light, dark, inset, hover;

        Palette(int outline, int surface, int light, int dark, int inset, int hover) {
            this.outline = outline;
            this.surface = surface;
            this.light = light;
            this.dark = dark;
            this.inset = inset;
            this.hover = hover;
        }
    }

    private InventoryFrame() {}

    static void panel(GuiGraphicsExtractor g, int x, int y, int w, int h, Palette p) {
        g.fill(x, y, x + w, y + h, p.outline);
        g.fill(x + 1, y + 1, x + w - 1, y + h - 1, p.dark);
        g.fill(x + 1, y + 1, x + w - 1, y + 2, p.light);
        g.fill(x + 1, y + 2, x + 2, y + h - 2, p.light);
        g.fill(x + 2, y + 2, x + w - 2, y + h - 2, p.surface);
    }

    static void slot(GuiGraphicsExtractor g, int x, int y, int size, Palette p, boolean hover) {
        g.fill(x, y, x + size, y + size, p.light);
        g.fill(x, y, x + size - 1, y + size - 1, p == Palette.HUD ? p.outline : p.dark);
        g.fill(x + 1, y + 1, x + size - 1, y + size - 1, hover ? p.hover : p.inset);
    }
}
