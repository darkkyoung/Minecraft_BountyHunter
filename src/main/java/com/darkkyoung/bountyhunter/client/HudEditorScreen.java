package com.darkkyoung.bountyhunter.client;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

final class HudEditorScreen extends Screen {
    private static final int GOLD = 0xFFF1CD76;
    private static final int HANDLE = 11;
    private final Screen parent;
    private HudPlacement draft = HudPreferences.get();
    private HudPlacement.Box grabbed;
    private double pointerX, pointerY;
    private boolean resizing, saveError, snapping = true;

    HudEditorScreen(Screen parent) {
        super(Component.literal("현상금 HUD 편집"));
        this.parent = parent;
    }

    @Override protected void init() {
        grabbed = null;
        button("기본값", 8, 52, () -> draft = HudPlacement.DEFAULT);
        button("−", 64, 22, () -> draft = draft.resized(draft.scale() - 0.05, width, height));
        button("+", 89, 22, () -> draft = draft.resized(draft.scale() + 0.05, width, height));
        int gap = Math.max(19, (width - 16) / 8);
        for (int i = 0; i < 3; i++) {
            final double align = i / 2.0;
            addRenderableWidget(Button.builder(Component.literal(new String[]{"←", "↔", "→"}[i]), b -> draft = new HudPlacement(align, draft.vertical(), draft.scale())).bounds(8 + i * gap, height - 50, gap - 2, 18).build());
            addRenderableWidget(Button.builder(Component.literal(new String[]{"↑", "↕", "↓"}[i]), b -> draft = new HudPlacement(draft.horizontal(), align, draft.scale())).bounds(8 + (i + 3) * gap, height - 50, gap - 2, 18).build());
        }
        addRenderableWidget(Button.builder(Component.literal("스냅"), b -> { snapping = !snapping; b.setMessage(Component.literal(snapping ? "스냅" : "자유")); }).bounds(8 + 6 * gap, height - 50, gap * 2 - 2, 18).build());
        button("취소", width - 118, 51, this::onClose);
        button("저장", width - 62, 54, () -> {
            if (HudPreferences.save(draft)) onClose();
            else saveError = true;
        });
    }

    private void button(String label, int x, int buttonWidth, Runnable task) {
        addRenderableWidget(Button.builder(Component.literal(label), button -> task.run())
                .bounds(x, height - 29, buttonWidth, 20).build());
    }

    @Override public void extractBackground(GuiGraphicsExtractor g) {
        // Keep the actual world behind the editor and don't blur the preview.
        g.fill(0, 0, width, height, 0x44000000);
    }

    HudPlacement.Box previewBox() { return draft.box(width, height); }

    @Override public void extractRenderState(GuiGraphicsExtractor g) {
        var box = previewBox();
        if (snapping) {
            int cx = width / 2, cy = (height - HudPlacement.BOTTOM + HudPlacement.EDGE) / 2;
            g.fill(cx, HudPlacement.EDGE, cx + 1, height - HudPlacement.BOTTOM, 0x99F1CD76);
            g.fill(HudPlacement.EDGE, cy, width - HudPlacement.EDGE, cy + 1, 0x99F1CD76);
        }
        BountyHud.drawPreview(minecraft, g, box);
        g.fill(box.x() - 1, box.y() - 1, box.right() + 1, box.y(), GOLD);
        g.fill(box.x() - 1, box.bottom(), box.right() + 1, box.bottom() + 1, GOLD);
        g.fill(box.right() - HANDLE, box.bottom() - HANDLE, box.right(), box.bottom(), GOLD);
        g.fill(box.right() - 7, box.bottom() - 3, box.right() - 2, box.bottom() - 2, 0xFF68491D);
        g.fill(box.right() - 3, box.bottom() - 7, box.right() - 2, box.bottom() - 2, 0xFF68491D);
        g.fill(0, height - 64, width, height, 0xEE161916);
        String label = saveError ? "저장에 실패했습니다." : "드래그 이동 · 비율 고정 · Alt 자유 이동";
        g.text(font, label, 8, height - 62, GOLD, true);
        g.text(font, Math.round(box.scale() * 100) + "%", 118, height - 23, 0xFFF4F1E8, true);
        super.extractRenderState(g);
    }

    @Override public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (event.isLeftMouse()) {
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
            double change = (movedX * HudPlacement.WIDTH + movedY * HudPlacement.HEIGHT)
                    / (HudPlacement.WIDTH * HudPlacement.WIDTH + HudPlacement.HEIGHT * HudPlacement.HEIGHT);
            draft = new HudPlacement(0, 0, grabbed.scale() + change).at(grabbed.x(), grabbed.y(), width, height);
        } else {
            draft = snapping && !event.hasAltDown() ? draft.snappedAt(grabbed.x() + movedX, grabbed.y() + movedY, width, height)
                    : draft.at(grabbed.x() + movedX, grabbed.y() + movedY, width, height);
        }
        return true;
    }

    @Override public boolean mouseReleased(MouseButtonEvent event) {
        if (grabbed != null && event.isLeftMouse()) { grabbed = null; return true; }
        return super.mouseReleased(event);
    }

    @Override public void onClose() { minecraft.gui.setScreen(parent); }
    @Override public boolean isPauseScreen() { return false; }
}
