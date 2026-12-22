package com.darkkyoung.bountyhunter.client;

import com.darkkyoung.bountyhunter.core.LuckyDraw;
import com.darkkyoung.bountyhunter.fabric.BountyPackets;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ItemStack;

/** Client-only animation; the server supplies the winning cell and delivers independently. */
final class LuckyRouletteScreen extends Screen {
    private static final Identifier LUCKY=Identifier.fromNamespaceAndPath("bountyhunter","lucky_question");
    private static final int HEIGHT=124;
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
        panel=Math.min(306,width-12);left=(width-panel)/2;top=(height-HEIGHT)/2;
        back = null;
        if (complete()) showBackButton();
    }
    private void showBackButton() {
        if (back == null) {
            back = addRenderableWidget(new FrontierButton(font, "상점으로",
                    left + (panel - 82) / 2, top + 98, 82, 19, true, this::onClose));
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
        FrontierPanel.frame(g,left,top,panel,HEIGHT);
        FrontierPanel.inset(g,left+8,top+8,panel-16,23,0xFF503020,0xFF865B35);
        g.blitSprite(GuiPipeline.TEXTURED,LUCKY,left+13,top+12,15,15);
        g.text(font,Component.literal("행운 상자").withStyle(net.minecraft.ChatFormatting.BOLD),
                left+34,top+16,FrontierPanel.GOLD,true);
        int pill=left+panel-72;
        FrontierPanel.inset(g,pill,top+12,59,15,0xFF2D2017,0xFF795332);
        String cost="−10 G";
        g.text(font,cost,pill+(59-font.width(cost))/2,top+15,0xFFFFC08A,true);

        boolean won=complete();
        int rim=won?TierPalette.of(roll.tier()).light():FrontierPanel.GOLD;
        if(won) {
            var icon=icons.get(LuckyDraw.WIN_INDEX);
            String name=roll.name().isBlank()?icon.getHoverName().getString():roll.name();
            String result=(roll.tier().equals("X")?"꽝 · ":roll.tier()+" 티어 · ")+name;
            if(Boolean.TRUE.equals(dropped)) result+=" · 바닥 지급";
            center(g,result,35,rim);
        } else {
            // Gold indicator is both the reel's selection marker and its only spin status.
            g.fill(left+panel/2-18,top+39,left+panel/2-10,top+40,0xFF6D482D);
            g.fill(left+panel/2+10,top+39,left+panel/2+18,top+40,0xFF6D482D);
        }
        int mid=left+panel/2, y=top+48, cellWidth=38;
        double pos=position();
        FrontierPanel.inset(g,left+8,y-5,panel-16,49,0xFF110E0C,0xFF99713F);
        g.fill(left+10,y-4,left+panel-10,y-3,0xFF38271A);
        // The strip continues beyond both edges; partial cells are clipped, not discarded.
        g.enableScissor(left+10,y-2,left+panel-10,y+41);
        for(int i=RouletteMotion.first(pos,panel,cellWidth);i<=RouletteMotion.last(pos,panel,cellWidth);i++) {
            int x=RouletteMotion.x(mid,cellWidth,i,pos);
            int index=Math.floorMod(i,icons.size());
            var icon=icons.get(index);
            if(x+cellWidth<=left+10 || x>=left+panel-10) continue;
            int edge=edges[index];
            boolean selected=i==LuckyDraw.WIN_INDEX && won;
            if(selected)edge=rim;
            g.fill(x+1,y,x+cellWidth-1,y+39,selected?rim:0xFF7D5939);
            g.fill(x+2,y+1,x+cellWidth-2,y+38,selected?0xFF63492D:0xFF32251D);
            g.fill(x+3,y+2,x+cellWidth-3,y+4,edge);
            g.fill(x+4,y+8,x+cellWidth-4,y+31,0xFF241A15);
            g.fill(x+5,y+9,x+cellWidth-5,y+30,selected?0xFF52412C:0xFF3E3025);
            for(int j=0;j<3;j++){
                int hole=x+5+j*10;
                g.fill(hole,y+5,hole+5,y+7,0xFF170F0C);
                g.fill(hole,y+32,hole+5,y+34,0xFF170F0C);
            }
            g.item(icon,x+(cellWidth-16)/2,y+12);
        }
        g.disableScissor();
        // Fade reel edges using narrow rectangular bands, leaving the central result crisp.
        for(int i=0;i<5;i++){
            int shadow=(0xA0-i*32)<<24 | 0x100B08;
            g.fill(left+10+i*2,y-1,left+12+i*2,y+40,shadow);
            g.fill(left+panel-12-i*2,y-1,left+panel-10-i*2,y+40,shadow);
        }
        // Fixed brass selection aperture and little top/bottom chevrons.
        g.fill(mid-20,y-3,mid+20,y,rim);g.fill(mid-20,y+39,mid+20,y+42,rim);
        g.fill(mid-20,y-3,mid-17,y+42,rim);g.fill(mid+17,y-3,mid+20,y+42,rim);
        for(int i=0;i<5;i++){
            if(!won) g.fill(mid-5+i,y-9+i,mid+6-i,y-8+i,rim);
            g.fill(mid-5+i,y+46-i,mid+6-i,y+47-i,rim);
        }
        if(!won) {
            // No text under the reel; a restrained determinate track follows its motion.
            int xx=left+panel/2-47, span=94;
            g.fill(xx,top+107,xx+span,top+110,0xFF5C412C);
            int filled=(int)Math.round(Math.max(0,Math.min(1,pos/LuckyDraw.WIN_INDEX))*span);
            if(filled>0)g.fill(xx,top+107,xx+filled,top+110,FrontierPanel.GOLD);
        }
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
