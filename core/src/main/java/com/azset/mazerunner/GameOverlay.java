package com.azset.mazerunner;

import com.azset.mazerunner.map.CircuitBoard;
import com.azset.mazerunner.MazeRunnerGame.Mode;
import com.azset.mazerunner.model.Player;
import com.azset.mazerunner.ui.GameHud;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.Matrix4;
import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.utils.Disposable;

final class GameOverlay implements Disposable {
    private static final Color MINT = Color.valueOf("58f8df");
    private static final Color MUTED = Color.valueOf("adbbd6");
    private static final Color DARK = Color.valueOf("0e192d");
    private static final Color RIM = Color.valueOf("293954");
    private static final String[] DIFFICULTY = {"EASY", "MEDIUM", "HARD"};
    private static final int LEFT = 42, STEP = 298, WIDTH = 280, BOTTOM = 139, HEIGHT = 214;
    private final Matrix4 projection = new Matrix4().setToOrtho2D(0,0,960,540);
    private final BitmapFont font = GameHud.createFont(24);
    private final BitmapFont title = GameHud.createFont(68);
    private final SpriteBatch batch;
    private final CircuitBoard[] boards;
    private final Texture pixel;
    private final GameHud hud = new GameHud();
    private float time;

    GameOverlay(SpriteBatch batch, CircuitBoard[] boards) {
        this.batch = batch;
        this.boards = boards;
        Pixmap image = new Pixmap(1,1,Pixmap.Format.RGBA8888);
        image.setColor(Color.WHITE);
        image.fill();
        pixel = new Texture(image);
        image.dispose();
    }

    int hit(float x, float y) {
        for (int i=0;i<boards.length;i++) {
            int left=LEFT+i*STEP;
            if (x>=left && x<left+WIDTH && y>=BOTTOM && y<BOTTOM+HEIGHT) return i+1;
        }
        return 0;
    }

    private void rect(float x,float y,float width,float height,Color color) {
        batch.setColor(color);
        batch.draw(pixel,x,y,width,height);
        batch.setColor(Color.WHITE);
    }

    private void menu(int hovered) {
        for (int i=0; i<115; i++) {
            float x=(i*317)%960, y=(i*i*31+i*79)%540;
            float a=.24f+.14f*(float)Math.sin(i+time*2);
            batch.setColor(.45f,.75f,1f,a);
            batch.draw(pixel,x,y,i%6==0?3:1,1);
        }
        batch.setColor(Color.WHITE);
        title.setColor(Color.WHITE);
        title.draw(batch,"MEZE",0,488,426,Align.right,false);
        title.setColor(MINT);
        title.draw(batch,"RUNNER",443,488,490,Align.left,false);
        label("YOU ARE THE VIRUS    /    CAPTURE THE CPU",0,389,960,.68f,MUTED,Align.center);
        rect(217,381,73,1,RIM);
        rect(670,381,73,1,RIM);
        for (int i=0;i<boards.length;i++) {
            CircuitBoard board=boards[i];
            int x=LEFT+i*STEP;
            boolean active=hovered==i+1;
            rect(x,BOTTOM,WIDTH,HEIGHT,active?board.accent:RIM);
            rect(x+2,BOTTOM+2,WIDTH-4,HEIGHT-4,DARK);
            rect(x,350,WIDTH,3,board.accent);
            batch.draw(board.texture,x+14,202,252,131);
            rect(x+14,154,28,30,board.accent);
            label(Integer.toString(i+1),x+14,178,28,.76f,Color.WHITE,Align.center);
            label(board.name,x+51,179,150,.85f,Color.WHITE,Align.left);
            label(DIFFICULTY[i],x+185,176,80,.58f,board.accent,Align.right);
        }
        label("Click a board or press 1 / 2 / 3",0,131,960,.72f,Color.WHITE,Align.center);
        label("WASD / Arrows   Move       Shift   Sprint       Wheel   Zoom       R   Restart       P / Esc   Pause",
                0,38,960,.65f,MUTED,Align.center);
    }

    private static final Color GOLD=Color.valueOf("ffda83"), CYAN=Color.valueOf("80f5ff"),
            RED=Color.valueOf("ff626b"), GREEN=Color.valueOf("74ffbc");
    private final java.util.EnumMap<Mode,Texture> screens=new java.util.EnumMap<>(Mode.class);
    private Control over;

    enum Control {
        RESUME(358,266,244,42), RESTART(358,216,244,42), HOME(358,166,244,42),
        SFX(358,112,116,34), MUSIC(486,112,116,34),
        PRIMARY(264,48,206,46), BACK(490,48,206,46), RETURN(358,20,244,44),
        NAME(264,63,206,39), RANK(490,63,206,39);
        final int x,y,w,h;
        Control(int x,int y,int w,int h) { this.x=x; this.y=y; this.w=w; this.h=h; }
        boolean contains(float u,float v) { return u>=x && u<x+w && v>=y && v<y+h; }
    }
    private static final Control[] PAUSE_KEYS={Control.RESUME,Control.RESTART,Control.HOME,Control.SFX,Control.MUSIC};
    private static final Control[] END_KEYS={Control.PRIMARY,Control.BACK};
    private static final Control[] MENU_KEYS={Control.RANK,Control.NAME};
    private static final Control[] BACK_KEYS={Control.RETURN};
    private static final Control[] NONE={};

    Control buttonAt(Mode mode,float x,float y) {
        Control[] active=switch(mode) {
            case PAUSE -> PAUSE_KEYS;
            case WON,LOST -> END_KEYS;
            case RANKS -> BACK_KEYS;
            case MENU -> MENU_KEYS;
            default -> NONE;
        };
        over=null;
        for(Control key:active) if(key.contains(x,y)) over=key;
        return over;
    }

    private void button(Control c,String text,Color tint) {
        int x=c.x,y=c.y,w=c.w,h=c.h;
        Color edge=c==over?Color.WHITE:tint;
        for(int i=0;i<4;i++) {
            int pad=i*2;
            int bevel=8-i;
            Color col=switch(i) {
                case 0 -> edge;
                case 1 -> DARK;
                case 2 -> tint;
                default -> DARK;
            };
            for(int j=0;j<bevel;j++) {
                int inset=pad+bevel-j;
                rect(x+inset,y+pad+j,w-2*inset,1,col);
                rect(x+inset,y+h-pad-j-1,w-2*inset,1,col);
            }
            rect(x+pad,y+pad+bevel,w-2*pad,h-2*(pad+bevel),col);
        }
        batch.setColor(tint.r,tint.g,tint.b,c==over?.48f:.22f);
        batch.draw(pixel,x+7,y+7,w-14,h-14);
        batch.draw(pixel,x+9,y+h/2f,w-18,h/2f-8);
        batch.setColor(Color.WHITE);
        float scale=w<150?.60f:h<40?.67f:.92f;
        label(text,x,y+h/2+Math.round(9*scale),w,scale,c==over?Color.WHITE:GOLD,Align.center);
    }

    private void heading(String text,int y,float scale,Color color) {
        title.getData().setScale(scale);
        title.setColor(.02f,.04f,.1f,1);
        title.draw(batch,text,0,y-6,960,Align.center,false);
        title.setColor(color.r*.45f,color.g*.5f,color.b*.65f,1);
        title.draw(batch,text,0,y-3,960,Align.center,false);
        title.setColor(color);
        title.draw(batch,text,0,y,960,Align.center,false);
        title.draw(batch,text,1,y,960,Align.center,false);
        title.getData().setScale(1);
    }

    private void stats(GameLevel level,int number,boolean won) {
        heading(won?"SYSTEM INFECTED":"VIRUS DELETED",490,.91f,won?GREEN:RED);
        label(won?"STAGE CLEAR   /   ACCESS GRANTED":"SYSTEM COMPROMISE TERMINATED   /   THREAT REMOVED",
                0,414,960,.82f,won?GREEN:RED,Align.center);
        String score=String.format(java.util.Locale.ROOT,"%06d",level.score());
        if(won) {
            int seconds=(int)level.elapsedSeconds();
            label("SCORE",0,331,960,.93f,CYAN,Align.center);
            heading(score,298,.64f,GOLD);
            label("TIME",0,248,960,.93f,CYAN,Align.center);
            heading(String.format(java.util.Locale.ROOT,"%02d:%02d",seconds/60,seconds%60),215,.64f,GOLD);
        } else {
            label("SCORE   "+score,0,163,960,.97f,Color.WHITE,Align.center);
            label("THREAT LEVEL    CRITICAL",0,130,960,.85f,RED,Align.center);
        }
        button(Control.PRIMARY,won?(number==boards.length?"TOP 10":"NEXT LEVEL"):"RETRY",won?GREEN:RED);
        button(Control.BACK,"MAIN MENU",CYAN);
    }

    private void ranks(RunRecords records) {
        heading("MEZE RUNNER",516,.63f,CYAN);
        label("TOP 10 INFILTRATIONS    //    LOCAL LEADERBOARD",0,466,960,.75f,GOLD,Align.center);
        String[] headers={"RANK","NAME","SCORE","STATUS"};
        int[] columns={239,312,530,626};
        for(int i=0;i<4;i++) label(headers[i],columns[i],393,120,.74f,GOLD,Align.left);
        rect(236,368,487,2,CYAN);
        for(int i=0;i<10;i++) {
            int y=360-i*24;
            if(i%2==0) rect(234,y-18,492,24,RIM);
            Color color=i==0?GREEN:i<3?GOLD:CYAN;
            label(String.format(java.util.Locale.ROOT,"%02d",i+1),249,y,54,.76f,color,Align.left);
            if(i>=records.best.size()) {
                label("---",312,y,160,.68f,MUTED,Align.left);
                continue;
            }
            RunRecords.Run r=records.best.get(i);
            label(r.name(),312,y,207,.69f,color,Align.left);
            label(Integer.toString(r.score()),530,y,90,.72f,color,Align.left);
            label("INFECTED "+r.level(),626,y,105,.58f,GREEN,Align.left);
        }
        button(Control.RETURN,"MAIN MENU",CYAN);
    }

    void draw(GameLevel level,int number,int hovered,Mode mode,RunRecords records,GameAudio audio,String alias) {
        time+=Gdx.graphics.getDeltaTime();
        batch.setProjectionMatrix(projection);
        batch.begin();
        if(mode!=Mode.PLAY && mode!=Mode.MENU) {
            Texture art=screens.computeIfAbsent(mode,m -> new PanelArt().make(m));
            batch.draw(art,0,0,960,540);
        }
        switch(mode) {
            case MENU -> {
                menu(hovered);
                button(Control.NAME,"N   "+alias,CYAN);
                button(Control.RANK,"L   TOP 10",GREEN);
            }
            case RANKS -> ranks(records);
            case PAUSE -> {
                heading("PAUSED",404,.76f,CYAN);
                label("MEZE RUNNER",0,348,960,.78f,MUTED,Align.center);
                button(Control.RESUME,"RESUME",CYAN);
                button(Control.RESTART,"RESTART",CYAN);
                button(Control.HOME,"MAIN MENU",CYAN);
                button(Control.SFX,"SFX: "+(audio.effectsOn?"ON":"OFF"),CYAN);
                button(Control.MUSIC,"MUSIC: "+(audio.musicOn?"ON":"OFF"),CYAN);
            }
            case WON,LOST -> stats(level,number,mode==Mode.WON);
            case PLAY -> {
                CircuitBoard board=boards[number-1];
                rect(0,492,960,48,DARK);
                rect(0,492,960,2,board.accent);
                hud.render(batch,960,540,level.player().getHealth(),Player.MAX_HEALTH,
                        level.player().hasKey(),level.score(),level.elapsedSeconds());
                label("0"+number+"   "+board.name+"    /    "+(level.exitOpen()?"Capture CPU":"Find CPU key"),
                        0,524,960,.78f,board.accent,Align.center);
            }
        }
        batch.end();
    }

    private void label(String text,int x,int y,int width,float scale,Color color,int align) {
        font.setColor(color);
        font.getData().setScale(scale);
        font.draw(batch,text,x,y,width,align,false);
    }

    @Override public void dispose() {
        screens.values().forEach(Texture::dispose);
        hud.dispose();
        title.dispose();
        font.dispose();
        pixel.dispose();
    }
}
