package com.darkkyoung.bountyhunter.client;

import com.darkkyoung.bountyhunter.core.MatchRules;
import com.darkkyoung.bountyhunter.fabric.BountyPackets.Statistics;
import com.darkkyoung.bountyhunter.fabric.BountyPackets.StatRow;
import java.math.BigInteger;
import java.util.Locale;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Final western-style match report, opened only from the explicit chat command. */
public final class StatisticsScreen extends Screen {
    private static final int GOLD=0xFFFFD478, PAPER=0xFFF4E5C8, MUTED=0xFFCFB99C;
    private final Statistics data;
    private int w,h,left,top,page,rowsPerPage;
    private boolean personal;
    StatisticsScreen(Statistics data) { super(Component.literal("경기 통계"));this.data=data; }
    public Statistics data(){return data;}
    private void rebuild(){clearWidgets();init();}
    private int pages(){return Math.max(1,(data.rows().size()+rowsPerPage-1)/rowsPerPage);}
    @Override protected void init() {
        w=Math.min(326,width-12); h=Math.min(222,height-8);
        left=(width-w)/2;top=(height-h)/2;
        int teamHeight=data.teams().isEmpty()?0:23+data.teams().size()*11;
        rowsPerPage=Math.max(1,(h-29-73-teamHeight)/14);
        page=Math.min(page,pages()-1);
        button("×",w-25,6,18,false,this::onClose);
        button("최종 순위",12,49,82,!personal,()->{personal=false;rebuild();});
        button("내 기록",98,49,82,personal,()->{personal=true;rebuild();});
        if(!personal) {
            button("‹",12,h-25,25,false,()->{page--;rebuild();}).active=page>0;
            button("›",41,h-25,25,false,()->{page++;rebuild();}).active=page+1<pages();
        }
        button("닫기",w-73,h-25,61,true,this::onClose);
    }
    private FrontierButton button(String text,int x,int y,int width,boolean selected,Runnable action){
        return addRenderableWidget(new FrontierButton(font,text,left+x,top+y,width,18,selected,action));
    }
    private void line(GuiGraphicsExtractor g,String text,int x,int y,int color){
        g.text(font,BountyHud.fit(font,text,w-x-10),left+x,top+y,color,true);
    }
    private void right(GuiGraphicsExtractor g,String text,int y,int color){
        text=BountyHud.fit(font,text,Math.max(32,w/2-12));
        g.text(font,text,left+w-12-font.width(text),top+y,color,true);
    }
    private static String gold(BigInteger n){return String.format(Locale.ROOT,"%,d G",n);}
    private static String gold(long n){return gold(BigInteger.valueOf(n));}
    private StatRow self(){
        if(minecraft.player==null)return null;
        var id=minecraft.player.getUUID();
        return data.rows().stream().filter(r->r.id().equals(id)).findFirst().orElse(null);
    }
    @Override public void extractBackground(GuiGraphicsExtractor g){g.fill(0,0,width,height,0xAA100905);}
    @Override public boolean isPauseScreen(){return false;}
    @Override public void extractRenderState(GuiGraphicsExtractor g){
        g.fill(left,top,left+w,top+h,0xFF4A2418);
        g.fill(left+2,top+2,left+w-2,top+h-2,0xFFD09B50);
        g.fill(left+4,top+4,left+w-4,top+h-4,0xFF211710);
        g.fill(left+5,top+5,left+w-5,top+25,0xFF57301F);
        line(g,"경기 통계",12,11,GOLD);
        line(g,data.winner(),12,28,GOLD);
        int sec=data.elapsed();
        line(g,String.format(Locale.ROOT,"%02d:%02d:%02d",sec/3600,sec/60%60,sec%60)
                +(data.complete()?"":" · 이전 경기 기록 일부 없음"),12,39,MUTED);
        if(personal) renderPersonal(g); else renderRanking(g);
        super.extractRenderState(g);
    }
    private void renderRanking(GuiGraphicsExtractor g){
        int y=73;
        if(!data.teams().isEmpty()){
            line(g,"팀 순위 · 공용 잔액",12,y,GOLD);y+=11;
            for(var team:data.teams()){
                line(g,team.rank()+"위  "+MatchRules.teamName(team.id())+"팀",12,y,TeamColors.accent(team.id()));
                right(g,gold(team.score()),y,PAPER);y+=11;
            }
            line(g,"개인 기여 · 누적 획득액",12,y,MUTED);y+=12;
        }
        int start=page*rowsPerPage;
        for(int i=start;i<Math.min(start+rowsPerPage,data.rows().size());i++){
            var row=data.rows().get(i);
            var net=BigInteger.valueOf(row.earned()).subtract(new BigInteger(row.spent()));
            g.fill(left+9,top+y-2,left+w-9,top+y+11,(i&1)==0?0xFF36271B:0xFF2C2017);
            line(g,row.rank()+"위  "+row.name(),12,y,row.rank()==1?GOLD:PAPER);
            right(g,data.teams().isEmpty()?gold(net):gold(row.earned()),y,GOLD);
            y+=14;
        }
        line(g,(page+1)+" / "+pages(),73,h-20,MUTED);
    }
    private void renderPersonal(GuiGraphicsExtractor g){
        var row=self();if(row==null){line(g,"이번 경기의 참가자가 아닙니다.",12,77,MUTED);return;}
        int y=73;
        String highest="—";
        for(int i=5;i>=0;i--) if(row.tiers().get(i)>0){highest=String.valueOf((char)('F'-i));break;}
        line(g,row.name()+" · "+row.submissions()+"개 제출 · 최고 "+highest,12,y,GOLD);
        y+=14;
        line(g,"누적 획득",12,y,PAPER);right(g,gold(row.earned()),y,GOLD);y+=13;
        line(g,"상점 지출",12,y,PAPER);right(g,gold(new BigInteger(row.spent())),y,GOLD);y+=13;
        line(g,data.teams().isEmpty()?"최종 보유 골드":"개인 순기여",12,y,PAPER);
        right(g,gold(BigInteger.valueOf(row.earned()).subtract(new BigInteger(row.spent()))),y,GOLD);y+=13;
        line(g,"F "+row.tiers().get(0)+"   E "+row.tiers().get(1)+"   D "+row.tiers().get(2)
                +"   C "+row.tiers().get(3)+"   B "+row.tiers().get(4)+"   A "+row.tiers().get(5),12,y,PAPER);y+=13;
        line(g,"나침반 "+row.track()+"  교체 "+row.refresh()+"  이동 "+row.eye(),12,y,PAPER);y+=13;
        line(g,"선두 추적 "+row.hunt()+"  행운 상자 "+row.lucky(),12,y,PAPER);y+=13;
        if(row.adminGold()>0) line(g,"관리자 지급 포함 "+gold(row.adminGold()),12,y,MUTED);
    }
}
