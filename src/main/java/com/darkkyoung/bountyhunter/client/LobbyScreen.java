package com.darkkyoung.bountyhunter.client;

import com.darkkyoung.bountyhunter.fabric.BountyPackets;
import com.darkkyoung.bountyhunter.core.FullReview;
import com.darkkyoung.bountyhunter.core.MatchRules;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

/** Compact non-pausing frontier lobby. All state mutations use existing server-checked commands. */
public final class LobbyScreen extends Screen {
    private static final int GOLD=0xFFFFDC84, PAPER=0xFFFFECD0;
    private final BountyPackets.Lobby data;
    private int page,left,top,w,h,teamPage;
    int teamPage(){return teamPage;}
    LobbyScreen retainPage(int previous){teamPage=Math.min(previous,Math.max(0,(data.members().size()-1)/4));return this;}
    private EditBox time;
    public LobbyScreen(BountyPackets.Lobby data) {
        super(Component.literal("바운티 헌터"));
        this.data=data;page=data.page();
    }
    private void send(String sub) { if(minecraft.player!=null)minecraft.player.connection.sendCommand("bountyhunter "+sub); }
    private void button(String label,int x,int y,int width,boolean selected,Runnable action) {
        addRenderableWidget(new FrontierButton(font,label,left+x,top+y,width,17,selected,action));
    }
    private void go(int p){page=p; rebuildWidgets();}
    @Override protected void init(){
        w=Math.min(306,width-10);h=page==0?112:page==1?164:page==3?162:190;
        left=(width-w)/2;top=Math.max(3,(height-h)/2);
        button("×",w-24,6,17,false,this::onClose);
        if(page==0){
            button("시작하기",w/2-61,66,122,true,()->go(1));
            button("닫기",w/2-61,86,122,false,this::onClose);
        }else if(page==1){
            button("뒤로",12,h-24,56,false,()->go(0));
            button("모드 설정",w-98,h-24,86,true,()->send("setup"));
        }else if(page==3){
            button("랜덤 재배정",12,29,100,true,()->send("config reroll 0"));
            int end=Math.min(data.members().size(),teamPage*4+4);
            for(int i=teamPage*4;i<end;i++){
                var member=data.members().get(i);
                int row=52+(i%4)*18;
                int bw=Math.min(37,(w/2-8)/Math.max(1,data.teams()));
                for(int t=0;t<data.teams();t++){
                    final int team=t;
                    button(MatchRules.teamName(t),w-12-data.teams()*bw+t*bw,row,bw-1,member.team()==t,
                            ()->send("config assign "+member.id()+" "+team));
                }
            }
            button("‹",12,127,24,false,()->{teamPage=Math.max(0,teamPage-1);rebuildWidgets();});
            button("›",39,127,24,false,()->{teamPage=Math.min(Math.max(0,(data.members().size()-1)/4),teamPage+1);rebuildWidgets();});
            button("설정으로",w-95,137,83,true,()->send("setup"));
        }else{
            button("닉네임 설정",w-97,26,85,false,()->send("nickname open"));
            if(data.admin()){
                button("티어 표 수정",w-97,47,85,false,()->send("config tiers 0"));
                int[] mins={0,15,30,60,90,120};int bw=(w-24)/6;
                for(int i=0;i<mins.length;i++){int m=mins[i];button(m==0?"무제한":m+"분",12+i*bw,68,bw-2,data.minutes()==m,()->send("config time "+m));}
                time=new EditBox(font,left+100,top+89,44,16,Component.literal("커스텀 분"));time.setMaxLength(4);time.setValue(Integer.toString(Math.max(1,data.minutes())));
                time.setFilter(v->v.matches("[0-9]{0,4}"));addRenderableWidget(time);
                button("−",76,89,21,false,()->send("config timeadjust -1"));
                button("+",147,89,21,false,()->send("config timeadjust 1"));
                button("적용",171,89,45,false,()->{try{int n=Integer.parseInt(time.getValue());if(n>=1&&n<=1440)send("config time "+n);}catch(NumberFormatException ignored){}});
                int mw=(w-24)/4;
                for(int i=0;i<4;i++){int n=i==0?0:i+1;button(n==0?"개인전":"팀전 "+n+"팀",12+i*mw,110,mw-2,data.teams()==n,()->send("config mode "+n));}
                button(data.resetTime()?"ON":"OFF",w-98,131,40,data.resetTime(),()->send("config resettime "+(!data.resetTime()?"on":"off")));
                button(data.resetInventory()?"ON":"OFF",w-55,131,43,data.resetInventory(),()->send("config resetinventory "+(!data.resetInventory()?"on":"off")));
                if(data.teams()>0)button("팀 배정",w-97,151,85,data.ready(),()->send("config teams 0"));
                button("게임 시작",w/2-48,169,96,true,()->send("matchui start"));
            }
            button("뒤로",12,169,48,false,()->go(1));
        }
    }
    @Override public void extractBackground(GuiGraphicsExtractor g) {} // world remains fully visible outside the panel
    @Override public boolean isPauseScreen(){return false;}
    @Override public void extractRenderState(GuiGraphicsExtractor g){
        g.fill(left,top,left+w,top+h,0xFF4A2418);
        g.fill(left+2,top+2,left+w-2,top+h-2,0xFFD09B50);
        g.fill(left+4,top+4,left+w-4,top+h-4,0xF52D1C15);
        g.fill(left+5,top+5,left+w-5,top+25,0xFF57301F);
        String title=switch(page){case 0->"BOUNTY HUNTER";case 1->"게임 방법";case 3->"팀 배정";default->"모드 설정";};
        g.text(font,Component.literal(title).withStyle(net.minecraft.ChatFormatting.BOLD),left+(w-font.width(title))/2,top+10,GOLD,true);
        if(page==0){
            g.text(font,"황야의 현상금 사냥에 오신 것을 환영합니다.",left+13,top+34,PAPER,false);
            g.text(font,"단서를 따라 목표를 찾고 골드를 모으세요.",left+13,top+48,PAPER,false);
        }else if(page==1){
            String[] lines={"상단 WANTED에 표시되는 3개 목표를 확인하세요.",
                    "목표 아이템 1개를 손에 들고 우클릭하여 제출.",
                    "완료한 목표만 교체되며 티어에 따라 보상 지급.",
                    "B: 도감   N: 상점   ·   구매하면 보유 골드 차감",
                    "종료 시 개인 또는 팀의 보유 골드가 가장 많으면 승리."};
            for(int i=0;i<lines.length;i++)g.text(font,BountyHud.fit(font,lines[i],w-24),left+12,top+31+i*14,PAPER,false);
            int x=left+12, bw=(w-24)/6;
            String[] tiers={"F","E","D","C","B","A"};
            for(int i=0;i<6;i++){
                var tier=TierPalette.of(tiers[i]);
                g.fill(x+i*bw,top+105,x+(i+1)*bw-2,top+133,tier.ink());
                g.text(font,tiers[i],x+i*bw+4,top+108,tier.light(),false);
                g.text(font,Integer.toString(FullReview.singleReward(tiers[i])),x+i*bw+4,top+119,tier.light(),false);
            }
        }else if(page==3){
            int end=Math.min(data.members().size(),teamPage*4+4);
            for(int i=teamPage*4;i<end;i++)g.text(font,BountyHud.fit(font,data.members().get(i).name(),w/2-14),left+12,top+56+(i%4)*18,PAPER,false);
            g.text(font,data.ready()?"배정 완료":"모든 참가자 배정 필요",left+70,top+130,data.ready()?0xFF99E49D:0xFFFFA287,false);
        }else{
            g.text(font,"내 닉네임: "+data.nickname(),left+12,top+30,PAPER,false);
            if(data.admin()){
                g.text(font,"제한 시간 · "+(data.minutes()==0?"무제한":data.minutes()+"분"),left+12,top+51,PAPER,false);
                g.text(font,"커스텀(분)",left+12,top+93,PAPER,false);
                g.text(font,BountyHud.fit(font,"시간 초기화 / 인벤토리 초기화",w-116),left+12,top+135,PAPER,false);
                g.text(font,data.resetInventory()?"주의: 소지품 삭제":"기존 소지품 유지",left+12,top+155,data.resetInventory()?0xFFFFA287:PAPER,false);
            }else{
                g.text(font,"방장이 설정을 완료하면 게임이 시작됩니다.",left+12,top+60,PAPER,false);
                g.text(font,"제한: "+data.minutes()+"분 · "+(data.teams()==0?"개인전":data.teams()+"팀"),left+12,top+77,PAPER,false);
            }
        }
        super.extractRenderState(g);
    }
}
