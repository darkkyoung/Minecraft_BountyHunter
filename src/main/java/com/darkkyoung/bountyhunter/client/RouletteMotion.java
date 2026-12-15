package com.darkkyoung.bountyhunter.client;

/** A fixed strip translated under a stationary selection marker. */
final class RouletteMotion {
    private RouletteMotion() {}
    static double position(long elapsed,long duration,int winner) {
        double t=Math.max(0,Math.min(1,elapsed/(double)duration));
        return winner*(1-Math.pow(1-t,3));
    }
    static int x(int mid,int stride,int index,double position) {
        return mid-stride/2+(int)Math.round((index-position)*stride);
    }
    static int first(double position,int width,int stride) {
        return (int)Math.floor(position)-(width+stride-1)/stride/2-2;
    }
    static int last(double position,int width,int stride) {
        return (int)Math.ceil(position)+(width+stride-1)/stride/2+2;
    }
}
