package com.azset.mazerunner;

import com.badlogic.gdx.Input.Keys;
import com.badlogic.gdx.Preferences;
import com.badlogic.gdx.InputAdapter;
import com.badlogic.gdx.utils.viewport.FitViewport;
import com.azset.mazerunner.ui.GameHud;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.Matrix4;
import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.utils.Disposable;

final class GameOverlay extends InputAdapter implements Disposable {
    private static final Color MUTED=Color.valueOf("adbbd6"), DARK=Color.valueOf("0e192d"),
        RIM=Color.valueOf("293954"), BLUE=Color.valueOf("6083b8");

    private final Matrix4 projection = new Matrix4().setToOrtho2D(0,0,960,540);
    private final BitmapFont font = GameHud.createFont(24);
    private final SpriteBatch batch;

    private final Texture pixel;
    private final GameHud hud = new GameHud();

    GameOverlay(SpriteBatch batch) {
        this.batch = batch;
        prefs=Gdx.app.getPreferences("MazeRunner.local");
        records=new RunRecords(prefs);
        alias=RunRecords.playerName(prefs.getString("alias","CYAN_CORE"));
        if(alias.isEmpty()) alias="CYAN_CORE";
        progress=new Achievements(prefs,alias,records);
        audio=new GameAudio(prefs);
        open(Mode.MENU);
        Pixmap image = new Pixmap(1,1,Pixmap.Format.RGBA8888);
        try {
            image.setColor(Color.WHITE);
            image.fill();
            pixel = new Texture(image);
        } finally {
            image.dispose();
        }
    }

    static final int LEVEL = 3;
    private enum Mode { MENU, PLAY, PAUSE, SETTINGS, RANKS, WON, LOST }
    private Mode mode = Mode.MENU, settingsOrigin = Mode.MENU;
    private final Preferences prefs;
    private final RunRecords records;
    private final GameAudio audio;
    private String alias, draft;
    private int windowWidth=1280, windowHeight=720;

    boolean playing() { return mode==Mode.PLAY; }

    private void open(Mode next) {
        mode=next;
        over=null;
        showBadges=false;
        age=0;
        if(next==Mode.MENU || next==Mode.RANKS || (next==Mode.SETTINGS && settingsOrigin==Mode.MENU)) {
            audio.music(GameAudio.Track.MENU);
        } else if(next==Mode.PLAY) {
            audio.music(GameAudio.Track.RUN);
        } else if(next==Mode.PAUSE || next==Mode.SETTINGS) {
            audio.music(GameAudio.Track.PAUSED);
        } else {
            audio.music(GameAudio.Track.SILENT);
        }
    }

    void pauseRun() {
        if(playing()) open(Mode.PAUSE);
    }

    private void start(Runnable restart) {
        restart.run();
        resetFeedback();
        open(Mode.PLAY);
    }

    void resetFeedback() {
        progress.start();
        lastHp=0;
        hadKey=false;
        hpFlash=keyFlash=0;
    }

    @Override public boolean keyTyped(char ch) {
        if(draft==null) return false;
        if(ch=='\b' && !draft.isEmpty()) draft=draft.substring(0,draft.length()-1);
        char c=Character.toUpperCase(ch);
        if(draft.length()<12 && ((c>='A' && c<='Z') || (c>='0' && c<='9') || c=='_')) draft+=c;
        return true;
    }

    private boolean pressed(int key) { return Gdx.input.isKeyJustPressed(key); }

    // Return true only for uninterrupted gameplay. Resume and start consume their input frame.
    boolean handleInput(FitViewport viewport, Runnable restart) {
        if(playing()) {
            if(pressed(Keys.ESCAPE) || pressed(Keys.P)) {
                pauseRun();
                return false;
            }
            return true;
        }
        float u=(Gdx.input.getX()-viewport.getScreenX())*1254f/viewport.getScreenWidth();
        float v=(Gdx.input.getY()-Gdx.graphics.getHeight()+viewport.getScreenY()+viewport.getScreenHeight())*627f/viewport.getScreenHeight();
        Control[] controls=switch(mode) {
            case MENU -> MENU_KEYS;
            case PAUSE -> PAUSE_KEYS;
            case SETTINGS -> OPTION_KEYS;
            case WON, LOST -> END_KEYS;
            case RANKS -> BACK_KEYS;
            default -> throw new IllegalStateException();
        };
        over=null;
        for(Control c:controls) if(c.contains(u,v)) over=c;
        Control action=Gdx.input.isButtonJustPressed(Input.Buttons.LEFT)?over:null;
        boolean esc=pressed(Keys.ESCAPE), enter=pressed(Keys.ENTER);
        if(action!=null || esc || enter) audio.click();
        switch(mode) {
            case MENU -> {
                if(esc || action==Control.EXIT) Gdx.app.exit();
                else if(enter || action==Control.START) start(restart);
                else if(pressed(Keys.L) || action==Control.RANK || action==Control.BADGES) {
                    open(Mode.RANKS);
                    showBadges=action==Control.BADGES;
                } else if(action==Control.OPTIONS || pressed(Keys.N)) {
                    settingsOrigin=Mode.MENU;
                    open(Mode.SETTINGS);
                    if(pressed(Keys.N)) draft="";
                }
            }
            case PAUSE -> {
                if(esc || enter || pressed(Keys.P) || action==Control.RESUME) open(Mode.PLAY);
                else if(pressed(Keys.R) || action==Control.RESTART) start(restart);
                else if(pressed(Keys.M) || action==Control.HOME) open(Mode.MENU);
                else if(action==Control.PAUSE_OPTIONS) {
                    settingsOrigin=Mode.PAUSE;
                    open(Mode.SETTINGS);
                }
            }
            case WON, LOST -> {
                if(esc || action==Control.BACK) open(Mode.MENU);
                else if(enter || pressed(Keys.R) || action==Control.PRIMARY) start(restart);
            }
            case RANKS -> {
                if(esc || enter || pressed(Keys.L) || action==Control.RETURN) open(Mode.MENU);
                else if(pressed(Keys.TAB) || action==Control.TAB) {
                    showBadges=!showBadges;
                    age=0;
                }
            }
            case SETTINGS -> settingsInput(action,esc,enter);
        }
        return false;
    }

    private void settingsInput(Control action,boolean esc,boolean enter) {
        if(draft!=null) {
            if(esc || action==Control.DONE) draft=null;
            else if((enter || action==Control.NAME) && !draft.isEmpty()) {
                alias=draft;
                prefs.putString("alias",alias).flush();
                progress=new Achievements(prefs,alias,records);
                draft=null;
            }
        } else if(esc || action==Control.DONE) open(settingsOrigin);
        else if(settingsOrigin==Mode.MENU && (pressed(Keys.N) || action==Control.NAME)) draft="";
        else if(action==Control.SFX) audio.toggleEffects();
        else if(action==Control.MUSIC) audio.toggleMusic();
        else if(action==Control.FULL) {
            if(Gdx.graphics.isFullscreen()) Gdx.graphics.setWindowedMode(windowWidth,windowHeight);
            else {
                windowWidth=Gdx.graphics.getWidth();
                windowHeight=Gdx.graphics.getHeight();
                Gdx.graphics.setFullscreenMode(Gdx.graphics.getDisplayMode());
            }
        }
    }

    private void rect(float x,float y,float width,float height,Color color) {
        batch.setColor(color);
        batch.draw(pixel,x,y,width,height);
        batch.setColor(Color.WHITE);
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
        START(636,306,435,85), RANK(614,400,234,68), OPTIONS(868,400,240,68), BADGES(615,476,319,49), EXIT(953,476,154,49), TAB(619,510,445,58),
        RESUME(650,238,408,84), RESTART(650,330,408,86), HOME(650,420,408,85),
        MUSIC(599,257,481,52), SFX(599,312,481,52), FULL(599,367,481,52), DONE(651,435,409,72),
        PRIMARY(534,364,305,85), BACK(869,364,247,85), RETURN(185,510,304,58),
        NAME(599,195,481,55), PAUSE_OPTIONS(494,545,266,50);
        final int x,y,w,h;
        Control(int x,int y,int w,int h) { this.x=x;this.y=y;this.w=w;this.h=h; }
        boolean contains(float u,float v) {return u>=x && u<x+w && v>=y && v<y+h;}
    }
    private static final Control[] MENU_KEYS={Control.START,Control.RANK,Control.OPTIONS,Control.BADGES,Control.EXIT};
    private static final Control[] PAUSE_KEYS={Control.RESUME,Control.RESTART,Control.HOME,Control.PAUSE_OPTIONS};
    private static final Control[] OPTION_KEYS={Control.NAME,Control.MUSIC,Control.SFX,Control.FULL,Control.DONE};
    private static final Control[] END_KEYS={Control.PRIMARY,Control.BACK};
    private static final Control[] BACK_KEYS={Control.RETURN,Control.TAB};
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

    private void stats(int score,float elapsed,boolean won) {
        sheet(resultArt,!won);
        Color accent=won?GREEN:CORAL;
        String heading=won?"SYSTEM INFECTED":"VIRUS CAUGHT";
        int width=won?7:8;
        lettering(heading,829,222,width,7,4,3,Color.BLACK);
        lettering(heading,829,216,width,7,4,3,accent);
        int seconds=(int)elapsed;
        lettering(String.format(java.util.Locale.ROOT,"SCORE  %04d",score),664,302,4,3,1,0,Color.WHITE);
        lettering(String.format(java.util.Locale.ROOT,"TIME  %02d:%02d",seconds/60,seconds%60),989,302,4,3,1,0,Color.WHITE);
        button(Control.PRIMARY,"RESTART",accent);
        button(Control.BACK,"MENU",BLUE);
        resultEffects(won);
    }

    private void ranks(RunRecords records) {
        sheet(ranksArt,false);
        // Redraw the table body from local records, including unused rows.
        box(575,175,536,371,INK);
        box(570,495,547,74,INK);
        for(int i=0;i<10;i++) {
            int y=191+31*i;
            if(i%2==1) box(575,y-15,536,30,RIM);
            if(i<records.best.size() && records.best.get(i).name().equalsIgnoreCase(alias)) box(575,y-15,536,30,TEAL);
            Color badge=i==0?GOLD:i==1?Color.LIGHT_GRAY:i==2?Color.valueOf("edaa76"):MUTED;
            cut(602,y-13,66,26,badge);
            type(i==9?"10":"0"+(i+1),635,y,3,INK);
            if(i>=records.best.size()) {
                type("---",790,y,3,MUTED);
                continue;
            }
            RunRecords.Run run=records.best.get(i);
            type(run.name(),794,y,run.name().length()>10?2:3,LIGHT);
            type(run.level()==0?"--":"0"+run.level(),942,y,3,LIGHT);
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
        cut(981,200,100,46,settingsOrigin==Mode.PAUSE?MUTED:GREEN);
        type(settingsOrigin==Mode.PAUSE?"---":editing?"SAVE":"EDIT",1031,223,3,INK);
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

    void draw(int hp,int maxHealth,boolean key,int score,float seconds,boolean dead,boolean won) {
        float dt=Math.min(.1f,Gdx.graphics.getDeltaTime());
        clock+=dt;
        age+=dt;
        if(playing()) {
            if(lastHp>hp) {
                hpFlash=-.7f;
                audio.damage();
            } else hpFlash=Math.min(0,hpFlash+dt);
            if(key && !hadKey) {
                keyFlash=.9f;
                audio.key();
            } else keyFlash=Math.max(0,keyFlash-dt);
            hadKey=key;
            lastHp=hp;
            progress.observe(LEVEL,key,hp<maxHealth,won,score,seconds);
            if(won || dead) {
                open(won?Mode.WON:Mode.LOST);
                if(won) records.add(alias,score,LEVEL);
                audio.finish(won);
            }
        }
        batch.setProjectionMatrix(projection);
        batch.begin();
        switch(mode) {
            case MENU -> animatedMenu();
            case SETTINGS -> settings(audio,alias,draft);
            case RANKS -> {
                if (showBadges) achievements();
                else ranks(records);
                button(Control.TAB,showBadges ? "TOP 10" : "ACHIEVEMENTS",BLUE);
            }
            case PAUSE -> {
                sheet(pauseArt,false);
                button(Control.PAUSE_OPTIONS,"SETTINGS",BLUE);
            }
            case WON,LOST -> stats(score,seconds,mode==Mode.WON);
            case PLAY -> {
                rect(0,492,960,48,DARK);
                rect(0,492,960,2,CYAN);
                hud.render(batch,960,540,hp,maxHealth,key,score,seconds);
                hudEffects();
                label(key?"03   /   Reach the exit":"03   /   Find the key",0,524,960,.78f,CYAN,Align.center);
            }
        }
        if(mode!=Mode.PLAY) lights();
        if(over!=null) {
            box(over.x,over.y,over.w,over.h,new Color(1,1,1,.14f));
        }
        batch.end();
    }

    private static final Color TEAL=Color.valueOf("165855"), PANEL=Color.valueOf("19253b");
    private static final String[] TITLES={"FIRST INFECTION","SPEED VIRUS","UNTOUCHABLE","KEY HUNTER","SYSTEM MASTER","HIGH SCORE"};
    private static final String[] RULES={"WIN A RUN","WIN UNDER 30S","TAKE NO DAMAGE","COLLECT 10 KEYS","WIN 3 RUNS","BEAT 950 POINTS"};
    private static final Color[] TINTS={CYAN,GOLD,CORAL,GOLD,GREEN,CYAN};
    private static Texture icon(String name) {
        return new Texture(Gdx.files.internal("maze_runner_sprites/assets/"+name+".png"));
    }
    private final Texture[] icons={icon("player"),icon("powerup"),icon("hud_heart_full"),
        icon("key"),icon("tile_exit_open"),icon("life_pickup")};
    private final Color glow=new Color();
    private Achievements progress;
    private float age,clock,hpFlash,keyFlash,boot;
    private boolean showBadges,hadKey;
    private int lastHp;

    private void lights() {
        for(int i=0;i<11;i++) {
            int x=148+96*i,y=108;
            float a=.5f+.5f*(float)Math.sin(clock*4-i*.75);
            box(x-5,y-3,28,10,glow.set(GREEN).mul(1,1,1,.18f*a));
            box(x,y,18,4,glow.set(GREEN).mul(1,1,1,a));
        }
    }

    private void animatedMenu() {
        sheet(mainArt,false);
        button(Control.START,"START",GREEN);
        button(Control.RANK,"TOP 10",BLUE);
        button(Control.OPTIONS,"SETTINGS",BLUE);
        // Move just the virus region of the original title sheet.
        int dy=(int)(8*Math.sin(clock*3));
        spriteStrip(201,133,241,158,dy);
        spriteStrip(254,291,122,30,dy);
        for(int i=0;i<6;i++) {
            float phase=(clock*.85f+i*.17f)%1;
            box(268+i*12,379-(int)(phase*61),7,7,glow.set(GREEN).mul(1,1,1,1-phase));
        }
        box(744,470,231,62,INK);
        button(Control.BADGES,"ACHIEVEMENTS",GREEN);
        button(Control.EXIT,"EXIT",BLUE);
        boot=Math.min(1,boot+Gdx.graphics.getDeltaTime()*.65f);
        if(boot<1) {
            cut(342,551,570,57,INK);
            type(boot<.5f?"CONNECTING TO SYSTEM":"INJECTING VIRUS",627,570,3,CYAN);
            for(int i=0;i<26;i++) box(371+20*i,588,14,8,i<boot*26 ? GREEN : RIM);
        }
    }

    private void spriteStrip(int x,int y,int w,int h,int dy) {
        box(x,y,w,h,INK);
        batch.draw(mainArt,x*960f/1254,540-(y+h+dy)*540f/624,w*960f/1254,h*540f/624,x,y,w,h,false,false);
    }

    private void achievements() {
        sheet(ranksArt,false);
        box(115,126,1022,444,INK);
        box(152,557,386,19,INK);
        box(544,130,592,440,INK);
        lettering("ACHIEVEMENTS",373,161,6,5,3,2,LIGHT);
        type(alias+"   "+Integer.bitCount(progress.badges())+" OF 6",912,161,3,GOLD);
        for(int i=0;i<6;i++) {
            int x=129+(i%3)*335,y=199+(i/3)*135;
            boolean done=(progress.badges() & (1<<i))!=0;
            Color tint=done ? TINTS[i] : MUTED;
            cut(x,y,320,122,done?tint:RIM);
            cut(x+3,y+3,314,116,PANEL);
            cut(x+13,y+26,68,68,INK);
            int bob=done?(int)(3*Math.sin(age*3+i)):0;
            batch.setColor(1,1,1,done?1:.45f);
            batch.draw(icons[i],(x+19)*960f/1254,540-(y+88+bob)*540f/627,56*960f/1254,56*540f/627);
            batch.setColor(Color.WHITE);
            lettering(TITLES[i],x+198,y+30,TITLES[i].length()>12?2:3,3,1,1,done?LIGHT:MUTED);
            type(RULES[i],x+198,y+62,2,MUTED);
            String status=done?"UNLOCKED":i==3?progress.keys+" OF 10":i==4?progress.wins+" OF 3":"LOCKED";
            type(status,x+198,y+91,2,done?GREEN:GOLD);
            int total=i==3 ? 10 : i==4 ? 3 : 1;
            int count=done ? total : i==3 ? progress.keys : i==4 ? progress.wins : 0;
            box(x+94,y+106,202,4,RIM);
            box(x+94,y+106,(int)(202*Math.min(1,age*3)*count/total),4,tint);
        }
        String best=progress.fastest==0?"--:--":String.format(java.util.Locale.ROOT,"%02d:%02d",
                progress.fastest/60000,progress.fastest/1000%60);
        type("WINS "+progress.wins+"    KEYS "+progress.keys+"    BEST "+progress.high+"    FASTEST "+best,627,480,3,CYAN);
        button(Control.RETURN,"BACK",GREEN);
    }

    private void hudEffects() {
        if(hpFlash!=0) {
            Color c=hpFlash<0 ? CORAL : GREEN;
            float a=Math.abs(hpFlash);
            rect(9,497,105,39,glow.set(c).mul(1,1,1,a*.48f));
            rect(9,494,105*a/.7f,3,c);
        }
        if(keyFlash>0) {
            rect(117,497,111,39,glow.set(GOLD).mul(1,1,1,keyFlash*.36f));
            for(int i=0;i<10;i++) {
                float radius=(1-keyFlash)*39;
                rect(172+radius*(float)Math.cos(i*.628),515+radius*.5f*(float)Math.sin(i*.628),4,4,GOLD);
            }
        }
    }

    private void resultEffects(boolean won) {
        if(won) {
            for(int i=0;i<28;i++) {
                int x=140+(i*113)%360,y=144+(int)((age*85+i*61)%340);
                box(x,y,6,8,i%3==0 ? GOLD : GREEN);
            }
            if(progress.newRecord) type("NEW HIGH SCORE",830,157,3,(int)(age*3)%2==0?GOLD:LIGHT);
            if(progress.unlocked!=0) {
                int n=(int)(age/2)%Integer.bitCount(progress.unlocked);
                int bits=progress.unlocked;
                while(n-->0) bits &= bits-1;
                type("UNLOCKED: "+TITLES[Integer.numberOfTrailingZeros(bits)],827,481,3,GOLD);
            }
        } else {
            float a=.5f+.5f*(float)Math.sin(age*9);
            for(int i=0;i<4;i++) {
                int r=23+i*9;
                box(257-r,195-r,2*r,2*r,glow.set(CORAL).mul(1,1,1,a*.12f));
            }
            box(566,267,515,4,glow.set(CORAL).mul(1,1,1,a));
        }
    }

    private void label(String text,int x,int y,int width,float scale,Color color,int align) {
        font.setColor(color);
        font.getData().setScale(scale);
        font.draw(batch,text,x,y,width,align,false);
    }

    @Override public void dispose() {
        audio.dispose();
        for(Texture icon:icons) icon.dispose();
        mainArt.dispose(); resultArt.dispose(); pauseArt.dispose(); ranksArt.dispose();
        hud.dispose();
        font.dispose();
        pixel.dispose();
    }
}
