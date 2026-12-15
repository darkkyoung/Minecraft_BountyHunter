package com.darkkyoung.bountyhunter.client;

import com.darkkyoung.bountyhunter.core.LuckyDraw;
import com.darkkyoung.bountyhunter.fabric.BountyPackets;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ItemStack;

/** Client-only animation; the server supplies the winning cell and delivers independently. */
final class LuckyRouletteScreen extends Screen {
    private final BountyPackets.LuckyStart roll;
    private final java.util.List<ItemStack> icons;
    private final int[] edges;
    private final long start=System.nanoTime();
    private int lastCell=-1, left, top, panel, revealedTicks;
    private Boolean dropped;
    private FrontierButton back;
    LuckyRouletteScreen(BountyPackets.LuckyStart roll) {
        super(Component.literal("행운 상자"));
        this.roll=roll;
        icons=roll.strip().stream().map(id->new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.parse(id)))).toList();
        edges=roll.strip().stream().mapToInt(id->{
            var entry=GuideCatalog.base(id);
            return entry==null?0xFF88613D:TierPalette.of(entry.tier()).rim();
        }).toArray();
    }
    @Override protected void init() {
        panel=Math.min(306,width-12);left=(width-panel)/2;top=(height-150)/2;
        back = null;
        if (complete()) showBackButton();
    }
    private void showBackButton() {
        if (back == null) {
            back = addRenderableWidget(new FrontierButton(font, "상점으로",
                    left + (panel - 82) / 2, top + 119, 82, 20, true, this::onClose));
        }
    }
    private double position() {
        return RouletteMotion.position(System.nanoTime()-start,LuckyDraw.SPIN_TICKS*50_000_000L,LuckyDraw.WIN_INDEX);
    }
    boolean resultReady(){return complete();}
    private boolean complete(){return dropped!=null && position()>=LuckyDraw.WIN_INDEX;}
    void delivered(BountyPackets.LuckyDone packet) { if(roll.match().equals(packet.match())) dropped=packet.dropped(); }
    @Override public void tick() {
        int cell=(int)Math.round(position());
        if(cell!=lastCell && cell<LuckyDraw.WIN_INDEX && minecraft.player!=null)
            minecraft.player.playSound(SoundEvents.UI_BUTTON_CLICK.value(),0.45f,0.9f+cell*0.006f);
        lastCell=cell;
        if(complete()) {
            if(revealedTicks++==0 && minecraft.player!=null)
                minecraft.player.playSound(roll.tier().equals("X")?SoundEvents.VILLAGER_NO:SoundEvents.EXPERIENCE_ORB_PICKUP,0.9f,1.15f);
            showBackButton();
        }
    }
    @Override public void extractBackground(GuiGraphicsExtractor g){g.fill(0,0,width,height,0x99100905);}
    private void center(GuiGraphicsExtractor g,String text,int y,int color) {
        text=BountyHud.fit(font,text,panel-12);g.text(font,text,left+(panel-font.width(text))/2,top+y,color,true);
    }
    @Override public void extractRenderState(GuiGraphicsExtractor g) {
        g.fill(left,top,left+panel,top+150,0xFF4A2418);
        g.fill(left+2,top+2,left+panel-2,top+148,0xFFBA8745);
        g.fill(left+4,top+4,left+panel-4,top+146,0xFF211710);
        center(g,"행운 상자",12,0xFFFFD478);
        center(g,"−10 G  ·  아이템 1개",26,0xFFD5B999);
        int mid=left+panel/2, y=top+45, cellWidth=38;
        g.fill(left+7,y-5,left+panel-7,y+44,0xFF8B5B30);
        g.fill(left+8,y-4,left+panel-8,y+43,0xFF100C08);
        double pos=position();
        // The strip continues beyond both edges; partial cells are clipped, not discarded.
        g.enableScissor(left+10,y-2,left+panel-10,y+41);
        for(int i=RouletteMotion.first(pos,panel,cellWidth);i<=RouletteMotion.last(pos,panel,cellWidth);i++) {
            int x=RouletteMotion.x(mid,cellWidth,i,pos);
            int index=Math.floorMod(i,icons.size());
            var icon=icons.get(index);
            if(x+cellWidth<=left+10 || x>=left+panel-10) continue;
            int edge=edges[index];
            if(i==LuckyDraw.WIN_INDEX && complete())edge=TierPalette.of(roll.tier()).light();
            g.fill(x+1,y,x+cellWidth-1,y+39,0xFF88613D);
            g.fill(x+2,y+1,x+cellWidth-2,y+38,0xFF38281F);
            g.fill(x+3,y+2,x+cellWidth-3,y+4,edge);
            for(int j=0;j<3;j++){
                int hole=x+5+j*10;
                g.fill(hole,y+5,hole+5,y+7,0xFF1A100D);
                g.fill(hole,y+32,hole+5,y+34,0xFF1A100D);
            }
            g.item(icon,x+(cellWidth-16)/2,y+11);
        }
        g.disableScissor();
        int rim=complete()?TierPalette.of(roll.tier()).light():0xFFFFD478;
        g.fill(mid-19,y-2,mid+19,y,rim);g.fill(mid-19,y+39,mid+19,y+41,rim);
        g.fill(mid-19,y-2,mid-17,y+41,rim);g.fill(mid+17,y-2,mid+19,y+41,rim);
        for(int i=0;i<5;i++){
            g.fill(mid-5+i,y-9+i,mid+6-i,y-8+i,rim);
            g.fill(mid-5+i,y+46-i,mid+6-i,y+47-i,rim);
        }
        if(complete()) {
            var icon=icons.get(LuckyDraw.WIN_INDEX);
            String name=roll.name().isBlank()?icon.getHoverName().getString():roll.name();
            center(g,(roll.tier().equals("X")?"꽝 · ":roll.tier()+" 티어 · ")+name,93,rim);
            center(g,Boolean.TRUE.equals(dropped)?"인벤토리 가득 참 · 아이템 투척":"인벤토리에 1개 지급 완료",106,0xFFF6EEDB);
        } else center(g,pos>=LuckyDraw.WIN_INDEX?"아이템 지급 확인 중…":"룰렛 회전 중…",101,0xFFEFD19B);
        super.extractRenderState(g);
    }
    @Override public boolean shouldCloseOnEsc(){return complete();}
    @Override public void onClose(){
        if(!complete())return;
        var snapshot=BountyClient.snapshot();
        minecraft.gui.setScreen(snapshot!=null && BountyClient.wallet()!=null?new BountyShopScreen(null,0):null);
    }
    @Override public boolean isPauseScreen(){return false;}
}
