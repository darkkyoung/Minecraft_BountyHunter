package com.darkkyoung.bountyhunter.client;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

final class GuideScreen extends Screen {
    private static final int GOLD = 0xFFF1CD76;
    private static final int TEXT = 0xFFF4F1E8;
    private static final int MUTED = 0xFFC4C1B4;
    private static final int CARD_HEIGHT = 42;
    private final Map<String, ItemStack> icons = new HashMap<>();
    private final List<Button> tabs = new ArrayList<>();
    private List<GuideCatalog.Entry> entries = GuideCatalog.ENTRIES;
    private String tier = "전체";
    private int panelLeft, panelWidth, columns, rows, cellWidth, page;
    private Button previous, next;

    GuideScreen() {
        super(Component.literal("바운티 헌터 도감"));
    }

    @Override protected void init() {
        panelWidth = Math.min(width - 14, 860);
        panelLeft = (width - panelWidth) / 2;
        columns = Math.max(1, (panelWidth - 14) / 77);
        cellWidth = (panelWidth - 14) / columns;
        rows = Math.max(1, (height - 122) / CARD_HEIGHT);
        page = Math.min(page, pageCount() - 1);
        tabs.clear();
        int tabWidth = (panelWidth - 16) / GuideCatalog.FILTERS.size();
        for (int i = 0; i < GuideCatalog.FILTERS.size(); i++) {
            String option = GuideCatalog.FILTERS.get(i);
            tabs.add(addRenderableWidget(Button.builder(Component.literal(option), button -> choose(option))
                    .bounds(panelLeft + 8 + i * tabWidth, 58, tabWidth - 2, 18).build()));
        }
        previous = command("‹ 이전", panelLeft + 8, 48, () -> turn(-1));
        next = command("다음 ›", panelLeft + 60, 48, () -> turn(1));
        command("편집", panelLeft + panelWidth - 62, 54, () -> minecraft.gui.setScreen(new HudEditorScreen(this)));
        refreshButtons();
    }

    private Button command(String label, int x, int w, Runnable task) {
        return addRenderableWidget(Button.builder(Component.literal(label), button -> task.run())
                .bounds(x, height - 31, w, 20).build());
    }

    private void choose(String option) {
        tier = option;
        entries = option.equals("전체") ? GuideCatalog.ENTRIES
                : GuideCatalog.ENTRIES.stream().filter(entry -> entry.tier().equals(option)).toList();
        page = 0;
        refreshButtons();
    }

    private int capacity() { return Math.max(1, columns * rows); }
    private int pageCount() { return Math.max(1, (entries.size() + capacity() - 1) / capacity()); }
    private void turn(int direction) {
        page = Math.max(0, Math.min(page + direction, pageCount() - 1));
        refreshButtons();
    }
    private void refreshButtons() {
        previous.active = page > 0;
        next.active = page < pageCount() - 1;
        for (int i = 0; i < tabs.size(); i++) {
            String option = GuideCatalog.FILTERS.get(i);
            tabs.get(i).setMessage(Component.literal(option.equals(tier) ? "[" + option + "]" : option));
        }
    }

    @Override public void extractRenderState(GuiGraphicsExtractor g) {
        int left = panelLeft;
        g.fill(left, 5, left + panelWidth, height - 5, 0xEF161916);
        g.fill(left, 5, left + panelWidth, 6, GOLD);
        g.text(font, "바운티 헌터 도감", left + 8, 12, GOLD, true);
        g.text(font, "26.4 후보 212개 · 보상 초안", left + 8, 25, TEXT, false);
        g.text(font, "실제 지급액은 경기 HUD 기준", left + 8, 38, MUTED, false);
        drawRewards(g);
        int first = page * capacity();
        for (int k = first; k < Math.min(entries.size(), first + capacity()); k++) {
            var entry = entries.get(k);
            int cell = k - first;
            drawCard(g, entry, left + 7 + cellWidth * (cell % columns), 81 + CARD_HEIGHT * (cell / columns));
        }
        if (entries.isEmpty()) g.text(font, "표시할 항목이 없습니다.", left + 8, 87, MUTED, true);
        String counter = (page + 1) + " / " + pageCount() + "   (" + entries.size() + "개)";
        g.text(font, counter, left + 115, height - 25, TEXT, false);
        super.extractRenderState(g);
    }

    private void drawRewards(GuiGraphicsExtractor g) {
        int x = panelLeft + 8, band = (panelWidth - 16) / 6;
        for (int i = 1; i < 7; i++) {
            String grade = GuideCatalog.FILTERS.get(i);
            String price = grade + " " + number(GuideCatalog.reward(grade));
            g.text(font, BountyHud.fit(font, price, band - 2), x + (i - 1) * band, 48, color(grade), false);
        }
    }

    private void drawCard(GuiGraphicsExtractor g, GuideCatalog.Entry entry, int left, int top) {
        int right = left + cellWidth - 3, bottom = top + CARD_HEIGHT - 2;
        boolean hover = g.mouseX() >= left && g.mouseX() < right && g.mouseY() >= top && g.mouseY() < bottom;
        g.fill(left, top, right, bottom, hover ? 0xFF444339 : 0xFF2E3129);
        g.fill(left, top, right, top + 1, color(entry.tier()));
        ItemStack icon = icons.computeIfAbsent(entry.id(), id -> {
            var item = BuiltInRegistries.ITEM.getValue(Identifier.parse(id));
            return item == null ? ItemStack.EMPTY : new ItemStack(item);
        });
        if (!icon.isEmpty()) g.item(icon, left + 4, top + 5);
        g.text(font, entry.tier(), left + 23, top + 5, color(entry.tier()), true);
        String payment = entry.quantity() > 0 ? number(GuideCatalog.reward(entry.tier())) + " G" : "추첨 제외";
        g.text(font, BountyHud.fit(font, payment, cellWidth - 27), left + 23, top + 16, MUTED, false);
        g.text(font, BountyHud.fit(font, entry.name(), cellWidth - 10), left + 4, top + 29, TEXT, true);
        if (hover) {
            g.setComponentTooltipForNextFrame(font, List.of(Component.literal(entry.name()),
                    Component.literal(entry.quantity() > 0 ? entry.tier() + " · " + entry.quantity() + "개 기준 " + payment : payment),
                    Component.literal((entry.newItem() ? "26.4 추가 · " : "") + entry.status())), g.mouseX(), g.mouseY());
        }
    }

    private static String number(int value) { return String.format(Locale.ROOT, "%,d", value); }
    private static int color(String tier) {
        return switch (tier) {
            case "F" -> 0xFFC9BBA8;
            case "E" -> 0xFFB2DAA6;
            case "D" -> 0xFF93D8BD;
            case "C" -> 0xFF84CFFF;
            case "B" -> 0xFFC5A5FF;
            case "A" -> GOLD;
            default -> MUTED;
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
