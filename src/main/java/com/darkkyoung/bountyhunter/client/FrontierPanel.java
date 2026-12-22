package com.darkkyoung.bountyhunter.client;

import net.minecraft.client.gui.GuiGraphicsExtractor;

/** Shared compact brass frame and inset surfaces for the reward and report screens. */
final class FrontierPanel {
    static final int GOLD=0xFFFFD478, PAPER=0xFFF4E5C8, MUTED=0xFFCEB99C,
            BRASS=0xFFAE793D, DARK=0xFF211710, EDGE=0xFF60402A;
    private FrontierPanel() {}
    static void frame(GuiGraphicsExtractor g,int x,int y,int w,int h) {
        g.fill(x+2,y+3,x+w+2,y+h+3,0x99000000);
        g.fill(x,y,x+w,y+h,0xFF40251A);
        g.fill(x+1,y+1,x+w-1,y+h-1,BRASS);
        g.fill(x+3,y+3,x+w-3,y+h-3,0xFF422B1E);
        g.fill(x+5,y+5,x+w-5,y+h-5,DARK);
        g.fill(x+5,y+5,x+w-5,y+6,0xFF795333);
        corner(g,x+2,y+2);corner(g,x+w-9,y+2);
        corner(g,x+2,y+h-9);corner(g,x+w-9,y+h-9);
    }
    private static void corner(GuiGraphicsExtractor g,int a,int b) {
        g.fill(a,b,a+7,b+7,0xFF9D6B32);
        g.fill(a+1,b+1,a+6,b+6,0xFFE9B660);
        g.fill(a+3,b+3,a+5,b+5,0xFF6A4628);
        g.fill(a+2,b+2,a+3,b+3,0xFFFFDDA0);
    }
    static void inset(GuiGraphicsExtractor g,int x,int y,int w,int h,int fill,int edge) {
        g.fill(x,y,x+w,y+h,edge);
        g.fill(x+1,y+1,x+w-1,y+h-1,fill);
    }
    static void divider(GuiGraphicsExtractor g,int x,int y,int w) {
        g.fill(x,y,x+w,y+1,EDGE);
    }
}
