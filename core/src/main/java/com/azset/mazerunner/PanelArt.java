package com.azset.mazerunner;

import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;

/** Half-resolution pixel art. Coordinates start at the upper left. */
final class PanelArt {
    private final Pixmap p = new Pixmap(480,270,Pixmap.Format.RGBA8888);
    private static final int BLUE=0x72eafa, GREEN=0x72ffbb, RED=0xff6663;

    private void ink(int rgb) { p.setColor((rgb<<8)|255); }
    private void box(int x,int y,int w,int h,int c) { ink(c); p.fillRectangle(x,y,w,h); }
    private void dot(int x,int y,int r,int c) { ink(c); p.fillCircle(x,y,r); }
    private void line(int x,int y,int a,int b,int c) { ink(c); p.drawLine(x,y,a,b); }
    private void ring(int x,int y,int r,int c) { ink(c); p.drawCircle(x,y,r); }

    private void glow(int x,int y,int r,int c) {
        for (int j=r;j>0;j--) {
            p.setColor((c<<8)|Math.min(255,140/r));
            p.fillCircle(x,y,j);
        }
    }

    private void chip(int x,int y,int r) {
        for(int i=-r+2;i<r;i+=3) {
            box(x+i,y-r-3,1,2*r+7,0x728496);
            box(x-r-3,y+i,2*r+7,1,0x728496);
        }
        box(x-r,y-r,2*r+1,2*r+1,0x060c18);
        box(x-r+1,y-r+1,2*r-1,2*r-1,0x465363);
        box(x-r+2,y-r+2,2*r-2,2*r-2,0x202d40);
        dot(x-r+4,y-r+4,1,0x708197);
    }

    private void background() {
        for(int y=0;y<270;y++) {
            int t=(int)(20*Math.sin(y*.007));
            box(0,y,480,1,0x071223+t*0x0102);
        }
        glow(240,149,177,0x106879);
        for(int side=0;side<2;side++) {
            int s=side==0?1:-1, x=side*479;
            for(int i=0;i<7;i++) {
                int y=112+i*7, k=35+i*4, d=(i-3)*7;
                int col=i==3?0x28647b:0x183e55;
                line(x,y,x+s*k,y,col);
                line(x+s*k,y,x+s*(k+Math.abs(d)),y+d,col);
                int end=x+s*(101+(i*31)%43);
                line(x+s*(k+Math.abs(d)),y+d,end,y+d,col);
                ring(end,y+d,2,col);
                int z=x+s*(29+i*4);
                line(z,0,z,40,0x1b3d50);
                line(z,40,z+s*29,69,0x1b3d50);
                line(z+s*29,69,z+s*56,69,0x1b3d50);
                line(x+s*(22+i*4),265,x+s*(22+i*4),180,0x204259);
                line(x+s*(22+i*4),180,x+s*(36+i*4),166,0x204259);
            }
            chip(x+s*41,41,13);
            chip(x+s*34,198,11);
            for(int i=0;i<5;i++) {
                int a=x+s*(12+i*19), b=85+(i*47+side*31)%123;
                glow(a,b,10,i%2==0?RED:BLUE);
                box(a-1,b-1,3,3,i%2==0?RED:BLUE);
            }
        }
        box(0,230,480,21,0x09605c);
        box(0,250,480,3,0x326a70);
        for(int i=0;i<30;i++) {
            int x=i*17;
            line(x,231,x+8,239,0x49a391);
            line(x+8,239,x+8,249,0x49a391);
            ring(x+8,246,1,0xe4b967);
            if(i%5==0) chip(x,238,7);
            if(i%5==1) {
                box(x,218,8,16,0x203046);
                box(x+1,219,6,12,0x39648a);
                box(x+1,218,6,2,0xb6d7da);
                box(x+2,221,1,8,0x71c6dd);
            }
            if(i%4==0) line(x,253,x+15,268,0x345067);
        }
    }

    private void cut(int x,int y,int w,int h,int radius,int color) {
        for(int i=0;i<h;i++) {
            int pad=Math.max(0,radius-Math.min(i,h-1-i));
            box(x+pad,y+i,w-2*pad,1,color);
        }
    }

    private void frame(int x,int y,int w,int h,int accent) {
        cut(x-2,y-2,w+4,h+6,10,0x04121e);
        cut(x,y,w,h,9,0x83aaba);
        cut(x+1,y+1,w-2,h-2,9,0x315972);
        cut(x+6,y+6,w-12,h-12,6,0x091627);
        cut(x+8,y+8,w-16,h-16,5,0x28738a);
        cut(x+9,y+9,w-18,h-18,5,0x0c2032);
        for(int a:new int[]{x+7,x+w-8}) for(int b:new int[]{y+7,y+h-8}) {
            dot(a,b,3,0x0d2533); dot(a,b,2,0x7193a5); box(a-1,b-1,2,1,0xc3d4dd);
            int tx=a<x+w/2?a+8:a-8, ty=b<y+h/2?b+6:b-6;
            glow(tx,ty,9,accent); box(tx-1,ty-1,3,3,accent);
        }
        for(int b:new int[]{y+3,y+h-4}) {
            line(x+34,b,x+w-34,b,accent);
            for(int j=0;j<4;j++) {
                line(x+16+4*j,b+2,x+19+4*j,b-2,0x102638);
                line(x+w-31+4*j,b+2,x+w-28+4*j,b-2,0x102638);
            }
        }
    }

    private void virus(int x,int y,int r) {
        glow(x,y,r*3,0x009cff);
        for(int i=0;i<8;i++) {
            int dx=(int)Math.round(1.55*r*Math.cos(i*Math.PI/4));
            int dy=(int)Math.round(1.55*r*Math.sin(i*Math.PI/4));
            for(int j=-1;j<=1;j++) line(x+j,y,x+dx+j,y+dy,0x55cdef);
            dot(x+dx,y+dy,3,0x158dc5); dot(x+dx,y+dy-1,2,BLUE);
        }
        dot(x,y,r+1,BLUE); dot(x,y,r-1,0x25408d);
        dot(x-2,y-2,r-3,0x3175c2); dot(x-4,y-4,r/2,0x25ced9);
        dot(x-r/3,y-r/3,r/4,0xc6ffff);
        dot(x+5,y+3,3,0x9f97ff); dot(x+6,y+2,1,0xf0eaff);
        glow(x-5,y-6,r,BLUE);
    }

    private void shield() {
        glow(144,141,52,0x25c584);
        for(int i=-31;i<=31;i++) {
            int a=Math.abs(i), y=106+a/2, end=177-a*2/3-a*a/75;
            line(144+i,y,144+i,end,0xbcecd9);
            if(a<27) line(144+i,y+5,144+i,end-6,i<0?0x4cd78b:0x148979);
            if(a<23) line(144+i,y+9,144+i,y+15,i<0?0x99ffb6:0x46b586);
        }
        for(int[] branch:new int[][]{{138,104,149,125,141,137,155,148,141,159,147,179},
                {141,137,128,133,112,140},{155,148,163,138,180,135},{149,125,160,111}}) {
            for(int i=0;i<branch.length-2;i+=2)
                for(int k=-1;k<=1;k++) line(branch[i]+k,branch[i+1],branch[i+2]+k,branch[i+3],0x0c2032);
        }
        for(int i=0;i<16;i++) {
            int a=144+(int)(41*Math.cos(i*2.4)), b=141+(int)(38*Math.sin(i*2.4));
            line(a,b,a+(a-144)/8,b+(b-141)/8,GREEN);
        }
    }

    private void cage() {
        frame(172,84,136,94,RED);
        for(int y:new int[]{109,152}) {
            box(184,y-2,112,5,0x703446);
            box(184,y,112,1,0xffaaa0);
        }
        for(int x:new int[]{195,210,269,284}) {
            box(x,94,4,74,0x030c18);
            box(x+1,94,1,74,0x899aaa);
        }
        virus(240,134,12);
        p.setColor(0x83ffcb40); p.fillTriangle(262,99,210,151,247,167);
        line(258,99,264,102,0xdaffed);
        for(int y:new int[]{86,172}) for(int x:new int[]{190,261})
            for(int i=0;i<5;i++) for(int j=0;j<3;j++)
                line(x+i*6+j,y,x+i*6+4+j,y+4,RED);
    }

    Texture make(MazeRunnerGame.Mode mode) {
        background();
        switch(mode) {
            case PAUSE -> frame(151,42,178,185,BLUE);
            case RANKS -> frame(102,57,276,169,BLUE);
            case LOST -> cage();
            case WON -> {
                frame(75,73,330,132,GREEN);
                shield();
                for(int i=32;i<50;i+=6) ring(336,140,i,0x20536a);
                virus(336,140,17);
            }
            default -> { }
        }
        Texture texture=new Texture(p);
        p.dispose();
        return texture;
    }
}
