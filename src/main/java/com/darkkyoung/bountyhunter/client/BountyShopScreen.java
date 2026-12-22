package com.darkkyoung.bountyhunter.client;

import com.darkkyoung.bountyhunter.fabric.BountyPackets;
import com.darkkyoung.bountyhunter.fabric.BountyPackets.PurchaseRequest;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

final class BountyShopScreen extends Screen {
    private static final Identifier SHOP = Identifier.fromNamespaceAndPath("bountyhunter", "frontier_shop");
    private static final Identifier VOXEL = Identifier.fromNamespaceAndPath("bountyhunter","frontier_shop_voxel");
    private static final Identifier LUCKY = Identifier.fromNamespaceAndPath("bountyhunter", "lucky_question");
    private static final int WIDTH = 306, MAX_HEIGHT = 285, GOLD = 0xFFFFD478;
    private static final int LUCKY_ROW = 3, ICON_X = 23, ICON_Y = 5;
    private record Offer(int id, String name, String detail, ItemStack icon) {}
    private final Offer[] offers = {
        new Offer(PurchaseRequest.TRACK, "나침반", "선택 목표 방향을 10초간 표시", new ItemStack(Items.COMPASS)),
        new Offer(PurchaseRequest.REFRESH, "새로고침", "선택한 바운티 한 칸만 교체", ItemStack.EMPTY),
        new Offer(PurchaseRequest.EYE, "엔더의 눈", "2,000블록 내 안전 지점으로 이동", new ItemStack(Items.ENDER_EYE)),
        new Offer(PurchaseRequest.LUCKY, "행운 상자", "랜덤 아이템 1개 · 꽝은 흙", ItemStack.EMPTY),
        new Offer(PurchaseRequest.HUNT,"추적자의 나침반","선두 방향 30초 · 재사용 60초",new ItemStack(Items.RECOVERY_COMPASS))
    };
    private final Screen parent;
    private final BountyPackets.Snapshot board = BountyClient.snapshot();
    private final FrontierButton[] slots = new FrontierButton[3], buy = new FrontierButton[5];
    private int selected, left, top, panelHeight, header, rowStep, rowHeight, confirm = -1;
    private java.util.UUID pendingLucky, confirmToken;

    BountyShopScreen(Screen parent, int selected) {
        super(Component.literal("상점"));
        this.parent = parent;
        this.selected = Math.clamp(selected, 0, 2);
    }

    @Override protected void init() {
        left = (width - WIDTH) / 2;
        panelHeight = Math.min(MAX_HEIGHT, height - 8);
        boolean compact = panelHeight < 265;
        rowStep = compact ? 23 : 27;
        rowHeight = rowStep - 1;
        header = Math.max(16, panelHeight - (compact ? 173 : 195));
        top = (height - panelHeight) / 2;
        addRenderableWidget(new FrontierButton(font, "×", left + 276, top + 5, 18, 18, false, this::onClose));
        for (int i = 0; i < slots.length; i++) {
            final int index = i;
            var view = board.slots().get(i);
            var icon = new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.parse(view.itemId())));
            String name = view.koreanName().isBlank() ? icon.getHoverName().getString() : view.koreanName();
            slots[i] = addRenderableWidget(new FrontierButton(font, name, left + 16 + 92 * i, top + header + 16, 90, 22,
                    false, () -> { selected = index; confirm = -1; update(); }));
            slots[i].icon = icon;
            slots[i].setTooltip(net.minecraft.client.gui.components.Tooltip.create(Component.literal(name + " ×" + view.quantity())));
        }
        for (int i=0;i<offers.length;i++) {
            final int index=i;
            buy[i] = addRenderableWidget(new FrontierButton(font, "", left + 226, rowY(i) + 3, 62, 19,
                    true, () -> purchase(index)));
        }
        buy[0].setTooltip(net.minecraft.client.gui.components.Tooltip.create(Component.literal("탐색 실패 시에도 표시된 골드 차감")));
        buy[2].setTooltip(net.minecraft.client.gui.components.Tooltip.create(Component.literal("안전한 곳이 없으면 차감하지 않습니다")));
        buy[3].setTooltip(net.minecraft.client.gui.components.Tooltip.create(Component.literal("25% 꽝(흙) · 공간이 없으면 앞으로 투척")));
        buy[4].setTooltip(net.minecraft.client.gui.components.Tooltip.create(Component.literal("선두·동점 선두 및 PvP 금지 경기에서는 구매 불가. 동일 차원의 접속 중 상대만 추적.")));
        update();
    }

    private void purchase(int index) {
        update();
        if (!buy[index].active) return;
        if (confirm != index) { confirm = index; confirmToken = BountyClient.wallet().token(); update(); return; }
        if (BountyClient.purchase(offers[index].id(), selected, board.slots().get(selected).generation())) {
            if (offers[index].id()==PurchaseRequest.LUCKY) {
                pendingLucky=BountyClient.wallet().token();
                confirm=-1;
                update();
            } else minecraft.gui.setScreen(null);
        }
    }

    private void update() {
        var live = BountyClient.snapshot();
        boolean current = live != null && board.matchId().equals(live.matchId()) && board.slots().equals(live.slots());
        var wallet = BountyClient.wallet();
        boolean quoted = wallet != null && board.matchId().equals(wallet.match());
        if (!current || !quoted || (confirm >= 0 && !wallet.token().equals(confirmToken))) confirm = -1;
        for (int i = 0; i < slots.length; i++) {
            slots[i].active = current;
            slots[i].selected = i == selected;
        }
        if(pendingLucky!=null && (BountyClient.wallet()==null || !pendingLucky.equals(BountyClient.wallet().token())))
            pendingLucky=null;
        for(int i=0;i<offers.length;i++) {
            long price = quoted ? wallet.price(offers[i].id()) : 0;
            boolean available=offers[i].id()!=PurchaseRequest.HUNT || (quoted && wallet.huntAvailable());
            buy[i].active = pendingLucky==null && current && quoted && available && BountyClient.canPurchase(price);
            if (!buy[i].active && confirm == i) confirm = -1;
            String label=(quoted?String.format(java.util.Locale.ROOT,"%,d G",price):"— G")
                    +(confirm==i?" 확인":!available?" 잠김":"");
            if(!buy[i].getMessage().getString().equals(label)) buy[i].setMessage(Component.literal(label));
        }
    }

    private int rowY(int i) { return top + header + 41 + i * rowStep; }
    boolean layoutFits() {
        return top >= 0 && top + panelHeight <= height && header + 4 < header + 16
                && slots[0].getY() + slots[0].getHeight() <= rowY(0)
                && rowY(4) + rowHeight + 3 <= top + panelHeight - 10;
    }
    int luckyIconX() { return left + ICON_X; }
    int luckyIconY() { return rowY(LUCKY_ROW) + ICON_Y; }
    Button luckyButton() { return buy[LUCKY_ROW]; }
    Button targetButton(int number) { return slots[number]; }
    @Override public void tick() { update(); }
    @Override public void extractBackground(GuiGraphicsExtractor g) { g.fill(0, 0, width, height, 0xAB100905); }
    @Override public void extractRenderState(GuiGraphicsExtractor g) {
        g.blitSprite(GuiPipeline.TEXTURED, SHOP, left, top, WIDTH, panelHeight);
        // Replace only the illustrated header; retain the original wooden frame and five offers.
        // Crop the panoramic art without changing its aspect ratio as the GUI becomes shorter.
        int bannerWidth=WIDTH-20, bannerHeight=bannerWidth/3;
        if(header>10) {
            g.enableScissor(left+10,top+10,left+WIDTH-10,top+header);
            g.blitSprite(GuiPipeline.TEXTURED,VOXEL,left+10,top+10+(header-10-bannerHeight)/2,bannerWidth,bannerHeight);
            g.disableScissor();
        }
        // A dedicated opaque content region keeps text off the illustration at every GUI scale.
        g.fill(left + 10, top + header, left + WIDTH - 10, top + panelHeight - 10, 0xFF073335);
        g.fill(left + 10, top + header, left + WIDTH - 10, top + header + 1, 0xFFBD9150);
        g.text(font, Component.literal("현상금 상점").withStyle(net.minecraft.ChatFormatting.BOLD), left + 18, top + header + 4, GOLD, true);
        g.text(font, "바운티 선택", left + 86, top + header + 4, 0xFFBBCEC2, false);
        String wallet = BountyHud.fit(font, BountyClient.balanceLabel(), 130);
        g.text(font, wallet, left + WIDTH - 18 - font.width(wallet), top + header + 4, GOLD, true);
        for (int i = 0; i < offers.length; i++) {
            var offer = offers[i];
            int x = left + 17, y = rowY(i);
            g.fill(x, y, left + WIDTH - 17, y + rowHeight, confirm == i ? 0xAA72521F : 0x8B163D39);
            g.fill(x, y, x + 2, y + rowHeight, confirm == i ? GOLD : 0xFF92642C);
            if (offer.id() == PurchaseRequest.LUCKY)
                g.blitSprite(GuiPipeline.TEXTURED, LUCKY, luckyIconX(), luckyIconY(), 16, 16);
            else if (offer.id() == PurchaseRequest.REFRESH) refreshIcon(g, x + 6, y + 5);
            else g.item(offer.icon(), x + 6, y + 5);
            g.text(font, Component.literal(offer.name()).withStyle(net.minecraft.ChatFormatting.BOLD), x + 27, y + 3, GOLD, false);
            g.text(font, offer.detail(), x + 27, y + 12, 0xFFF6EEDB, false);
        }
        super.extractRenderState(g);
    }

    static void refreshIcon(GuiGraphicsExtractor g, int x, int y) {
        for (int i = 0; i < 2; i++) {
            int color = i == 0 ? 0xFFFFDC78 : 0xFF66E4CB;
            for (int row = 0; row < 8; row++) {
                int bits = switch (row) {
                    case 1 -> 0x0FC4; case 2 -> 0x1FEC; case 3 -> 0x381C; case 4 -> 0x603C;
                    case 5 -> 0x607C; case 6, 7 -> 0x6000; default -> 0;
                };
                for (int col = 0; col < 16; col++) if ((bits & (1 << (15 - col))) != 0) {
                    int px = x + (i == 0 ? col : 15 - col), py = y + (i == 0 ? row : 15 - row);
                    g.fill(px, py, px + 1, py + 1, color);
                }
            }
        }
    }
    @Override public boolean keyPressed(net.minecraft.client.input.KeyEvent event) {
        if (BountyClient.shopKey().matches(event) && !event.repeat()) { onClose(); return true; }
        return super.keyPressed(event);
    }
    @Override public void onClose() { minecraft.gui.setScreen(parent); }
    @Override public boolean isPauseScreen() { return false; }
}
