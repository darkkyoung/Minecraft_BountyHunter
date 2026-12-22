package com.darkkyoung.bountyhunter.client;

import com.darkkyoung.bountyhunter.fabric.BountyPackets.Lobby;
import com.darkkyoung.bountyhunter.fabric.BountyPackets.LobbyMember;
import com.darkkyoung.bountyhunter.core.MatchRules;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.PlayerFaceExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

/** Only explicit navigation opens a screen. Roster updates never take focus from another screen. */
public final class LobbyScreen extends Screen {
    private static final int GOLD=0xFFFFDC84, PAPER=0xFFFFECD0, GREEN=0xFF99E49D, ALERT=0xFFFFA287;
    private static final int HOME=0, HELP=1, SETTINGS=2, TEAMS=3, ROOM=Lobby.ROOM;
    private static final Identifier SUNSET=Identifier.fromNamespaceAndPath("bountyhunter","frontier_scene_0");
    private static final Identifier TRADE=Identifier.fromNamespaceAndPath("bountyhunter","frontier_scene_1");
    private Lobby data;
    private int page,left,top,w,h,teamPage;
    private EditBox time;
    private boolean invalidTime;

    public LobbyScreen(Lobby data) {
        super(Component.literal("바운티 헌터"));
        this.data=data;
        page=data.page();
    }
    int teamPage() { return teamPage; }
    LobbyScreen retainPage(int previous) { teamPage=previous; return this; }

    void update(Lobby next) {
        boolean rebuild = page==ROOM || page==TEAMS || data.admin()!=next.admin()
                || data.revision()!=next.revision();
        data=next;
        if (rebuild) rebuildWidgets();
    }

    private void send(String sub) {
        if (minecraft.player!=null) minecraft.player.connection.sendCommand("bountyhunter "+sub);
    }

    private FrontierButton button(String label,int x,int y,int width,boolean selected,Runnable action) {
        return addRenderableWidget(new FrontierButton(font,label,left+x,top+y,width,17,selected,action));
    }

    private void go(int p) { page=p; rebuildWidgets(); }
    private int lastPage() { return Math.max(0,(data.members().size()-1)/4); }
    private LobbyMember me() {
        return data.members().stream().filter(m -> m.id().equals(minecraft.player.getUUID())).findFirst().orElse(null);
    }

    @Override protected void init() {
        if (BountyClient.latestLobby!=null) data=BountyClient.latestLobby;
        if (page==TEAMS && (!data.admin() || data.teams()==0)) page=SETTINGS;
        teamPage=Math.min(teamPage,lastPage());
        w=Math.min(306,width-14);
        h=switch(page) {
            case HOME -> 136;
            case HELP -> 192;
            case TEAMS -> 162;
            case ROOM -> 190;
            default -> data.admin()?219:158;
        };
        left=(width-w)/2;
        top=Math.max(3,(height-h)/2);
        button("×",w-24,6,17,false,this::onClose);
        switch(page) {
            case HOME -> {
                button("시작하기",13,107,104,true,()->go(HELP));
                button("대기방",w-83,107,70,false,()->go(ROOM));
            }
            case HELP -> {
                button("뒤로",12,h-24,56,false,()->go(HOME));
                button(data.admin()?"모드 설정":"개인 설정",w-98,h-24,86,true,()->go(SETTINGS));
            }
            case ROOM -> {
                pagination(133);
                button(data.admin()?"모드 설정":"개인 설정",12,h-26,76,false,()->go(SETTINGS));
                var self=me();
                boolean ready=self!=null && self.confirmed();
                button(ready?"준비 취소":"준비 완료",w/2-40,h-26,80,!ready,
                        ()->send(ready?"unready":"ready "+data.revision())).active=self!=null && self.eligible();
                if (data.admin()) button("게임 시작",w-88,h-26,76,true,()->send("matchui start")).active=data.canStart();
                else button("게임 방법",w-88,h-26,76,false,()->go(HELP));
            }
            case TEAMS -> {
                button("랜덤 재배정",12,29,100,true,()->send("config reroll 0"));
                for(int i=teamPage*4;i<Math.min(data.members().size(),teamPage*4+4);i++) {
                    var member=data.members().get(i);
                    int bw=Math.min(37,(w/2-8)/data.teams());
                    for(int t=0;t<data.teams();t++) {
                        final int team=t;
                        button(MatchRules.teamName(t),w-12-data.teams()*bw+t*bw,52+(i%4)*18,bw-1,member.team()==t,
                                ()->send("config assign "+member.id()+" "+team));
                    }
                }
                pagination(133);
                button("설정으로",w-95,133,83,true,()->go(SETTINGS));
            }
            default -> settings();
        }
    }

    private void pagination(int y) {
        if (lastPage()==0) return;
        button("‹",12,y,21,false,()->{teamPage--; rebuildWidgets();}).active=teamPage>0;
        button("›",72,y,21,false,()->{teamPage++; rebuildWidgets();}).active=teamPage<lastPage();
    }

    private void settings() {
        invalidTime=false;
        int pencilX=36+font.width(displayNickname());
        var pencil=button("닉네임 수정",pencilX,27,18,false,()->send("nickname open"));
        pencil.pencil=true;
        pencil.setTooltip(net.minecraft.client.gui.components.Tooltip.create(Component.literal("닉네임 수정")));
        button("뒤로",12,h-25,54,false,()->go(HELP));
        button("대기방",w-98,h-25,86,true,()->go(ROOM));
        int editWidth=Math.min(69,Math.max(26,w-176));
        button("UI 편집",66+(w-164-editWidth)/2,h-25,editWidth,false,()->minecraft.gui.setScreen(new HudEditorScreen(this)));
        if (!data.admin()) return;
        button("티어 표 수정",w-97,47,85,false,()->send("config tiers 0"));
        int[] mins={0,15,30,60,90,120};
        int bw=(w-24)/6;
        for(int m=0;m<mins.length;m++) {
            int n=mins[m];
            button(n==0?"무제한":n+"분",12+m*bw,68,bw-2,data.minutes()==n,()->send("config time "+n));
        }
        time=new EditBox(font,left+100,top+89,44,16,Component.literal("커스텀 분"));
        time.setMaxLength(4);
        time.setValue(Integer.toString(Math.max(1,data.minutes())));
        addRenderableWidget(time);
        button("−",76,89,21,false,()->send("config timeadjust -1"));
        button("+",147,89,21,false,()->send("config timeadjust 1"));
        button("적용",171,89,42,false,()->{
            invalidTime=true;
            try {
                int n=Integer.parseInt(time.getValue());
                if(n>=1 && n<=1440) { invalidTime=false; send("config time "+n); }
            } catch(NumberFormatException ignored) {}
        });
        int mw=(w-24)/4;
        for(int i=0;i<4;i++) {
            int n=i==0?0:i+1;
            button(n==0?"개인전":"팀전 "+n+"팀",12+i*mw,110,mw-2,data.teams()==n,()->send("config mode "+n));
        }
        button("시간 초기화 "+(data.resetTime()?"ON":"OFF"),12,131,(w-26)/2,data.resetTime(),
                ()->send("config resettime "+(data.resetTime()?"off":"on")));
        button("인벤토리 초기화 "+(data.resetInventory()?"ON":"OFF"),w/2+1,131,(w-26)/2,data.resetInventory(),
                ()->send("config resetinventory "+(data.resetInventory()?"off":"on")));
        if(data.teams()>0) button("팀 배정",w-97,151,85,data.ready(),()->send("config teams 0"));
        int cw=(w-24)/3;
        for(int mode=0;mode<=2;mode++) {
            final int value=mode;
            button(mode==0?"PvP 바닐라":mode==1?"팀킬 금지":"PvP 금지",12+mode*cw,172,cw-2,data.pvp()==mode,()->send("config pvp "+value));
        }
    }

    @Override public void extractBackground(GuiGraphicsExtractor g) {}
    @Override public boolean isPauseScreen(){return false;}

    private void line(GuiGraphicsExtractor g,String text,int x,int y,int color) {
        g.text(font,BountyHud.fit(font,text,w-x-10),left+x,top+y,color,true);
    }
    private String displayNickname() { return BountyHud.fit(font,data.nickname(),w-67); }
    private String mode() { return data.teams()==0?"개인전":"팀전 "+data.teams()+"팀"; }
    private String duration() { return data.minutes()==0?"무제한":data.minutes()+"분"; }
    private String inventory() { return data.resetInventory()?"주의! 시작 시 소지품 삭제":"소지품 유지"; }

    private void scene(GuiGraphicsExtractor g) {
        g.blitSprite(GuiPipeline.TEXTURED,page==HOME?SUNSET:TRADE,left+4,top+4,w-8,100);
        // Blend into the same black as the reading area. Keep the right side of the artwork lit.
        for(int i=0;i<52;i++) {
            int a=(int)(255*Math.pow((i+1)/52.0,1.6));
            g.fill(left+4,top+52+i,left+w-4,top+53+i,a<<24);
        }
        for(int i=0;i<32;i++) {
            int x=left+4+i*6;
            g.fill(x,top+4,x+6,top+104,((32-i)*5)<<24);
        }
        if (page==HOME) {
            var pose=g.pose();
            pose.pushMatrix();
            pose.translate(left+14,top+20);
            pose.scale(1.8f);
            g.text(font,"BOUNTY",0,0,PAPER,true);
            g.text(font,"HUNTER",0,11,GOLD,true);
            pose.popMatrix();
            line(g,"세 가지 현상금, 단 하나의 승부.",14,76,GOLD);
            line(g,"종료할 때 가장 많은 골드를 보유하세요.",14,90,PAPER);
        } else {
            line(g,"게임 방법",13,15,GOLD);
            line(g,"01   수배지의 목표 3개 확인",13,34,PAPER);
            line(g,"02   목표 1개를 들고 우클릭",13,49,PAPER);
            line(g,"03   골드 획득 · 해당 목표 교체",13,64,PAPER);
            line(g,"종료 시 보유 골드 1위가 승리합니다. 팀은 지갑을 공유해요.",12,91,GOLD);
            line(g,"상점 구매액은 잔액에서 차감됩니다.",12,104,PAPER);
            line(g,key(BountyClient.guideKey())+" 도감    "+key(BountyClient.shopKey())+" 상점    "
                    +key(BountyClient.editorKey())+" UI 편집",12,118,PAPER);
            int bw=(w-24)/6;
            for(int i=0;i<6;i++) {
                String name="FEDCBA".substring(i,i+1);
                var tier=TierPalette.of(name);
                int x=left+12+i*bw;
                g.fill(x,top+133,x+bw-2,top+161,tier.ink());
                g.text(font,name,x+4,top+136,tier.light(),false);
                g.text(font,GuideCatalog.reward(name)+" G",x+4,top+147,tier.light(),false);
            }
        }
    }

    private String key(net.minecraft.client.KeyMapping key) {
        return key.getTranslatedKeyMessage().getString().toUpperCase(java.util.Locale.ROOT);
    }

    private void roster(GuiGraphicsExtractor g) {
        boolean room=page==ROOM;
        if (lastPage()>0) line(g,(teamPage+1)+"/"+(lastPage()+1),36,137,PAPER);
        else if (room) line(g,"참가자 "+data.members().size()+"명",13,137,GOLD);
        if (room) {
            line(g,mode()+"  ·  "+duration()+"  ·  카운트다운 "+data.countdown()+"초  ·  "+(data.resetTime()?"아침 시작":"시간 유지"),12,29,PAPER);
            line(g,inventory(),12,42,data.resetInventory()?ALERT:PAPER);
            long count=data.members().stream().filter(LobbyMember::confirmed).count();
            line(g,"준비 "+count+" / "+data.members().size(),w-92,42,GREEN);
            String status=data.members().stream().noneMatch(LobbyMember::host)?"방장 접속 대기":
                    !data.ready()?"팀 배정 필요":data.members().stream().anyMatch(m->!m.eligible())?"모드 버전 · 생존 상태 확인":
                    count==data.members().size()?"전원 준비 완료":"모두 준비하면 방장이 시작합니다";
            line(g,status,100,137,data.canStart()?GREEN:GOLD);
            g.fill(left+12,top+155,left+w-12,top+156,0xFF865731);
        } else line(g,data.ready()?"팀 배정 완료":"팀 인원 차이 1명 이하 필요",120,33,GOLD);
        for(int i=teamPage*4;i<Math.min(data.members().size(),teamPage*4+4);i++) {
            var member=data.members().get(i);
            int y=(room?55:52)+(i%4)*18;
            boolean mine=member.id().equals(minecraft.player.getUUID());
            boolean assigned=data.teams()>0 && member.team()>=0 && member.team()<data.teams();
            g.fill(left+12,top+y,left+w-12,top+y+17,assigned?TeamColors.fill(member.team()):mine?0xEF583B24:0xDE34241C);
            if(assigned) g.fill(left+12,top+y,left+14,top+y+17,TeamColors.accent(member.team()));
            var info=minecraft.getConnection()==null?null:minecraft.getConnection().getPlayerInfo(member.id());
            var skin=info!=null?info.getSkin():DefaultPlayerSkin.get(member.id());
            PlayerFaceExtractor.extractRenderState(g,skin,left+15,top+y+2,13);
            String name=(member.host()?"[방장] ":"")+member.name();
            int nameWidth=room?(data.teams()==0?w-108:w-149):w/2-40;
            line(g,BountyHud.fit(font,name,nameWidth),33,y+4,assigned?PAPER:mine?GOLD:PAPER);
            if (room) {
                if(data.teams()>0) line(g,MatchRules.teamName(member.team()),w-114,y+4,assigned?TeamColors.accent(member.team()):GOLD);
                line(g,!member.eligible()?"참가 불가":member.confirmed()?"준비 완료":"대기 중",w-70,y+4,
                        !member.eligible()?ALERT:member.confirmed()?GREEN:PAPER);
            }
        }
    }

    @Override public void extractRenderState(GuiGraphicsExtractor g) {
        g.fill(left,top,left+w,top+h,0xFF4A2418);
        g.fill(left+2,top+2,left+w-2,top+h-2,0xFFD09B50);
        g.fill(left+4,top+4,left+w-4,top+h-4,page<=HELP?0xFF000000:0xFF211710);
        if (page<=HELP) scene(g);
        else {
            g.fill(left+5,top+5,left+w-5,top+25,0xFF57301F);
            String title=switch(page) {
                case ROOM -> "대기방";
                case TEAMS -> "팀 배정";
                default -> data.admin()?"모드 설정":"개인 설정";
            };
            line(g,title,(w-font.width(title))/2,10,GOLD);
            if (page==ROOM || (page==SETTINGS && !data.admin())) {
                int y=26;
                g.blitSprite(GuiPipeline.TEXTURED,SUNSET,left+5,top+y,w-10,100);
                g.fill(left+5,top+y,left+w-5,top+y+100,0xC9211710);
                for(int i=0;i<32;i++)
                    g.fill(left+5,top+y+68+i,left+w-5,top+y+69+i,((i+1)*7<<24)|0x211710);
            }
            if (page==ROOM || page==TEAMS) roster(g);
            else {
                var info=minecraft.getConnection()==null?null:minecraft.getConnection().getPlayerInfo(minecraft.player.getUUID());
                var skin=info!=null?info.getSkin():DefaultPlayerSkin.get(minecraft.player.getUUID());
                PlayerFaceExtractor.extractRenderState(g,skin,left+12,top+28,14);
                line(g,displayNickname(),31,31,PAPER);
                if (data.admin()) {
                    line(g,"제한 시간 · "+duration(),12,51,PAPER);
                    line(g,"직접 입력",12,93,PAPER);
                    line(g,"1~1440분",219,93,invalidTime?ALERT:PAPER);
                    line(g,inventory(),12,155,data.resetInventory()?ALERT:PAPER);
                } else {
                    line(g,"경기 설정  ·  "+mode()+"  /  "+duration(),12,59,GOLD);
                    line(g,(data.resetTime()?"아침 시작":"시간 유지")+"  ·  "+inventory(),12,76,data.resetInventory()?ALERT:PAPER);
                    line(g,"PvP · "+MatchRules.combatName(data.pvp()),12,93,GOLD);
                    line(g,"대기방에서 참가자를 확인하고 준비 완료를 눌러 주세요.",12,110,PAPER);
                }
            }
        }
        super.extractRenderState(g);
    }
}
