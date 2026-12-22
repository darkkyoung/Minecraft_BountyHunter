package com.darkkyoung.bountyhunter.client;

import com.darkkyoung.bountyhunter.core.MatchRules;
import com.darkkyoung.bountyhunter.fabric.BountyPackets.Statistics;
import com.darkkyoung.bountyhunter.fabric.BountyPackets.StatRow;
import java.math.BigInteger;
import java.util.Locale;
import java.util.UUID;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.components.PlayerFaceExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Compact western ledger: frozen server results, bounded visible rows, and independent personal report. */
public final class StatisticsScreen extends Screen {
    private static final int GOLD=FrontierPanel.GOLD, PAPER=FrontierPanel.PAPER, MUTED=FrontierPanel.MUTED,
            GREEN=0xFF9BD2A5, RED=0xFFE7A28F, BODY=84, ROW=19;
    private static final Identifier LUCKY=Identifier.fromNamespaceAndPath("bountyhunter","lucky_question");
    private static final String[] TIERS={"F","E","D","C","B","A"};
    private static final String[] SHOP={"나침반","교체","이동","선두 추적","행운 상자"};
    private static final ItemStack COMPASS=new ItemStack(Items.COMPASS), EYE=new ItemStack(Items.ENDER_EYE),
            HUNT=new ItemStack(Items.RECOVERY_COMPASS), INGOT=new ItemStack(Items.GOLD_INGOT);
    private final Statistics data;
    private final String duration;
    private final java.util.List<String> amounts;
    private int w,h,left,top,scroll;
    private boolean personal;
    private FrontierButton up,down;

    StatisticsScreen(Statistics data) {
        super(Component.literal("경기 통계"));this.data=data;
        int sec=data.elapsed();
        duration=String.format(Locale.ROOT,"%02d:%02d:%02d",sec/3600,sec/60%60,sec%60);
        amounts=data.rows().stream().map(r->gold(data.teams().isEmpty()?net(r):BigInteger.valueOf(r.earned()))).toList();
    }
    public Statistics data(){return data;}
    public boolean personalPage(){return personal;}
    public boolean layoutFits(){return left>=0 && top>=0 && left+w<=width && top+h<=height && viewport()>0;}
    private int viewport(){return Math.max(1,h-30-BODY);}
    private int teamHeight(){return data.teams().isEmpty()?0:13+((data.teams().size()+1)/2)*19+3;}
    private int rankHeight(){return teamHeight()+14+data.rows().size()*ROW;}
    private int personalHeight(){var row=self();return row==null?16:133+(row.adminGold()>0?12:0);}
    private int maxScroll(){return Math.max(0,(personal?personalHeight():rankHeight())-viewport());}
    private void setScroll(int value){
        scroll=Math.clamp(value,0,maxScroll());
        if(up!=null)up.active=scroll>0;
        if(down!=null)down.active=scroll<maxScroll();
    }
    private void switchPage(boolean value){personal=value;scroll=0;clearWidgets();init();}
    @Override protected void init() {
        w=Math.min(346,width-12);h=Math.min(254,height-8);
        left=(width-w)/2;top=(height-h)/2;
        button("×",w-28,7,20,19,false,this::onClose);
        int half=(w-28)/2;
        button("최종 순위",12,61,half,19,!personal,()->switchPage(false));
        button("내 기록",16+half,61,w-28-half,19,personal,()->switchPage(true));
        up=button("▲",12,h-24,23,18,false,()->setScroll(scroll-viewport()));
        down=button("▼",39,h-24,23,18,false,()->setScroll(scroll+viewport()));
        button("닫기",w-73,h-24,61,18,true,this::onClose);
        setScroll(scroll);
    }

    private FrontierButton button(String label,int x,int y,int width,int height,boolean brass,Runnable action){
        return addRenderableWidget(new FrontierButton(font,label,left+x,top+y,width,height,brass,action));
    }
    private void txt(GuiGraphicsExtractor g,String text,int x,int y,int max,int color){
        g.text(font,BountyHud.fit(font,text,Math.max(1,max)),left+x,top+y,color,true);
    }
    private void center(GuiGraphicsExtractor g,String text,int x,int y,int span,int color) {
        text=BountyHud.fit(font,text,Math.max(1,span-6));
        g.text(font,text,left+x+(span-font.width(text))/2,top+y,color,true);
    }
    private void right(GuiGraphicsExtractor g,String text,int edge,int y,int max,int color){
        text=BountyHud.fit(font,text,max);
        g.text(font,text,left+edge-font.width(text),top+y,color,true);
    }
    private void inset(GuiGraphicsExtractor g,int x,int y,int width,int height,int fill,int edge){
        FrontierPanel.inset(g,left+x,top+y,width,height,fill,edge);
    }
    private static String gold(BigInteger n){return String.format(Locale.ROOT,"%,d G",n);}
    private static String gold(long n){return gold(BigInteger.valueOf(n));}
    private static BigInteger net(StatRow row){return BigInteger.valueOf(row.earned()).subtract(new BigInteger(row.spent()));}
    private StatRow self(){
        if(minecraft==null || minecraft.player==null)return null;
        var id=minecraft.player.getUUID();
        return data.rows().stream().filter(r->r.id().equals(id)).findFirst().orElse(null);
    }
    private void face(GuiGraphicsExtractor g,UUID id,int x,int y,int size){
        var info=minecraft.getConnection()==null?null:minecraft.getConnection().getPlayerInfo(id);
        var skin=info!=null?info.getSkin():DefaultPlayerSkin.get(id);
        PlayerFaceExtractor.extractRenderState(g,skin,left+x,top+y,size);
    }
    @Override public void extractBackground(GuiGraphicsExtractor g){g.fill(0,0,width,height,0xAA100905);}
    @Override public boolean isPauseScreen(){return false;}
    @Override public boolean mouseScrolled(double x,double y,double horizontal,double vertical){
        if(vertical!=0 && maxScroll()>0){
            setScroll(scroll-(int)Math.copySign(Math.max(1,Math.round(Math.abs(vertical)))*ROW,vertical));return true;
        }
        return super.mouseScrolled(x,y,horizontal,vertical);
    }
    @Override public void extractRenderState(GuiGraphicsExtractor g){
        FrontierPanel.frame(g,left,top,w,h);
        inset(g,8,7,w-16,21,0xFF503020,0xFF845A33);
        g.text(font,Component.literal("경기 통계").withStyle(net.minecraft.ChatFormatting.BOLD),left+14,top+13,GOLD,true);
        inset(g,12,31,w-24,26,0xFF3B2B1C,0xFF8F693C);
        g.item(INGOT,left+17,top+36);
        txt(g,data.winner(),37,35,w-55,GOLD);
        txt(g,"경기 시간  "+duration+(data.complete()?"":"  · 이전 기록 일부 없음"),37,46,w-55,MUTED);

        g.enableScissor(left+10,top+BODY,left+w-10,top+h-30);
        if(personal) renderPersonal(g,BODY-scroll); else renderRanking(g,BODY-scroll);
        g.disableScissor();
        FrontierPanel.divider(g,left+12,top+h-28,w-24);
        if(maxScroll()>0) {
            int track=viewport(),bar=Math.max(9,track*track/(track+maxScroll()));
            int y=top+BODY+(track-bar)*scroll/maxScroll();
            g.fill(left+w-9,top+BODY,left+w-7,top+BODY+track,0xFF4D3626);
            g.fill(left+w-9,y,left+w-7,y+bar,0xFFD9A653);
        }
        txt(g,personal?(maxScroll()>0?"스크롤로 전체 기록":""):"참가자 "+data.rows().size()+"명",70,h-19,w-153,MUTED);
        super.extractRenderState(g);
    }
    private void section(GuiGraphicsExtractor g,String label,int y){
        txt(g,label,13,y,w-26,GOLD);
        FrontierPanel.divider(g,left+12,top+y+10,w-24);
    }
    private void renderRanking(GuiGraphicsExtractor g,int y){
        if(!data.teams().isEmpty()){
            section(g,"팀 순위 · 공용 골드",y);
            int tw=(w-29)/2;
            for(int i=0;i<data.teams().size();i++){
                var team=data.teams().get(i);
                int x=12+(i%2)*(tw+5), ty=y+13+(i/2)*19;
                int tint=TeamColors.accent(team.id());
                inset(g,x,ty,tw,17,TeamColors.fill(team.id()),tint);
                txt(g,team.rank()+"위 "+MatchRules.teamName(team.id()),x+4,ty+4,tw/2,tint);
                right(g,gold(team.score()),x+tw-5,ty+4,tw/2-3,PAPER);
            }
            y+=teamHeight();
        }
        int column=w-112;
        g.fill(left+12,top+y,left+w-12,top+y+12,0xFF503020);
        txt(g,data.teams().isEmpty()?"순위   플레이어":"개인 기여 순위",15,y+2,column-15,MUTED);
        right(g,data.teams().isEmpty()?"보유 골드":"누적 획득",w-16,y+2,100,MUTED);
        y+=14;
        int first=Math.max(0,(BODY-y)/ROW);
        if(y+first*ROW+ROW<=BODY)first++;
        for(int i=first;i<data.rows().size();i++){
            int yy=y+i*ROW;if(yy>=h-30)break;
            var row=data.rows().get(i);
            boolean mine=minecraft.player!=null && row.id().equals(minecraft.player.getUUID());
            int tint=switch(row.rank()){case 1->GOLD;case 2->0xFFE0E6EB;case 3->0xFFE9A67C;default->PAPER;};
            inset(g,12,yy,w-24,ROW-1,mine?0xFF4C3925:(i%2==0?0xFF30231C:0xFF38281E),mine?0xFFA77B40:0xFF58402D);
            if(row.team()>=0)g.fill(left+13,top+yy+1,left+15,top+yy+ROW-2,TeamColors.accent(row.team()));
            txt(g,row.rank()+"위",17,yy+5,31,tint);
            face(g,row.id(),48,yy+3,12);
            txt(g,row.name(),65,yy+5,Math.max(20,column-66),mine?GOLD:PAPER);
            right(g,amounts.get(i),w-17,yy+5,103,tint);
        }
    }
    private void metric(GuiGraphicsExtractor g,String label,String value,int x,int y,int span,int color){
        inset(g,x,y,span,28,0xFF32251C,0xFF765334);
        g.fill(left+x+1,top+y+1,left+x+span-1,top+y+3,color);
        center(g,label,x,y+6,span,MUTED);center(g,value,x,y+17,span,color);
    }
    private void renderPersonal(GuiGraphicsExtractor g,int y){
        var row=self();if(row==null){txt(g,"이번 경기의 참가자가 아닙니다.",13,y+4,w-26,MUTED);return;}
        face(g,row.id(),13,y,12);
        String highest="—";
        for(int i=5;i>=0;i--)if(row.tiers().get(i)>0){highest=TIERS[i];break;}
        txt(g,row.name(),29,y+2,w/2-27,GOLD);
        right(g,row.submissions()+"개 제출 · 최고 "+highest,w-13,y+2,w/2,PAPER);
        int space=w-24, third=(space-8)/3;
        metric(g,"누적 획득",gold(row.earned()),12,y+15,third,GREEN);
        metric(g,"상점 지출",gold(new BigInteger(row.spent())),16+third,y+15,third,RED);
        metric(g,data.teams().isEmpty()?"최종 골드":"개인 순기여",gold(net(row)),20+third*2,y+15,space-8-third*2,GOLD);
        section(g,"티어별 제출",y+48);
        int cell=(space-15)/6, max=row.tiers().stream().mapToInt(Integer::intValue).max().orElse(0);
        for(int i=0;i<6;i++){
            int x=12+i*(cell+3), yy=y+61;
            var palette=TierPalette.of(TIERS[i]);
            inset(g,x,yy,cell,22,0xFF38291F,palette.rim());
            int fill=max==0?0:(int)Math.round((cell-2)*row.tiers().get(i)/(double)max);
            if(fill>0)g.fill(left+x+1,top+yy+19,left+x+1+fill,top+yy+21,palette.rim());
            txt(g,TIERS[i],x+4,yy+5,11,palette.light());
            right(g,String.valueOf(row.tiers().get(i)),x+cell-4,yy+5,Math.max(8,cell-18),PAPER);
        }
        section(g,"상점 이용",y+89);
        int[] usage={row.track(),row.refresh(),row.eye(),row.hunt(),row.lucky()};
        int shopW=(space-12)/5;
        for(int i=0;i<5;i++){
            int x=12+i*(shopW+3),yy=y+102;
            inset(g,x,yy,shopW,29,0xFF30241C,0xFF624730);
            center(g,SHOP[i],x,yy+3,shopW,MUTED);
            int iconX=left+x+4,iconY=top+yy+12;
            switch(i){
                case 0->g.item(COMPASS,iconX,iconY);
                case 1->BountyShopScreen.refreshIcon(g,iconX,iconY);
                case 2->g.item(EYE,iconX,iconY);
                case 3->g.item(HUNT,iconX,iconY);
                case 4->g.blitSprite(GuiPipeline.TEXTURED,LUCKY,iconX,iconY,16,16);
                default->throw new AssertionError();
            }
            right(g,Integer.toString(usage[i]),x+shopW-4,yy+16,Math.max(8,shopW-24),PAPER);
        }
        if(row.adminGold()>0)txt(g,"관리자 지급 포함 "+gold(row.adminGold()),13,y+135,w-26,MUTED);
    }
}
