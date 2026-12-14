package com.darkkyoung.bountyhunter.client;

import com.darkkyoung.bountyhunter.fabric.BountyPackets.TeamRankings;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

final class HudEditorScreen extends Screen {
    private static final int GOLD = 0xFFF1CD76;
    private static final int HANDLE = 11, REMOTE_W = 166, REMOTE_H = 100, COLLAPSED_H = 18;
    private final Screen parent;
    private final TeamRankings teamPreview = BountyClient.teamRankings();
    private HudPreferences.Layout draft = HudPreferences.layout();
    private HudPlacement remote = draft.remote();
    private boolean collapsed, movingRemote;
    private int remoteX, remoteY, remoteStartX, remoteStartY;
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

    private int remoteHeight() { return collapsed ? COLLAPSED_H : REMOTE_H; }
    private void locateRemote() {
        var box = remote.box(width, height, REMOTE_W, remoteHeight());
        remoteX=box.x(); remoteY=box.y();
    }
    HudPlacement.Box remoteBox() { return new HudPlacement.Box(remoteX, remoteY, REMOTE_W, remoteHeight(), 1); }

    @Override protected void init() {
        grabbed = null; movingRemote = false;
        locateRemote();
        button(collapsed ? "펼치기" : "접기", 119, 2, 43, 14, false, () -> {
            collapsed = !collapsed; rebuildWidgets();
        });
        if (collapsed) return;
        targetButton = button(targetLabel(), 5, 21, 156, 16, false, () ->
                select(Target.values()[(target.ordinal()+1)%Target.values().length]));
        for (int i=0;i<3;i++) {
            final double align=i/2.0;
            button(new String[]{"←","↔","→"}[i],5+i*26,40,24,16,false,()->align(true,align));
            button(new String[]{"↑","↕","↓"}[i],83+i*26,40,24,16,false,()->align(false,align));
        }
        button("기본값",5,59,42,16,false,()->set(target.defaultPlacement));
        button("−",49,59,17,16,false,()->resize(-0.05));
        button("+",99,59,17,16,false,()->resize(0.05));
        button(snapping?"스냅":"자유",118,59,43,16,false,()->{snapping=!snapping;rebuildWidgets();});
        button("취소",5,79,46,16,false,this::onClose);
        button("저장",114,79,47,16,true,()->{
            if(HudPreferences.save(new HudPreferences.Layout(draft.bounty(),draft.rankings(),draft.timer(),draft.book(),remote))) onClose();
            else saveError=true;
        });
    }
    private FrontierButton button(String label,int x,int y,int w,int h,boolean brass,Runnable task) {
        return addRenderableWidget(new FrontierButton(font,label,remoteX+x,remoteY+y,w,h,brass,task));
    }

    private void align(boolean horizontal,double value) {
        var p=fullPlacement();
        set(new HudPlacement(horizontal?value:p.horizontal(),horizontal?p.vertical():value,p.scale(),true));
    }
    private HudPlacement fullPlacement() {
        var box=previewBox();
        return placement().full().at(box.x(),box.y(),width,height,target.width,targetHeight());
    }

    @Override public void extractBackground(GuiGraphicsExtractor g) {
        // Keep the actual world behind the editor and don't blur the preview.
        g.fill(0, 0, width, height, 0x44000000);
    }

    private void set(HudPlacement value) {
        draft = switch (target) {
            case BOUNTY -> new HudPreferences.Layout(value, draft.rankings(), draft.timer(), draft.book(), remote);
            case RANK -> new HudPreferences.Layout(draft.bounty(), value, draft.timer(), draft.book(), remote);
            case TIMER -> new HudPreferences.Layout(draft.bounty(), draft.rankings(), value, draft.book(), remote);
            case BOOK -> new HudPreferences.Layout(draft.bounty(), draft.rankings(), draft.timer(), value, remote);
        };
    }
    private HudPlacement placement() {
        return switch (target) { case BOUNTY -> draft.bounty(); case RANK -> draft.rankings();
            case TIMER -> draft.timer(); case BOOK -> draft.book(); };
    }
    private void resize(double amount) {
        var p = fullPlacement();
        var box = previewBox();
        set(new HudPlacement(p.horizontal(), p.vertical(), p.scale() + amount, true)
                .at(box.x(), box.y(), width, height, target.width, targetHeight()));
    }
    private int targetHeight() { return target == Target.RANK ? RankHud.height(teamPreview) : target.height; }
    private String targetLabel() { return "대상: " + switch (target) {
        case BOUNTY -> "현상금"; case RANK -> "순위표"; case TIMER -> "타이머"; case BOOK -> "단축키";
    }; }
    private void select(Target value) {
        target = value;
        if(targetButton != null && !collapsed) targetButton.setMessage(Component.literal(targetLabel()));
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
            int bottom = height - 1;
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
        g.nextStratum();
        int x=remoteX,y=remoteY;
        g.fill(x,y,x+REMOTE_W,y+remoteHeight(),0xFFBA8745);
        g.fill(x+1,y+1,x+REMOTE_W-1,y+remoteHeight()-1,0xF0241912);
        g.fill(x+2,y+2,x+REMOTE_W-2,y+17,0xFF573321);
        g.text(font,"UI 편집 리모컨",x+5,y+5,GOLD,true);
        if(!collapsed) {
            g.text(font,Math.round(box.scale()*100)+"%",x+69,y+63,0xFFF4F1E8,true);
            g.text(font,saveError?"저장 실패":"Alt 자유 이동",x+55,y+83,GOLD,false);
        }
        super.extractRenderState(g);
    }

    @Override public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (event.isLeftMouse()) {
            if (remoteBox().contains(event.x(),event.y())) {
                if(super.mouseClicked(event,doubleClick)) return true;
                if(event.y()<remoteY+18) {
                    movingRemote=true; remoteStartX=remoteX;remoteStartY=remoteY;
                    pointerX=event.x();pointerY=event.y();
                }
                return true;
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
        if (movingRemote && event.isLeftMouse()) {
            int oldX=remoteX,oldY=remoteY;
            remote=remote.at(remoteStartX+event.x()-pointerX,remoteStartY+event.y()-pointerY,
                    width,height,REMOTE_W,remoteHeight());
            locateRemote();
            for(var widget:children()) if(widget instanceof Button b) {
                b.setX(b.getX()+remoteX-oldX); b.setY(b.getY()+remoteY-oldY);
            }
            return true;
        }
        if (grabbed == null || !event.isLeftMouse()) return super.mouseDragged(event, dx, dy);
        double movedX = event.x() - pointerX, movedY = event.y() - pointerY;
        if (resizing) {
            // Project the gesture onto the aspect-ratio diagonal. Anchor the
            // upper-left in the editor until a viewport edge limits it.
            int baseHeight = targetHeight();
            double change = (movedX * target.width + movedY * baseHeight)
                    / (target.width * target.width + baseHeight * baseHeight);
            set(new HudPlacement(0, 0, grabbed.scale() + change, true).at(grabbed.x(), grabbed.y(), width, height,
                    target.width, baseHeight));
        } else {
            var p = placement().full();
            set(snapping && !event.hasAltDown()
                    ? p.snappedAt(grabbed.x() + movedX, grabbed.y() + movedY, width, height, target.width, targetHeight())
                    : p.at(grabbed.x() + movedX, grabbed.y() + movedY, width, height, target.width, targetHeight()));
        }
        return true;
    }

    @Override public boolean mouseReleased(MouseButtonEvent event) {
        if (movingRemote && event.isLeftMouse()) { movingRemote=false; return true; }
        if (grabbed != null && event.isLeftMouse()) { grabbed = null; return true; }
        return super.mouseReleased(event);
    }

    boolean fromLobby() { return parent instanceof LobbyScreen; }

    @Override public void onClose() { minecraft.gui.setScreen(parent); }
    @Override public boolean isPauseScreen() { return false; }
}
