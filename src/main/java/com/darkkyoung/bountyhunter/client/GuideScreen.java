package com.darkkyoung.bountyhunter.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.darkkyoung.bountyhunter.fabric.BountyPackets;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import java.util.UUID;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

/** Western field ledger with distinct tier buttons and a row scrollbar. */
final class GuideScreen extends Screen {
    private static final int CELL = 20, MAX_COLUMNS = 12, MAX_ROWS = 7;
    private static final int SLOT = 18, TEXT = 0xFF402316;
    private static final Identifier LEDGER = Identifier.fromNamespaceAndPath("bountyhunter", "frontier_ledger");
    private final Map<String, ItemStack> icons = new HashMap<>();
    private final Map<String, String> searchIndex = new HashMap<>();
    private final Map<String, String> draft = new java.util.LinkedHashMap<>();
    private final UUID editMatch;
    private Screen parent;
    private String tierSelection;
    private int selectedShopSlot;
    private String query = "";
    private Map<String, Integer> creativeOrder = Map.of();
    private List<BountyPackets.View> orderedBoard = List.of();
    private EditBox search;
    private Button shop;
    private List<GuideCatalog.Entry> source = GuideCatalog.entries();
    private List<GuideCatalog.Entry> entries = source;
    private String tier = "전체";
    private int panelLeft, panelTop, panelWidth, panelHeight, contentY, columns, rows, firstRow;
    private double dragOffset;
    private boolean dragging;

    GuideScreen() { this(null); }

    GuideScreen(UUID editMatch) {
        super(Component.literal(editMatch == null ? "현상금 도감" : "티어 표 수정"));
        this.editMatch = editMatch;
    }

    GuideScreen returnTo(Screen parent) { this.parent=parent; return this; }
    @Override public void onClose() { minecraft.gui.setScreen(parent); }
    @Override protected void init() {
        columns = Math.max(1, Math.min(MAX_COLUMNS, (width - 42) / CELL));
        int controls = editMatch == null ? 74 : 96;
        rows = Math.max(1, Math.min(MAX_ROWS, ((height - 8) * 3 / 4 - controls) / CELL));
        panelWidth = Math.min(width - 8, Math.max(220, columns * CELL + 34));
        panelHeight = (rows * CELL + controls) * 4 / 3;
        panelLeft = (width - panelWidth) / 2;
        panelTop = (height - panelHeight) / 2;
        contentY = panelTop + panelHeight / 4;
        firstRow = Math.min(firstRow, maxScroll());
        dragging = false;
        int tabWidth = (panelWidth - 24) / GuideCatalog.FILTERS.size();
        for (int i = 0; i < GuideCatalog.FILTERS.size(); i++) {
            String option = GuideCatalog.FILTERS.get(i);
            addRenderableWidget(new Tab(option, panelLeft + 12 + i * tabWidth, contentY + 4, tabWidth - 1));
        }
        search = new EditBox(font, panelLeft + 17, contentY + 28, panelWidth - 34, 10, Component.literal("아이템 검색"));
        search.setBordered(false);
        search.setTextColor(0xFFFFE9BD);
        search.setMaxLength(72);
        search.setHint(Component.literal("아이템 이름 또는 ID 검색").withColor(0xDFC49B));
        search.setValue(query);
        search.setResponder(value -> {
            query = value;
            firstRow = 0;
            refreshEntries();
        });
        addRenderableWidget(search);
        int footer = panelTop + panelHeight - 28;
        if (editMatch == null) {
            int w = 56;
            command("UI 편집", panelLeft + panelWidth - 68, footer, w, () -> minecraft.gui.setScreen(new HudEditorScreen(this)));
            shop = command("상점", panelLeft + panelWidth - 127, footer, 55,
                    () -> minecraft.gui.setScreen(new BountyShopScreen(this, selectedShopSlot)));
            shop.active = BountyClient.wallet() != null && ClientPlayNetworking.canSend(BountyPackets.PurchaseRequest.TYPE);
        } else {
            int left = panelLeft + 12, width = (panelWidth - 24) / 7;
            int y = footer - 21;
            for (var value : List.of("F", "E", "D", "C", "B", "A", "기본")) {
                command(value, left, y, width - 1, () -> {
                    if (tierSelection != null) {
                        draft.put(tierSelection, value.equals("기본") ? "default" : value);
                        refreshEntries();
                    }
                });
                left += width;
            }
            command("저장", panelLeft + panelWidth - 60, footer, 48, () -> {
                if (!draft.isEmpty() && ClientPlayNetworking.canSend(BountyPackets.ApplyTiers.TYPE))
                    ClientPlayNetworking.send(new BountyPackets.ApplyTiers(editMatch, Map.copyOf(draft)));
                onClose();
            });
            command("취소", panelLeft + panelWidth - 112, footer, 48, this::onClose);
        }
        command("×", panelLeft + panelWidth - 28, panelTop + 9, 18, this::onClose);
        creativeOrder = creativeOrder();
        refreshEntries();
    }

    private Map<String, Integer> creativeOrder() {
        if (minecraft.level == null) return Map.of();
        var order = new java.util.LinkedHashMap<String, Integer>();
        net.minecraft.world.item.CreativeModeTabs.tryRebuildTabContents(
                minecraft.level.enabledFeatures(), false, minecraft.level.registryAccess());
        for (var stack : net.minecraft.world.item.CreativeModeTabs.searchTab().getDisplayItems()) {
            String id = BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
            order.putIfAbsent(id, order.size());
        }
        return order;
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
                    selected ? tint.ink() : isHovered() ? 0xFFFFEDB6 : 0xFFEBC38A);
            g.fill(x + 1, y + (selected ? 1 : 2), x + w - 1, y + (selected ? 3 : 3),
                    selected ? 0xFF342C27 : 0xFFFFE3B1);
            g.fill(x + 2, y + 15, x + w - 2, y + 17, tint.rim());
            g.text(font, option, x + (w - font.width(option)) / 2, y + (selected ? 6 : 5),
                    selected ? 0xFFFFF9EC : tint.ink(), false);
        }
    }

    private Button command(String label, int x, int y, int w, Runnable task) {
        return addRenderableWidget(new FrontierButton(font, label, x, y, w, 18, label.equals("상점") || label.equals("저장"), task));
    }

    private void choose(String option) {
        tier = option;
        firstRow = 0;
        refreshEntries();
    }

    private String tierOf(GuideCatalog.Entry entry) {
        var value = draft.get(entry.id());
        if ("default".equals(value)) return GuideCatalog.base(entry.id()).tier();
        return value == null ? entry.tier() : value;
    }

    private ItemStack icon(GuideCatalog.Entry entry) {
        return icons.computeIfAbsent(entry.id(), id -> {
            var item = BuiltInRegistries.ITEM.getValue(Identifier.parse(id));
            return item == null ? ItemStack.EMPTY : new ItemStack(item);
        });
    }

    private boolean matches(GuideCatalog.Entry entry, String needle) {
        if (needle.isEmpty()) return true;
        var keys = searchIndex.computeIfAbsent(entry.id(), id ->
                GuideCatalog.searchable(entry.name()) + " | " + GuideCatalog.searchable(id)
                + " | " + GuideCatalog.searchable(icon(entry).getHoverName().getString()));
        return keys.contains(needle);
    }

    private void refreshEntries() {
        source = GuideCatalog.entries();
        String needle = GuideCatalog.searchable(query);
        var filtered = source.stream().filter(entry -> tier.equals("전체") || tierOf(entry).equals(tier))
                .filter(entry -> matches(entry, needle));
        var snapshot = BountyClient.snapshot();
        orderedBoard = snapshot == null ? List.of() : snapshot.slots();
        var active = new HashMap<String, Integer>();
        for (int i = 0; i < orderedBoard.size(); i++) active.put(orderedBoard.get(i).itemId(), i);
        entries = filtered.sorted(java.util.Comparator
                .comparingInt((GuideCatalog.Entry e) -> tier.equals("전체") ? active.getOrDefault(e.id(), 3) : 3)
                .thenComparing(e -> needle.contains(":") && !GuideCatalog.searchable(e.id()).equals(needle))
                .thenComparingInt(e -> creativeOrder.getOrDefault(e.id(), Integer.MAX_VALUE))
                .thenComparing(GuideCatalog.Entry::id)).toList();
        scrollTo(firstRow);
    }

    @Override public void tick() {
        var board = BountyClient.snapshot();
        if (source != GuideCatalog.entries() || !orderedBoard.equals(board == null ? List.of() : board.slots())) refreshEntries();
        if (shop != null) shop.active = BountyClient.wallet() != null && ClientPlayNetworking.canSend(BountyPackets.PurchaseRequest.TYPE);
    }

    private int totalRows() { return (entries.size() + columns - 1) / columns; }
    private int maxScroll() { return Math.max(0, totalRows() - rows); }
    private void scrollTo(int value) { firstRow = Math.max(0, Math.min(maxScroll(), value)); }
    int firstVisibleRow() { return firstRow; }
    int firstSlotX() { return panelLeft + 13; }
    java.util.List<String> visibleIds() { return entries.stream().map(GuideCatalog.Entry::id).toList(); }
    int scrollbarX() { return panelLeft + panelWidth - 16; }
    int scrollbarY() { return contentY + 42; }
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
        var tint = TierPalette.of(tier);
        g.blitSprite(GuiPipeline.TEXTURED, LEDGER, x, y, panelWidth, panelHeight);
        int titleX = x + panelWidth / 5, titleY = y + (contentY - y - 26) / 2;
        g.fill(titleX, titleY, titleX + 74, titleY + 26, 0xE73B170F);
        g.fill(titleX, titleY + 25, titleX + 74, titleY + 26, 0xFFEDB361);
        g.text(font, Component.literal(editMatch == null ? "현상금 도감" : "티어 표 수정").withStyle(net.minecraft.ChatFormatting.BOLD),
                titleX + 5, titleY + 3, 0xFFFFE1A1, false);
        g.fill(x + 12, contentY + 24, x + panelWidth - 12, contentY + 39, search.isFocused() ? 0xFFB56325 : 0xFF885122);
        g.fill(x + 13, contentY + 25, x + panelWidth - 13, contentY + 38, 0xFF3A2118);
        String payment = tier.matches("[A-F]") ? tier + " · " + number(GuideCatalog.reward(tier)) + " G" :
                tier.equals("제외") ? "추첨 제외" : "티어별 보상";
        g.text(font, payment, titleX + 5, titleY + 14, tint.light(), false);
        var snapshot = BountyClient.snapshot();

        int first = firstRow * columns, gridX = x + 12, gridY = scrollbarY();
        for (int cell = 0; cell < columns * rows; cell++) {
            int left = gridX + CELL * (cell % columns), top = gridY + CELL * (cell / columns);
            int index = first + cell;
            boolean hover = index < entries.size() && g.mouseX() >= left && g.mouseX() < left + SLOT
                    && g.mouseY() >= top && g.mouseY() < top + SLOT;
            g.fill(left, top, left + SLOT, top + SLOT, hover ? 0xFFFFF4D5 : 0x492D130A);
            if (index >= entries.size()) continue;
            var entry = entries.get(index);
            int active = snapshot == null ? -1 : snapshot.indexOf(entry.id());
            String displayedTier = active >= 0 ? snapshot.slots().get(active).tier() : tierOf(entry);
            var color = TierPalette.of(displayedTier);
            var icon = icon(entry);
            if (active >= 0) {
                g.fill(left + 1, top + 1, left + SLOT - 1, top + SLOT - 1, color.light());
                g.fill(left + 1, top + SLOT - 4, left + SLOT - 1, top + SLOT - 1, color.rim());
            }
            if (entry.id().equals(tierSelection)) {
                g.fill(left + 2, top + 2, left + SLOT - 2, top + SLOT - 2, 0xFFFFE7A7);
            }
            g.fill(left, top, left + SLOT, top + 1, color.ink());
            g.fill(left, top + 1, left + 1, top + SLOT - 1, color.ink());
            g.fill(left + SLOT - 1, top + 1, left + SLOT, top + SLOT, color.rim());
            g.fill(left, top + SLOT - 1, left + SLOT, top + SLOT, color.rim());
            if (!icon.isEmpty()) g.item(icon, left + 1, top + 1);
            if (hover) {
                var lines = new ArrayList<Component>();
                var name = icon.isEmpty() ? Component.literal(entry.name()) : icon.getHoverName();
                lines.add(name.copy().withColor(color.light() & 0xFFFFFF));
                lines.add(Component.literal(entry.quantity() > 0 ? displayedTier + " · " + number(GuideCatalog.reward(displayedTier)) + " G"
                        : "추첨 제외").withColor(color.light() & 0xFFFFFF));
                if (active >= 0) lines.add(Component.literal("현재 내 바운티 #" + (active + 1)).withColor(color.light() & 0xFFFFFF));
                if (editMatch != null && entry.status().equals("후보")) lines.add(Component.literal("클릭해서 편집할 항목 선택"));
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
        g.fill(track, top, track + 4, top + scrollbarHeight(), 0xFFB87D45);
        if (maxScroll() > 0) {
            int thumb = thumbTop();
            g.fill(track, thumb, track + 4, thumb + thumbHeight(), dragging ? tint.ink() : 0xFF552614);
            g.fill(track, thumb, track + 4, thumb + 1, tint.rim());
            if (editMatch == null) g.text(font, (firstRow + 1) + "–" + Math.min(firstRow + rows, totalRows()) + " / " + totalRows() + "줄",
                    x + 13, y + panelHeight - 23, TEXT, false);
        }
        if (entries.isEmpty()) g.text(font, "검색 결과 없음", x + 13, scrollbarY() + 4, TEXT, false);
        if (editMatch != null) {
            var selected = tierSelection == null ? null : GuideCatalog.base(tierSelection);
            String label = selected == null ? "수정할 후보 클릭" : icon(selected).getHoverName().getString() + " · " + draft.size() + "개 변경";
            g.text(font, BountyHud.fit(font, label, panelWidth - 130), x + 13, y + panelHeight - 23, TEXT, false);
        }
        super.extractRenderState(g);
    }

    private static String number(int value) { return String.format(Locale.ROOT, "%,d", value); }

    @Override public boolean mouseScrolled(double x, double y, double horizontal, double vertical) {
        if (vertical != 0) { scrollTo(firstRow - (int) Math.copySign(Math.max(1, Math.round(Math.abs(vertical))), vertical)); return true; }
        return super.mouseScrolled(x, y, horizontal, vertical);
    }
    @Override public boolean mouseClicked(MouseButtonEvent e, boolean doubleClick) {
        if (e.isLeftMouse()) {
            int gx = (int) e.x() - panelLeft - 12, gy = (int) e.y() - scrollbarY();
            if (gx >= 0 && gy >= 0 && gx / CELL < columns && gy / CELL < rows && gx % CELL < SLOT && gy % CELL < SLOT) {
                int index = (firstRow + gy / CELL) * columns + gx / CELL;
                if (index < entries.size()) {
                    var entry = entries.get(index);
                    setFocused(null);
                    if (editMatch != null) {
                        if (entry.status().equals("후보")) tierSelection = entry.id();
                    } else {
                        var board = BountyClient.snapshot();
                        int slot = board == null ? -1 : board.indexOf(entry.id());
                        if (slot >= 0) selectedShopSlot = slot;
                    }
                    return true;
                }
            }
        }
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
        if (search != null && search.isFocused() && e.key() != InputConstants.KEY_ESCAPE)
            return super.keyPressed(e);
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
