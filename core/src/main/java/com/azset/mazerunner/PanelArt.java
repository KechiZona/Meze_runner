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


    Texture make(MazeRunnerGame.Mode mode) {
        box(0,0,480,270,0x03432c);

        for(int x=0;x<480;x+=48){
            for(int j=0;j<4;j++){
                int a=x+j*4;
                line(a,0,a,270,0x459a46);
                line(0,a,480,a,0x278446);
                dot(a,12,1,0xffc854);
            }
            chip(x+26,11,9);
            chip(x,256,10);
            chip(13,x+25,9);
            chip(466,x,10);
        }

        int[] colors={
            0x050912,0xe3edff,0x879abb,
            0x3d4c68,0x060915,0x101625
        };

        for(int i=0;i<6;i++)
            box(23+i,21+i,434-2*i,228-2*i,colors[i]);

        for(int x:new int[]{33,447})
            for(int y:new int[]{31,239}){
                dot(x,y,4,0x020512);
                dot(x,y,3,0xb9c5d7);
                line(x-2,y,x+2,y,0x374158);
            }

        if(mode!=MazeRunnerGame.Mode.RANKS){
            int k=0x060b1e,w=0xfff2da;

            if(mode==MazeRunnerGame.Mode.LOST){
                box(68,65,52,42,0xff931b);
                box(73,71,42,25,k);
                for(int x:new int[]{84,101})
                    box(x,79,4,10,w);
                dot(94,61,8,RED);
                box(85,109,18,17,0xff931b);
            }else{
                box(54,70,81,97,w);
                box(60,77,69,80,k);
                box(67,167,54,7,0xc8a78e);
            }

            int y=mode==MazeRunnerGame.Mode.LOST?148:117;

            for(int i=0;i<8;i++){
                int x=94+(int)(29*Math.cos(i*.785));
                int b=y+(int)(29*Math.sin(i*.785));
                line(94,y,x,b,0x478fff);
                dot(x,b,4,0x2862ff);
                dot(x-1,b-1,1,w);
            }

            dot(94,y,24,0x122992);
            dot(94,y-3,21,0x2456fa);
            dot(84,y-15,4,0x91ecff);

            for(int x:new int[]{85,102})
                box(x,y-5,5,9,w);

            box(90,y+9,10,3,w);
        }
        Texture texture=new Texture(p);
        p.dispose();
        return texture;
    }
}
