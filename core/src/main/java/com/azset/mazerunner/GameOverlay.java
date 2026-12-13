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
    private static final Color MUTED=Color.valueOf("adbbd6"), DARK=Color.valueOf("0e192d"),
        RIM=Color.valueOf("293954"), BLUE=Color.valueOf("6083b8");
    private static final int[] CARD_X={137,473,802};
    private final Matrix4 projection = new Matrix4().setToOrtho2D(0,0,960,540);
    private final BitmapFont font = GameHud.createFont(24);
    private final SpriteBatch batch;
    private final CircuitBoard[] boards;
    private final Texture pixel;
    private final GameHud hud = new GameHud();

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
        float u=x*1254/960, v=(540-y)*627/540;
        for(int i=0;i<boards.length;i++)
            if(u>=CARD_X[i] && u<CARD_X[i]+315 && v>=186 && v<473) return i+1;
        return 0;
    }

    private void rect(float x,float y,float width,float height,Color color) {
        batch.setColor(color);
        batch.draw(pixel,x,y,width,height);
        batch.setColor(Color.WHITE);
    }

    private void select(int hovered,int selected) {
        sheet(mainArt,true);
        // Only the cards use the artwork. Keep the live board previews from the game.
        for(int i=0;i<boards.length;i++) {
            int x=CARD_X[i]+15;
            // The sheet has a fixed green border on card one. Repaint all three rims.
            int left=CARD_X[i], width=i==0?320:312;
            Color edge=selected==i+1?GREEN:hovered==i+1?CYAN:MUTED;
            box(left-3,184,width+6,295,INK);
            cut(left,187,width,288,edge);
            cut(left+8,195,width-16,272,Color.BLACK);
            batch.draw(mainArt,(left+11)*960f/1254,540-464*540f/627,
                    (width-22)*960f/1254,266*540f/627,left+12,828,width-24,259,false,false);
            box(x,240,289,163,INK);
            batch.draw(boards[i].texture,x*960f/1254,540-400*540f/627,288*960f/1254,157*540f/627);
            if(selected==i+1) {
                box(x,240,289,5,GREEN);
                box(x,398,289,5,GREEN);
                box(x,240,5,163,GREEN);
                box(x+284,240,5,163,GREEN);
            }
        }
        // START is already printed on the sheet.
    }

    private static final Color GOLD=Color.valueOf("ffda83"), CYAN=Color.valueOf("80f5ff"),
            INK=Color.valueOf("101625"), LIGHT=Color.valueOf("fff1d6"),
            GREEN=Color.valueOf("5fff93"), CORAL=Color.valueOf("ff8279");
    private final Texture mainArt=art("title"), resultArt=art("results"),
            pauseArt=art("pause"), ranksArt=art("ranks");
    private Control over;

    private Texture art(String name) {
        Texture image=new Texture(Gdx.files.internal("ui/"+name+".png"));
        image.setFilter(Texture.TextureFilter.Linear,Texture.TextureFilter.Linear);
        return image;
    }

    // Coordinates relative to one half of a 1254 x 1254 sprite sheet, top-left origin.
    enum Control {
        START(636,306,435,85), RANK(614,400,234,68), OPTIONS(868,400,240,68), EXIT(764,471,185,52),
        RESUME(650,238,408,84), RESTART(650,330,408,86), HOME(650,420,408,85),
        MUSIC(599,257,481,52), SFX(599,312,481,52), FULL(599,367,481,52), DONE(651,435,409,72),
        PRIMARY(534,364,305,85), BACK(869,364,247,85), RETURN(185,510,304,58),
        NAME(599,195,481,55), LAUNCH(631,490,327,72), CANCEL(305,490,286,72), PAUSE_OPTIONS(494,545,266,50);
        final int x,y,w,h;
        Control(int x,int y,int w,int h) { this.x=x;this.y=y;this.w=w;this.h=h; }
        boolean contains(float u,float v) {return u>=x && u<x+w && v>=y && v<y+h;}
    }
    private static final Control[] MENU_KEYS={Control.START,Control.RANK,Control.OPTIONS,Control.EXIT};
    private static final Control[] PAUSE_KEYS={Control.RESUME,Control.RESTART,Control.HOME,Control.PAUSE_OPTIONS};
    private static final Control[] OPTION_KEYS={Control.NAME,Control.MUSIC,Control.SFX,Control.FULL,Control.DONE};
    private static final Control[] SELECT_KEYS={Control.LAUNCH,Control.CANCEL};
    private static final Control[] END_KEYS={Control.PRIMARY,Control.BACK};
    private static final Control[] BACK_KEYS={Control.RETURN};
    private static final Control[] NONE={};

    Control buttonAt(Mode mode,float x,float y) {
        Control[] active=switch(mode) {
            case MENU -> MENU_KEYS;
            case SELECT -> SELECT_KEYS;
            case PAUSE -> PAUSE_KEYS;
            case SETTINGS -> OPTION_KEYS;
            case WON,LOST -> END_KEYS;
            case RANKS -> BACK_KEYS;
            default -> NONE;
        };
        over=null;
        for(Control c:active) if(c.contains(x*1254/960, (540-y)*627/540)) over=c;
        return over;
    }

    private void sheet(Texture image, boolean lower) {
        batch.draw(image,0,0,960,540,0,lower?630:0,1254,624,false,false);
    }

    private void box(int x,int y,int w,int h,Color color) {
        float sx=960f/1254, sy=540f/627;
        rect(Math.round(x*sx),540-Math.round((y+h)*sy),
            Math.round((x+w)*sx)-Math.round(x*sx),Math.round((y+h)*sy)-Math.round(y*sy),color);
    }

    // Five columns by seven rows. Keep the menu type legible at the same pixel scale as the sprites.
    private static final String LETTERS="ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789:_- ";
    private static final String[] BITS={
        "0e11111f111111","1e11111e11111e","0f10101010100f","1e11111111111e","1f10101e10101f",
        "1f10101e101010","0f10101711110f","1111111f111111","1f04040404041f","0702020212120c",
        "11121418141211","1010101010101f","111b1515111111","11191513111111","0e11111111110e",
        "1e11111e101010","0e11111115120d","1e11111e141211","0f10100e01011e","1f040404040404",
        "1111111111110e","11111111110a04","1111111515150a","11110a040a1111","11110a04040404",
        "1f01020408101f","0e11131519110e","040c040404040e","0e11010204081f","1e01010e01011e",
        "02060a121f0202","1f10101e01011e","0e10101e11110e","1f010204080808","0e11110e11110e",
        "0e11110f01010e","00040000000400","0000000000001f","0000001f000000","00000000000000"
    };
    private static final int[][] ROWS=new int[BITS.length][7];
    static {
        for(int i=0;i<BITS.length;i++) for(int j=0;j<7;j++)
            ROWS[i][j]=Integer.parseInt(BITS[i],j*2,j*2+2,16);
    }

    private void type(String text,int cx,int cy,int scale,Color color) {
        lettering(text,cx,cy,scale,scale,scale/3,0,color);
    }

    private void lettering(String text,int cx,int cy,int scale,int height,int weight,int extra,Color color) {
        int left=cx-(text.length()*6-1)*scale/2;
        for(int i=0;i<text.length();i++) {
            int id=LETTERS.indexOf(text.charAt(i));
            if(id<0) continue;
            for(int j=0;j<7;j++) for(int k=0;k<5;k++) {
                if((ROWS[id][j] & (16>>k))!=0)
                    box(left+(i*6+k)*scale,cy-height*7/2+j*height,scale+weight,height+extra,color);
            }
        }
    }

    private void cut(int x,int y,int w,int h,Color c) {
        box(x+10,y,w-20,h,c);
        box(x+5,y+5,w-10,h-10,c);
        box(x,y+10,w,h-20,c);
    }

    private void button(Control key,String text,Color color) {
        int x=key.x,y=key.y,w=key.w,h=key.h;
        boolean red=color==CORAL;
        Color shadow=red?Color.valueOf("b73d37"):color==GREEN?Color.valueOf("19ae58"):Color.valueOf("354f77");
        Color rim=red?Color.valueOf("ffbbae"):color==GREEN?Color.valueOf("b5ffd2"):Color.valueOf("c3dcff");
        cut(x-5,y-5,w+10,h+14,Color.BLACK);
        cut(x,y,w,h,shadow);
        cut(x,y,w,h-10,rim);
        cut(x+3,y+7,w-6,h-18,color);
        box(x+15,y+1,w-30,2,LIGHT);
        box(x+7,y+11,3,h-27,rim);
        box(x+w-10,y+11,3,h-27,rim);
        int scale=Math.min(5,(w-37)/(6*text.length()));
        lettering(text,x+w/2,y+h/2-4,scale,h>=70?4:3,scale/2,2,INK);
    }

    private void stats(GameLevel level,int number,boolean won) {
        sheet(resultArt,!won);
        Color accent=won?GREEN:CORAL;
        String heading=won?"SYSTEM INFECTED":"VIRUS CAUGHT";
        int width=won?7:8;
        lettering(heading,829,222,width,7,4,3,Color.BLACK);
        lettering(heading,829,216,width,7,4,3,accent);
        int seconds=(int)level.elapsedSeconds();
        lettering(String.format(java.util.Locale.ROOT,"SCORE  %04d",level.score()),664,302,4,3,1,0,Color.WHITE);
        lettering(String.format(java.util.Locale.ROOT,"TIME  %02d:%02d",seconds/60,seconds%60),989,302,4,3,1,0,Color.WHITE);
        button(Control.PRIMARY,won?(number==boards.length?"TOP 10":"NEXT LEVEL"):"RETRY",accent);
        button(Control.BACK,"MENU",BLUE);
    }

    private void ranks(RunRecords records) {
        sheet(ranksArt,false);
        // Redraw the table body from local records, including unused rows.
        box(575,175,536,370,INK);
        for(int i=0;i<10;i++) {
            int y=194+37*i;
            if(i%2==1) box(575,y-18,536,36,RIM);
            Color badge=i==0?GOLD:i==1?Color.LIGHT_GRAY:i==2?Color.valueOf("edaa76"):MUTED;
            cut(602,y-13,66,26,badge);
            type(i==9?"10":"0"+(i+1),635,y,3,INK);
            if(i>=records.best.size()) {
                type("---",790,y,3,MUTED);
                continue;
            }
            RunRecords.Run run=records.best.get(i);
            type(run.name(),794,y,run.name().length()>10?2:3,LIGHT);
            type("0"+run.level(),942,y,3,LIGHT);
            type(String.format(java.util.Locale.ROOT,"%04d",run.score()),1051,y,3,LIGHT);
        }
    }

    private void settings(GameAudio audio,String alias,String draft) {
        sheet(pauseArt,true);
        box(580,194,525,330,INK);
        boolean editing=draft!=null;
        type("PLAYER",671,223,4,LIGHT);
        cut(751,200,219,46,RIM);
        type(editing?(draft.isEmpty()?"_":draft):alias,860,223,3,editing?GREEN:Color.WHITE);
        cut(981,200,100,46,GREEN);
        type(editing?"SAVE":"EDIT",1031,223,3,INK);
        for(Control c:OPTION_KEYS) {
            if(c==Control.DONE || c==Control.NAME) continue;
            int y=c.y+26;
            String name=c==Control.MUSIC?"MUSIC":c==Control.SFX?"SFX":"FULLSCREEN";
            type(name,601+(name.length()*6-1)*2,y,4,LIGHT);
            boolean on=c==Control.MUSIC?audio.musicOn:c==Control.SFX?audio.effectsOn:Gdx.graphics.isFullscreen();
            box(599,c.y,481,2,RIM);
            cut(914,y-20,158,40,on?GREEN:MUTED);
            type(on?"ON":"OFF",on?968:1014,y,3,INK);
            cut(on?1032:920,y-15,34,30,LIGHT);
        }
        button(Control.DONE,editing?"CANCEL":"BACK",editing?BLUE:GREEN);
    }

    void draw(GameLevel level,int number,int hovered,int selected,Mode mode,RunRecords records,GameAudio audio,String alias,String draft) {
        batch.setProjectionMatrix(projection);
        batch.begin();
        switch(mode) {
            case MENU -> sheet(mainArt,false);
            case SELECT -> select(hovered,selected);
            case SETTINGS -> settings(audio,alias,draft);
            case RANKS -> ranks(records);
            case PAUSE -> {
                sheet(pauseArt,false);
                button(Control.PAUSE_OPTIONS,"SETTINGS",BLUE);
            }
            case WON,LOST -> stats(level,number,mode==Mode.WON);
            case PLAY -> {
                CircuitBoard board=boards[number-1];
                rect(0,492,960,48,DARK);
                rect(0,492,960,2,board.accent);
                hud.render(batch,960,540,level.player().getHealth(),Player.MAX_HEALTH,
                        level.player().hasKey(),level.score(),level.elapsedSeconds());
                String notice=level.lifeNotice();
                if(!notice.isEmpty()) {
                    Color tint=notice.startsWith("-")?CORAL:notice.startsWith("TRAP")?GOLD:GREEN;
                    label(notice,20,485,180,.78f,tint,Align.left);
                }
                label("0"+number+"   "+board.name+"    /    "+(level.exitOpen()?"Capture CPU":"Find CPU key"),
                        0,524,960,.78f,board.accent,Align.center);
            }
        }
        if(over!=null) {
            box(over.x,over.y,over.w,over.h,new Color(1,1,1,.14f));
        }
        batch.end();
    }

    private void label(String text,int x,int y,int width,float scale,Color color,int align) {
        font.setColor(color);
        font.getData().setScale(scale);
        font.draw(batch,text,x,y,width,align,false);
    }

    @Override public void dispose() {
        mainArt.dispose(); resultArt.dispose(); pauseArt.dispose(); ranksArt.dispose();
        hud.dispose();
        font.dispose();
        pixel.dispose();
    }
}
