package com.darkkyoung.bountyhunter.client;

import com.darkkyoung.bountyhunter.fabric.BountyPackets;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;

public final class NicknameScreen extends Screen {
    private final BountyPackets.OpenNickname data;
    private final Screen parent;
    private EditBox name;
    private FrontierButton save;
    private int left, top;
    private String value;
    public NicknameScreen(BountyPackets.OpenNickname data,Screen parent) {
        super(Component.literal("닉네임 설정"));
        this.data = data;
        this.parent = parent;
        this.value = data.name();
    }
    @Override protected void init() {
        left=(width-218)/2; top=(height-104)/2;
        name = new EditBox(font,left+13,top+39,192,16,Component.literal("닉네임"));
        name.setMaxLength(16);
        name.setValue(value);
        name.setResponder(v->{value=v; if(save!=null) save.active=valid(v);});
        addRenderableWidget(name);
        save=addRenderableWidget(new FrontierButton(font,"저장",left+12,top+74,62,19,true,()->apply(value)));
        save.active=valid(value);
        addRenderableWidget(new FrontierButton(font,"기본값",left+78,top+74,62,19,false,()->apply("")));
        addRenderableWidget(new FrontierButton(font,"취소",left+144,top+74,62,19,false,this::onClose));
        setInitialFocus(name);
    }
    private static boolean valid(String v) { return v.length()<=16 && v.matches("[\\p{L}\\p{N}_]{1,16}"); }
    private void apply(String v) {
        if ((!v.isEmpty()&&!valid(v)) || !ClientPlayNetworking.canSend(BountyPackets.ApplyNickname.TYPE)) return;
        ClientPlayNetworking.send(new BountyPackets.ApplyNickname(data.match(),v));
        onClose();
    }
    @Override public boolean keyPressed(KeyEvent event) {
        if (event.key()==257 || event.key()==335) { if(valid(value)) apply(value); return true; }
        return super.keyPressed(event);
    }
    @Override public void onClose() { minecraft.gui.setScreen(parent); }
    @Override public void extractBackground(GuiGraphicsExtractor g) { g.fill(0,0,width,height,0x99000000); }
    @Override public void extractRenderState(GuiGraphicsExtractor g) {
        g.fill(left,top,left+218,top+104,0xFF48271A);
        g.fill(left+2,top+2,left+216,top+102,0xFFD8A258);
        g.fill(left+4,top+4,left+214,top+100,0xFF322019);
        g.text(font,"닉네임 설정",left+12,top+10,0xFFFFDC84,true);
        g.text(font,"계정: "+data.account(),left+12,top+24,0xFFEFD19B,false);
        g.text(font,valid(value)?"한글·영문·숫자·밑줄 1~16자":"사용할 수 없는 닉네임",left+12,top+59,valid(value)?0xFFEFD19B:0xFFFFA287,false);
        super.extractRenderState(g);
    }
    @Override public boolean isPauseScreen(){return false;}
}
