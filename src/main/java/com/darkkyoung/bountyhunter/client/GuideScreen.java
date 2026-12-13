package com.darkkyoung.bountyhunter.client;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

/** Creative-style inventory grid with distinct tier buttons and a row scrollbar. */
final class GuideScreen extends Screen {
    private static final int CELL = 20, MAX_COLUMNS = 12, MAX_ROWS = 7;
    private static final int SLOT = 18, TEXT = 0xFF262626;
    private static final Identifier FIELD_JOURNAL = Identifier.fromNamespaceAndPath("bountyhunter", "field_journal");
    private final Map<String, ItemStack> icons = new HashMap<>();
    private List<GuideCatalog.Entry> source = GuideCatalog.entries();
    private List<GuideCatalog.Entry> entries = source;
    private String tier = "전체";
    private int panelLeft, panelTop, panelWidth, panelHeight, columns, rows, firstRow;
    private double dragOffset;
    private boolean dragging;

    GuideScreen() { super(Component.literal("현상금 도감")); }

    @Override protected void init() {
        columns = Math.max(1, Math.min(MAX_COLUMNS, (width - 35) / CELL));
        rows = Math.max(1, Math.min(MAX_ROWS, (height - 84) / CELL));
        panelWidth = Math.min(width - 8, Math.max(220, columns * CELL + 24));
        panelHeight = rows * CELL + 68;
        panelLeft = (width - panelWidth) / 2;
        panelTop = (height - panelHeight) / 2;
        firstRow = Math.min(firstRow, maxScroll());
        dragging = false;
        int tabWidth = (panelWidth - 16) / GuideCatalog.FILTERS.size();
        for (int i = 0; i < GuideCatalog.FILTERS.size(); i++) {
            String option = GuideCatalog.FILTERS.get(i);
            addRenderableWidget(new Tab(option, panelLeft + 8 + i * tabWidth, panelTop + 24, tabWidth - 1));
        }
        int footer = panelTop + panelHeight - 23;
        command("UI 편집", panelLeft + panelWidth - 64, footer, 56, () -> minecraft.gui.setScreen(new HudEditorScreen(this)));
        command("×", panelLeft + panelWidth - 24, panelTop + 4, 18, this::onClose);
    }

    private final class Tab extends Button {
        private final String option;
        Tab(String option, int x, int y, int width) {
            super(x, y, width, 18, Component.literal(option), button -> choose(option), DEFAULT_NARRATION);
            this.option = option;
        }
        @Override protected void extractContents(GuiGraphicsExtractor g) {
            int x = getX(), y = getY(), w = getWidth();
            var tint = TierPalette.of(option);
            boolean selected = option.equals(tier);
            g.fill(x, y, x + w, y + 18, isFocused() ? 0xFFFEF5DE : 0xFF433A34);
            g.fill(x + 1, y + 1, x + w - 1, y + 17,
                    selected ? tint.ink() : isHovered() ? 0xFFE8E1D7 : 0xFFDBD4CA);
            g.fill(x + 1, y + (selected ? 1 : 2), x + w - 1, y + (selected ? 3 : 3),
                    selected ? 0xFF342C27 : 0xFFF2EBE2);
            g.fill(x + 2, y + 15, x + w - 2, y + 17, tint.rim());
            g.text(font, option, x + (w - font.width(option)) / 2, y + (selected ? 6 : 5),
                    selected ? 0xFFFFF9EC : tint.ink(), false);
        }
    }

    private Button command(String label, int x, int y, int w, Runnable task) {
        return addRenderableWidget(Button.builder(Component.literal(label), button -> task.run()).bounds(x, y, w, 18).build());
    }

    private void choose(String option) {
        tier = option;
        firstRow = 0;
        refreshEntries();
    }

    private void refreshEntries() {
        source = GuideCatalog.entries();
        entries = tier.equals("전체") ? source :
                source.stream().filter(entry -> entry.tier().equals(tier)).toList();
        scrollTo(firstRow);
    }

    @Override public void tick() { if (source != GuideCatalog.entries()) refreshEntries(); }

    private int totalRows() { return (entries.size() + columns - 1) / columns; }
    private int maxScroll() { return Math.max(0, totalRows() - rows); }
    private void scrollTo(int value) { firstRow = Math.max(0, Math.min(maxScroll(), value)); }
    int firstVisibleRow() { return firstRow; }
    int scrollbarX() { return panelLeft + panelWidth - 11; }
    int scrollbarY() { return panelTop + 43; }
    int scrollbarHeight() { return rows * CELL - 2; }
    private int thumbHeight() {
        return maxScroll() == 0 ? scrollbarHeight()
                : Math.max(9, (int) Math.round(scrollbarHeight() * rows / (double) totalRows()));
    }
    private int thumbTop() {
        return scrollbarY() + (maxScroll() == 0 ? 0 : (int) Math.round(firstRow *
                (scrollbarHeight() - thumbHeight()) / (double) maxScroll()));
    }
    private void dragTo(double y) {
        int travel = scrollbarHeight() - thumbHeight();
        if (travel > 0) scrollTo((int) Math.round((y - scrollbarY() - dragOffset) * maxScroll() / travel));
    }

    @Override public void extractBackground(GuiGraphicsExtractor g) { g.fill(0, 0, width, height, 0x99000000); }

    @Override public void extractRenderState(GuiGraphicsExtractor g) {
        int x = panelLeft, y = panelTop;
        var palette = InventoryFrame.Palette.INVENTORY;
        var tint = TierPalette.of(tier);
        InventoryFrame.panel(g, x, y, panelWidth, panelHeight, palette);
        g.blitSprite(GuiPipeline.TEXTURED, FIELD_JOURNAL, x + 7, y + 3, 20, 20);
        g.text(font, Component.literal("현상금 도감").withStyle(net.minecraft.ChatFormatting.BOLD), x + 30, y + 5, TEXT, false);
        String payment = tier.matches("[A-F]") ? tier + " · " + number(GuideCatalog.reward(tier)) + " G" :
                tier.equals("제외") ? "추첨 제외" : "티어별 보상";
        g.text(font, payment, x + 30, y + 14, tint.ink(), false);

        int first = firstRow * columns, gridX = x + 8, gridY = scrollbarY();
        for (int cell = 0; cell < columns * rows; cell++) {
            int left = gridX + CELL * (cell % columns), top = gridY + CELL * (cell / columns);
            int index = first + cell;
            boolean hover = index < entries.size() && g.mouseX() >= left && g.mouseX() < left + SLOT
                    && g.mouseY() >= top && g.mouseY() < top + SLOT;
            InventoryFrame.slot(g, left, top, SLOT, palette, hover);
            if (index >= entries.size()) continue;
            var entry = entries.get(index);
            var color = TierPalette.of(entry.tier());
            var icon = icons.computeIfAbsent(entry.id(), id -> {
                var item = BuiltInRegistries.ITEM.getValue(Identifier.parse(id));
                return item == null ? ItemStack.EMPTY : new ItemStack(item);
            });
            g.fill(left, top, left + SLOT, top + 1, color.ink());
            g.fill(left, top + 1, left + 1, top + SLOT - 1, color.ink());
            g.fill(left + SLOT - 1, top + 1, left + SLOT, top + SLOT, color.rim());
            g.fill(left, top + SLOT - 1, left + SLOT, top + SLOT, color.rim());
            if (!icon.isEmpty()) g.item(icon, left + 1, top + 1);
            if (hover) {
                var lines = new ArrayList<Component>();
                var name = icon.isEmpty() ? Component.literal(entry.name()) : icon.getHoverName();
                lines.add(name.copy().withColor(color.light() & 0xFFFFFF));
                lines.add(Component.literal(entry.quantity() > 0 ? entry.tier() + " · " + number(GuideCatalog.reward(entry.tier())) + " G"
                        : "추첨 제외").withColor(color.light() & 0xFFFFFF));
                if (entry.quantity() > 0) {
                    int cap = icon.isEmpty() ? 64 : icon.getMaxStackSize();
                    int lo = Math.min(entry.quantity(), cap), hi = Math.min(entry.maximum(), cap);
                    lines.add(Component.literal("제출 수량: " + (lo == hi ? Integer.toString(lo) : lo + "–" + hi)));
                }
                if (!entry.status().equals("후보")) lines.add(Component.literal(entry.status()));
                if (!entry.condition().isBlank()) lines.add(Component.literal(entry.condition()));
                g.setTooltipForNextFrame(font, lines, java.util.Optional.empty(), g.mouseX(), g.mouseY());
            }
        }

        int track = scrollbarX(), top = scrollbarY();
        g.fill(track, top, track + 4, top + scrollbarHeight(), 0xFF756B68);
        if (maxScroll() > 0) {
            int thumb = thumbTop();
            g.fill(track, thumb, track + 4, thumb + thumbHeight(), dragging ? tint.ink() : 0xFF362D30);
            g.fill(track, thumb, track + 4, thumb + 1, tint.rim());
            g.text(font, (firstRow + 1) + "–" + Math.min(firstRow + rows, totalRows()) + " / " + totalRows() + "줄",
                    x + 8, y + panelHeight - 18, TEXT, false);
        }
        super.extractRenderState(g);
    }

    private static String number(int value) { return String.format(Locale.ROOT, "%,d", value); }

    @Override public boolean mouseScrolled(double x, double y, double horizontal, double vertical) {
        if (vertical != 0) { scrollTo(firstRow - (int) Math.copySign(Math.max(1, Math.round(Math.abs(vertical))), vertical)); return true; }
        return super.mouseScrolled(x, y, horizontal, vertical);
    }
    @Override public boolean mouseClicked(MouseButtonEvent e, boolean doubleClick) {
        if (maxScroll() > 0 && e.isLeftMouse() && e.x() >= scrollbarX() - 2 && e.x() < scrollbarX() + 7
                && e.y() >= scrollbarY() && e.y() < scrollbarY() + scrollbarHeight()) {
            int top = thumbTop(), h = thumbHeight();
            dragOffset = e.y() >= top && e.y() < top + h ? e.y() - top : h / 2.0;
            dragging = true;
            dragTo(e.y());
            return true;
        }
        return super.mouseClicked(e, doubleClick);
    }
    @Override public boolean mouseDragged(MouseButtonEvent e, double dx, double dy) {
        if (dragging && e.isLeftMouse()) { dragTo(e.y()); return true; }
        return super.mouseDragged(e, dx, dy);
    }
    @Override public boolean mouseReleased(MouseButtonEvent e) {
        if (dragging && e.isLeftMouse()) { dragging = false; return true; }
        return super.mouseReleased(e);
    }
    @Override public boolean keyPressed(KeyEvent e) {
        if (BountyClient.guideKey().matches(e) && !e.repeat()) { onClose(); return true; }
        switch (e.key()) {
            case InputConstants.KEY_PAGEUP -> scrollTo(firstRow - rows);
            case InputConstants.KEY_PAGEDOWN -> scrollTo(firstRow + rows);
            case InputConstants.KEY_HOME -> scrollTo(0);
            case InputConstants.KEY_END -> scrollTo(maxScroll());
            default -> { return super.keyPressed(e); }
        }
        return true;
    }
    @Override public boolean isPauseScreen() { return false; }
}
