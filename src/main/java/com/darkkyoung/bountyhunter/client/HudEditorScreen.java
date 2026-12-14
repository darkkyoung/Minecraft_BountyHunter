package com.darkkyoung.bountyhunter.client;

import com.darkkyoung.bountyhunter.fabric.BountyPackets.TeamRankings;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

final class HudEditorScreen extends Screen {
    private static final int GOLD = 0xFFF1CD76;
    private static final int HANDLE = 11;
    private final Screen parent;
    private final TeamRankings teamPreview = BountyClient.teamRankings();
    private HudPreferences.Layout draft = HudPreferences.layout();
    private enum Target {
        BOUNTY(HudPlacement.WIDTH, HudPlacement.HEIGHT, HudPlacement.DEFAULT),
        RANK(HudPlacement.RANK_WIDTH, HudPlacement.RANK_HEIGHT, HudPlacement.DEFAULT_RANK),
        TIMER(HudPlacement.TIMER_WIDTH, HudPlacement.TIMER_HEIGHT, HudPlacement.DEFAULT_TIMER),
        BOOK(HudPlacement.SHORTCUT_WIDTH, HudPlacement.BOOK_SIZE, HudPlacement.DEFAULT_BOOK);

        final int width, height;
        final HudPlacement defaultPlacement;
        Target(int width, int height, HudPlacement defaultPlacement) {
            this.width = width; this.height = height; this.defaultPlacement = defaultPlacement;
        }
    }
    private Target target = Target.BOUNTY;
    private Button targetButton;
    private HudPlacement.Box grabbed;
    private double pointerX, pointerY;
    private boolean resizing, saveError, snapping = true;

    HudEditorScreen(Screen parent) {
        super(Component.literal("UI 편집"));
        this.parent = parent;
    }

    @Override protected void init() {
        grabbed = null;
        targetButton = addRenderableWidget(Button.builder(Component.literal(targetLabel()), b ->
                select(Target.values()[(target.ordinal() + 1) % Target.values().length]))
                .bounds(width - 76, height - 69, 68, 16).build());
        button("기본값", 8, 52, () -> set(target.defaultPlacement));
        button("−", 64, 22, () -> resize(-0.05));
        button("+", 89, 22, () -> resize(0.05));
        int gap = Math.max(19, (width - 16) / 8);
        for (int i = 0; i < 3; i++) {
            final double align = i / 2.0;
            addRenderableWidget(Button.builder(Component.literal(new String[]{"←", "↔", "→"}[i]), b -> set(new HudPlacement(align, placement().vertical(), placement().scale()))).bounds(8 + i * gap, height - 50, gap - 2, 18).build());
            addRenderableWidget(Button.builder(Component.literal(new String[]{"↑", "↕", "↓"}[i]), b -> set(new HudPlacement(placement().horizontal(), align, placement().scale()))).bounds(8 + (i + 3) * gap, height - 50, gap - 2, 18).build());
        }
        addRenderableWidget(Button.builder(Component.literal("스냅"), b -> { snapping = !snapping; b.setMessage(Component.literal(snapping ? "스냅" : "자유")); }).bounds(8 + 6 * gap, height - 50, gap * 2 - 2, 18).build());
        button("취소", width - 118, 51, this::onClose);
        button("저장", width - 62, 54, () -> {
            if (HudPreferences.save(draft)) onClose();
            else saveError = true;
        });
        if (target == Target.BOOK) moveToolbar(-(height - 69));
    }

    private void button(String label, int x, int buttonWidth, Runnable task) {
        addRenderableWidget(Button.builder(Component.literal(label), button -> task.run())
                .bounds(x, height - 29, buttonWidth, 20).build());
    }

    @Override public void extractBackground(GuiGraphicsExtractor g) {
        // Keep the actual world behind the editor and don't blur the preview.
        g.fill(0, 0, width, height, 0x44000000);
    }

    private void set(HudPlacement value) {
        draft = switch (target) {
            case BOUNTY -> new HudPreferences.Layout(value, draft.rankings(), draft.timer(), draft.book());
            case RANK -> new HudPreferences.Layout(draft.bounty(), value, draft.timer(), draft.book());
            case TIMER -> new HudPreferences.Layout(draft.bounty(), draft.rankings(), value, draft.book());
            case BOOK -> new HudPreferences.Layout(draft.bounty(), draft.rankings(), draft.timer(), value);
        };
    }
    private HudPlacement placement() {
        return switch (target) { case BOUNTY -> draft.bounty(); case RANK -> draft.rankings();
            case TIMER -> draft.timer(); case BOOK -> draft.book(); };
    }
    private void resize(double amount) {
        var p = placement();
        var box = previewBox();
        set(new HudPlacement(p.horizontal(), p.vertical(), p.scale() + amount)
                .at(box.x(), box.y(), width, placementHeight(), target.width, targetHeight()));
    }
    private int placementHeight() { return target == Target.BOOK ? height + HudPlacement.BOTTOM - 1 : height; }
    private int toolbarTop() { return target == Target.BOOK ? 0 : height - 69; }
    private void moveToolbar(int delta) {
        for (var widget : children()) if (widget instanceof Button b) b.setY(b.getY() + delta);
    }
    private int targetHeight() { return target == Target.RANK ? RankHud.height(teamPreview) : target.height; }
    private String targetLabel() { return "대상: " + switch (target) {
        case BOUNTY -> "현상금"; case RANK -> "순위표"; case TIMER -> "타이머"; case BOOK -> "단축키";
    }; }
    private void select(Target value) {
        int old = toolbarTop();
        target = value;
        moveToolbar(toolbarTop() - old);
        targetButton.setMessage(Component.literal(targetLabel()));
    }

    HudPlacement.Box previewBox() { return switch (target) {
        case BOUNTY -> bountyBox(); case RANK -> rankBox(); case TIMER -> timerBox(); case BOOK -> bookBox();
    }; }
    private HudPlacement.Box bountyBox() { return draft.bounty().box(width, height); }
    HudPlacement.Box rankBox() { return draft.rankings().box(width, height, HudPlacement.RANK_WIDTH, RankHud.height(teamPreview)); }

    private HudPlacement.Box timerBox() { return draft.timer().box(width, height, HudPlacement.TIMER_WIDTH, HudPlacement.TIMER_HEIGHT); }
    private HudPlacement.Box bookBox() { return BountyHud.bookBox(minecraft, draft.book(), width, height, true); }

    @Override public void extractRenderState(GuiGraphicsExtractor g) {
        var box = previewBox();
        if (snapping) {
            int bottom = target == Target.BOOK ? height - 1 : height - HudPlacement.BOTTOM;
            int cx = width / 2, cy = (bottom + HudPlacement.EDGE) / 2;
            g.fill(cx, HudPlacement.EDGE, cx + 1, bottom, 0x99F1CD76);
            g.fill(HudPlacement.EDGE, cy, width - HudPlacement.EDGE, cy + 1, 0x99F1CD76);
        }
        BountyHud.drawPreview(minecraft, g, bountyBox());
        RankHud.draw(minecraft, g, rankBox(), BountyClient.rankings(), teamPreview, true);
        BountyHud.drawShortcut(minecraft, g, bookBox());
        var wallet = BountyClient.wallet();
        BountyHud.drawTimer(minecraft, g, timerBox(), wallet == null || wallet.seconds() < 0 ? 3723 : wallet.seconds());
        g.fill(box.x() - 1, box.y() - 1, box.right() + 1, box.y(), GOLD);
        g.fill(box.x() - 1, box.bottom(), box.right() + 1, box.bottom() + 1, GOLD);
        g.fill(box.right() - HANDLE, box.bottom() - HANDLE, box.right(), box.bottom(), GOLD);
        g.fill(box.right() - 7, box.bottom() - 3, box.right() - 2, box.bottom() - 2, 0xFF68491D);
        g.fill(box.right() - 3, box.bottom() - 7, box.right() - 2, box.bottom() - 2, 0xFF68491D);
        int toolbar = toolbarTop();
        g.fill(0, toolbar + 5, width, toolbar + 69, 0xEE161916);
        String label = saveError ? "저장에 실패했습니다." : "드래그 이동 · Alt 자유 이동";
        g.text(font, label, 8, toolbar + 7, GOLD, true);
        g.text(font, Math.round(box.scale() * 100) + "%", 118, toolbar + 46, 0xFFF4F1E8, true);
        super.extractRenderState(g);
    }

    @Override public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (event.isLeftMouse()) {
            if (event.y() >= toolbarTop() && event.y() < toolbarTop() + 69) {
                if (super.mouseClicked(event, doubleClick)) return true;
                // The book may sit below the normal toolbar; permit direct selection there.
                if (!bookBox().contains(event.x(), event.y())) return false;
            }
            boolean onBounty = bountyBox().contains(event.x(), event.y());
            boolean onRank = rankBox().contains(event.x(), event.y());
            if (!previewBox().contains(event.x(), event.y())) {
                if (onBounty) select(Target.BOUNTY);
                else if (onRank) select(Target.RANK);
                else if (timerBox().contains(event.x(), event.y())) select(Target.TIMER);
                else if (bookBox().contains(event.x(), event.y())) select(Target.BOOK);
            }
            var box = previewBox();
            if (box.contains(event.x(), event.y())) {
                grabbed = box;
                pointerX = event.x();
                pointerY = event.y();
                resizing = event.x() >= box.right() - HANDLE && event.y() >= box.bottom() - HANDLE;
                return true;
            }
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        if (grabbed == null || !event.isLeftMouse()) return super.mouseDragged(event, dx, dy);
        double movedX = event.x() - pointerX, movedY = event.y() - pointerY;
        if (resizing) {
            // Project the gesture onto the aspect-ratio diagonal. Anchor the
            // upper-left in the editor until a viewport edge limits it.
            int baseHeight = targetHeight();
            double change = (movedX * target.width + movedY * baseHeight)
                    / (target.width * target.width + baseHeight * baseHeight);
            set(new HudPlacement(0, 0, grabbed.scale() + change).at(grabbed.x(), grabbed.y(), width, placementHeight(),
                    target.width, baseHeight));
        } else {
            var p = placement();
            set(snapping && !event.hasAltDown()
                    ? p.snappedAt(grabbed.x() + movedX, grabbed.y() + movedY, width, placementHeight(), target.width, targetHeight())
                    : p.at(grabbed.x() + movedX, grabbed.y() + movedY, width, placementHeight(), target.width, targetHeight()));
        }
        return true;
    }

    @Override public boolean mouseReleased(MouseButtonEvent event) {
        if (grabbed != null && event.isLeftMouse()) { grabbed = null; return true; }
        return super.mouseReleased(event);
    }

    boolean fromLobby() { return parent instanceof LobbyScreen; }

    @Override public void onClose() { minecraft.gui.setScreen(parent); }
    @Override public boolean isPauseScreen() { return false; }
}
