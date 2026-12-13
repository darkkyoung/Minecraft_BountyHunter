package com.darkkyoung.bountyhunter.client;

import com.darkkyoung.bountyhunter.core.SessionBoards;
import com.darkkyoung.bountyhunter.fabric.BountyPackets;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

final class BountyShopScreen extends Screen {
    private static final int WIDTH = 224, HEIGHT = 154, INK = 0xFF30251B;
    private final Screen parent;
    private final BountyPackets.Snapshot board = BountyClient.snapshot();
    private final Button[] slots = new Button[3];
    private int selected, left, top;
    private Button track, refresh;
    private boolean confirmingRefresh;

    BountyShopScreen(Screen parent, int selected) {
        super(Component.literal("소비 기능"));
        this.parent = parent;
        this.selected = Math.clamp(selected, 0, 2);
    }

    @Override protected void init() {
        left = (width - WIDTH) / 2;
        top = (height - HEIGHT) / 2;
        for (int i = 0; i < slots.length; i++) {
            final int index = i;
            slots[i] = button("", left + 8, top + 42 + i * 19, WIDTH - 16, () -> { selected = index; update(); });
        }
        refresh = button("새로고침 · 50 G", left + 8, top + 102, 99, () -> {
            if (!confirmingRefresh) { confirmingRefresh = true; update(); return; }
            if (BountyClient.purchase(BountyPackets.PurchaseRequest.REFRESH, 0)) onClose();
        });
        track = button("방향 추적 · 100 G", left + 111, top + 102, 105, () -> {
            if (board != null && BountyClient.purchase(selected, board.slots().get(selected).generation()))
                minecraft.gui.setScreen(null);
        });
        button("닫기", left + 166, top + 128, 50, this::onClose);
        update();
    }

    private Button button(String label, int x, int y, int w, Runnable onClick) {
        return addRenderableWidget(Button.builder(Component.literal(label), b -> onClick.run()).bounds(x, y, w, 17).build());
    }

    private void update() {
        boolean current = board != null && BountyClient.snapshot() != null
                && board.matchId().equals(BountyClient.snapshot().matchId())
                && board.slots().equals(BountyClient.snapshot().slots());
        for (int i = 0; i < slots.length; i++) {
            String name = "목표 없음";
            if (board != null) {
                var view = board.slots().get(i);
                var item = BuiltInRegistries.ITEM.getValue(Identifier.parse(view.itemId()));
                name = view.koreanName().isBlank() ? new ItemStack(item).getHoverName().getString() : view.koreanName();
            }
            slots[i].setMessage(Component.literal((selected == i ? "▶ " : "") + (i + 1) + ". " + BountyHud.fit(font, name, 168)));
            slots[i].active = current;
        }
        refresh.setMessage(Component.literal(confirmingRefresh ? "50 G 차감 확인" : "새로고침 · 50 G"));
        refresh.active = current && BountyClient.canPurchase(SessionBoards.REFRESH_PRICE);
        track.active = current && BountyClient.canPurchase(SessionBoards.TRACK_PRICE);
    }

    Button targetButton(int number) { return slots[number]; }

    @Override public void tick() { update(); }
    @Override public void extractBackground(GuiGraphicsExtractor g) { g.fill(0, 0, width, height, 0xA0000000); }
    @Override public void extractRenderState(GuiGraphicsExtractor g) {
        InventoryFrame.panel(g, left, top, WIDTH, HEIGHT, InventoryFrame.Palette.INVENTORY);
        g.text(font, "바운티 소비 기능", left + 8, top + 6, INK, false);
        g.text(font, BountyClient.balanceLabel(), left + 8, top + 18, INK, false);
        g.text(font, "추적은 현재 차원 주변 96블록 · 없으면 꽝", left + 8, top + 30, INK, false);
        g.text(font, confirmingRefresh ? "내 바운티 3개를 교체합니다." : "탐색 성공 시 나침반 15초", left + 8, top + 133, INK, false);
        super.extractRenderState(g);
    }
    @Override public void onClose() { minecraft.gui.setScreen(parent); }
    @Override public boolean isPauseScreen() { return false; }
}
