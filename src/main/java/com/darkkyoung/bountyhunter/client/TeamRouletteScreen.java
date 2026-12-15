package com.darkkyoung.bountyhunter.client;

import com.darkkyoung.bountyhunter.core.MatchRules;
import com.darkkyoung.bountyhunter.fabric.BountyPackets.TeamRoll;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;

/** Presentation only: the server already selected each recipient's own team. */
public final class TeamRouletteScreen extends Screen {
    private final TeamRoll roll;
    private final Screen parent;
    private final int winner;
    private final long start=System.nanoTime();
    private static final long SPIN=2_700_000_000L, HOLD=1_300_000_000L;
    private int lastCell=-1,left,top,panel;
    TeamRouletteScreen(TeamRoll roll,Screen parent) {
        super(Component.literal("팀 배정"));
        this.roll=roll;this.parent=parent;
        winner=roll.teams()*8+roll.team();
    }
    Screen returnTo(){return parent;}
    public int resultTeam(){return roll.team();}
    @Override protected void init(){
        panel=Math.min(306,width-14);left=(width-panel)/2;top=(height-114)/2;
    }
    private long elapsed(){return System.nanoTime()-start;}
    private double position(){return RouletteMotion.position(elapsed(),SPIN,winner);}
    private void center(GuiGraphicsExtractor g,String text,int dy,int color) {
        g.text(font,text,left+(panel-font.width(text))/2,top+dy,color,true);
    }
    @Override public void tick(){
        var lobby=BountyClient.latestLobby;
        if(lobby==null || BountyClient.snapshot()!=null || minecraft.player==null) { minecraft.gui.setScreen(null); return; }
        if(lobby.revision()>=roll.revision() && (lobby.teams()!=roll.teams() ||
                lobby.members().stream().noneMatch(m->m.id().equals(minecraft.player.getUUID()) && m.team()==roll.team()))) {
            onClose();return;
        }
        int cell=(int)Math.round(position());
        if(cell!=lastCell && minecraft.player!=null) {
            if(cell==winner) minecraft.player.playSound(SoundEvents.EXPERIENCE_ORB_PICKUP,0.8f,1.2f);
            else minecraft.player.playSound(SoundEvents.UI_BUTTON_CLICK.value(),0.45f,0.9f+cell*0.005f);
        }
        lastCell=cell;
        if(elapsed()>=SPIN+HOLD) onClose();
    }
    @Override public void extractBackground(GuiGraphicsExtractor g) {}
    @Override public void extractRenderState(GuiGraphicsExtractor g){
        g.fill(left,top,left+panel,top+114,0xFF4A2418);
        g.fill(left+2,top+2,left+panel-2,top+112,0xFFD09B50);
        g.fill(left+4,top+4,left+panel-4,top+110,0xFF211710);
        center(g,"랜덤 팀 배정",12,0xFFFFD478);
        int mid=left+panel/2,y=top+38,stride=68;
        double pos=position();
        boolean ready=elapsed()>=SPIN;
        int rim=ready?TeamColors.accent(roll.team()):0xFFFFD478;
        g.fill(left+8,y-3,left+panel-8,y+34,0xFF100C08);
        g.enableScissor(left+9,y,left+panel-9,y+31);
        for(int i=RouletteMotion.first(pos,panel,stride);i<=RouletteMotion.last(pos,panel,stride);i++) {
            int team=Math.floorMod(i,roll.teams()),x=RouletteMotion.x(mid,stride,i,pos);
            g.fill(x+2,y,x+stride-2,y+31,TeamColors.accent(team));
            g.fill(x+3,y+1,x+stride-3,y+30,TeamColors.fill(team));
            String label=MatchRules.teamName(team);
            g.text(font,label,x+(stride-font.width(label))/2,y+11,0xFFFFF1DE,true);
        }
        g.disableScissor();
        g.fill(mid-33,y-2,mid+33,y,rim);g.fill(mid-33,y+31,mid+33,y+33,rim);
        g.fill(mid-33,y,mid-31,y+31,rim);g.fill(mid+31,y,mid+33,y+31,rim);
        for(int i=0;i<5;i++)g.fill(mid-5+i,y-9+i,mid+6-i,y-8+i,rim);
        center(g,ready?"당신은 "+MatchRules.teamName(roll.team())+" 팀!":"팀 배정 중…",87,rim);
        super.extractRenderState(g);
    }
    @Override public boolean shouldCloseOnEsc(){return elapsed()>=SPIN;}
    @Override public void onClose(){
        var lobby=BountyClient.latestLobby;
        minecraft.gui.setScreen(lobby!=null && BountyClient.snapshot()==null?parent:null);
    }
    @Override public boolean isPauseScreen(){return false;}
}
