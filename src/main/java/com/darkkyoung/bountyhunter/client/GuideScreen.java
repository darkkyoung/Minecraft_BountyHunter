package com.darkkyoung.bountyhunter.client;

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
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

/** Compact, read-only creative-inventory grid, following the AllBlocks codex slot layout. */
final class GuideScreen extends Screen {
    private static final int CELL = 20, MAX_COLUMNS = 12, MAX_ROWS = 7;
    private static final int SLOT = 18, TEXT = 0xFF262626, MUTED = 0xFF454545;
    private static final Identifier FIELD_JOURNAL = Identifier.fromNamespaceAndPath("bountyhunter", "field_journal");
    private final Map<String, ItemStack> icons = new HashMap<>();
    private final List<Button> tabs = new ArrayList<>();
    private List<GuideCatalog.Entry> entries = GuideCatalog.entries();
    private String tier = "전체";
    private int panelLeft, panelTop, panelWidth, panelHeight, columns, rows, page;
    private Button previous, next;

    GuideScreen() { super(Component.literal("현상금 도감")); }

    @Override protected void init() {
        columns = Math.max(1, Math.min(MAX_COLUMNS, (width - 32) / CELL));
        rows = Math.max(1, Math.min(MAX_ROWS, (height - 84) / CELL));
        panelWidth = Math.min(width - 8, Math.max(220, columns * CELL + 20));
        panelHeight = rows * CELL + 68;
        panelLeft = (width - panelWidth) / 2;
        panelTop = (height - panelHeight) / 2;
        page = Math.min(page, pageCount() - 1);
        tabs.clear();
        int tabWidth = (panelWidth - 16) / GuideCatalog.FILTERS.size();
        for (int i = 0; i < GuideCatalog.FILTERS.size(); i++) {
            String option = GuideCatalog.FILTERS.get(i);
            tabs.add(addRenderableWidget(Button.builder(Component.literal(option), button -> choose(option))
                    .bounds(panelLeft + 8 + i * tabWidth, panelTop + 24, tabWidth - 1, 18).build()));
        }
        int footer = panelTop + panelHeight - 23;
        previous = command("‹", panelLeft + 8, footer, 20, () -> turn(-1));
        next = command("›", panelLeft + 30, footer, 20, () -> turn(1));
        command("편집", panelLeft + panelWidth - 52, footer, 44, () -> minecraft.gui.setScreen(new HudEditorScreen(this)));
        command("×", panelLeft + panelWidth - 24, panelTop + 4, 18, this::onClose);
        refreshButtons();
    }
    private Button command(String label, int x, int y, int w, Runnable task) {
        return addRenderableWidget(Button.builder(Component.literal(label), button -> task.run()).bounds(x, y, w, 18).build());
    }
    private void choose(String option) {
        tier = option;
        entries = option.equals("전체") ? GuideCatalog.entries() :
                GuideCatalog.entries().stream().filter(entry -> entry.tier().equals(option)).toList();
        page = 0;
        refreshButtons();
    }
    private int capacity() { return Math.max(1, columns * rows); }
    private int pageCount() { return Math.max(1, (entries.size() + capacity() - 1) / capacity()); }
    private void turn(int direction) { page = Math.max(0, Math.min(page + direction, pageCount() - 1)); refreshButtons(); }
    private void refreshButtons() {
        previous.active = page > 0;
        next.active = page < pageCount() - 1;
        for (int i = 0; i < tabs.size(); i++) {
            String option = GuideCatalog.FILTERS.get(i);
            tabs.get(i).setMessage(Component.literal(option.equals(tier) ? "[" + option + "]" : option));
        }
    }
    @Override public void extractBackground(GuiGraphicsExtractor g) { g.fill(0, 0, width, height, 0x99000000); }

    @Override public void extractRenderState(GuiGraphicsExtractor g) {
        int x = panelLeft, y = panelTop, bottom = y + panelHeight;
        var palette = InventoryFrame.Palette.INVENTORY;
        InventoryFrame.panel(g, x, y, panelWidth, panelHeight, palette);
        g.blitSprite(GuiPipeline.TEXTURED, FIELD_JOURNAL, x + 7, y + 3, 20, 20);
        g.text(font, "현상금 도감", x + 30, y + 5, TEXT, false);
        String payment = tier.matches("[A-F]") ? tier + " · " + number(GuideCatalog.reward(tier)) + " G" : "티어별 보상";
        g.text(font, payment, x + 30, y + 14, MUTED, false);
        int first = page * capacity(), gridX = x + (panelWidth - columns * CELL) / 2 + 1, gridY = y + 43;
        for (int cell = 0; cell < capacity(); cell++) {
            int left = gridX + CELL * (cell % columns), top = gridY + CELL * (cell / columns);
            int index = first + cell;
            boolean hover = index < entries.size()
                    && g.mouseX() >= left && g.mouseX() < left + SLOT && g.mouseY() >= top && g.mouseY() < top + SLOT;
            InventoryFrame.slot(g, left, top, SLOT, palette, hover);
            if (index >= entries.size()) continue;
            var entry = entries.get(index);
            var icon = icons.computeIfAbsent(entry.id(), id -> {
                var item = BuiltInRegistries.ITEM.getValue(Identifier.parse(id));
                return item == null ? ItemStack.EMPTY : new ItemStack(item);
            });
            if (!icon.isEmpty()) g.item(icon, left + 1, top + 1);
            g.fill(left + 2, top + SLOT - 1, left + SLOT - 2, top + SLOT, tierColor(entry.tier()));
            if (hover) {
                var lines = new ArrayList<Component>();
                lines.add(icon.isEmpty() ? Component.literal(entry.name()) : icon.getHoverName());
                lines.add(Component.literal(entry.quantity() > 0 ? entry.tier() + " · " + number(GuideCatalog.reward(entry.tier())) + " G" : "추첨 제외"));
                if (entry.quantity() > 0) {
                    int cap = icon.isEmpty() ? 64 : icon.getMaxStackSize();
                    int lo = Math.min(entry.quantity(), cap), hi = Math.min(entry.maximum(), cap);
                    lines.add(Component.literal("제출 수량: " + (lo == hi ? Integer.toString(lo) : lo + "~" + hi) + "개"));
                }
                lines.add(Component.literal((entry.newItem() ? "26.4 추가 · " : "") + entry.status()));
                lines.add(Component.literal(entry.condition()));
                lines.add(Component.literal(entry.status().equals("후보") ? "조건 충족 시 출제 · 현재 HUD 우선" : "실제 추첨 비활성"));
                g.setComponentTooltipForNextFrame(font, lines, g.mouseX(), g.mouseY());
            }
        }
        g.text(font, (page + 1) + " / " + pageCount(), x + 58, bottom - 18, TEXT, false);
        super.extractRenderState(g);
    }

    private static String number(int value) { return String.format(Locale.ROOT, "%,d", value); }
    static int tierColor(String tier) {
        return switch (tier) {
            case "F" -> 0xFFBFB4A2;
            case "E" -> 0xFFD1E0C5;
            case "D" -> 0xFF79D391;
            case "C" -> 0xFF81C8FF;
            case "B" -> 0xFFC5A5FF;
            case "A" -> 0xFFF1CD76;
            default -> 0xFF777777;
        };
    }
    @Override public boolean mouseScrolled(double x, double y, double horizontal, double vertical) {
        if (vertical != 0) { turn(vertical < 0 ? 1 : -1); return true; }
        return super.mouseScrolled(x, y, horizontal, vertical);
    }
    @Override public boolean keyPressed(KeyEvent event) {
        if (BountyClient.guideKey().matches(event) && !event.repeat()) { onClose(); return true; }
        return super.keyPressed(event);
    }
    @Override public boolean isPauseScreen() { return false; }
}
