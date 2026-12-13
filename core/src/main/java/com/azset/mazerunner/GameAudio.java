package com.azset.mazerunner;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Preferences;
import com.badlogic.gdx.audio.Sound;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.utils.Disposable;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;

/** Short, original chip tones generated once at startup. */
final class GameAudio implements Disposable {
    private final Preferences prefs;
    private final Sound menu, run, click, victory, failure, key, heal, hit;
    private Sound current;
    private long loopId = -1;
    private float volume;
    private GameLevel last;
    private int lives, hp;
    private boolean hasKey;
    boolean effectsOn, musicOn;

    GameAudio(Preferences prefs) {
        this.prefs=prefs;
        menu=load(ChipTrack.compose(false));
        run=load(ChipTrack.compose(true));
        key=tone(.075,659,988,1319);
        heal=tone(.085,523,659,784,1047);
        hit=tone(.065,196,123,82);
        click=tone(.05,660,880);
        victory=tone(.13,392,494,587,784);
        failure=tone(.15,294,220,147,73);
        effectsOn=prefs.getBoolean("effects",true);
        musicOn=prefs.getBoolean("music",true);
    }

    private static Sound tone(double length, int... notes) {
        int samples=(int)(ChipTrack.RATE*length);
        float[] data=new float[samples*notes.length];
        int index=0;
        for(int note:notes) for(int i=0;i<samples;i++) {
            double phase=2*Math.PI*i*note/ChipTrack.RATE;
            double env=Math.min(1,i/100.)*Math.pow(1.-(double)i/samples,2);
            data[index++]=(float)(.48*env*(Math.sin(phase)+.22*Math.sin(phase*3)));
        }
        return load(data);
    }

    private static Sound load(float[] data) {
        int rate=ChipTrack.RATE, bytes=data.length*2;
        ByteBuffer wav=ByteBuffer.allocate(44+bytes).order(ByteOrder.LITTLE_ENDIAN);
        wav.putInt(0x46464952).putInt(36+bytes).putInt(0x45564157).putInt(0x20746d66).putInt(16);
        wav.putShort((short)1).putShort((short)1).putInt(rate).putInt(rate*2);
        wav.putShort((short)2).putShort((short)16).putInt(0x61746164).putInt(bytes);
        for(float sample:data) wav.putShort((short)(32767*Math.max(-1, Math.min(1,sample))));
        FileHandle soundFile;
        try {
            soundFile=new FileHandle(java.io.File.createTempFile("maze-tone", ".wav"));
        } catch (java.io.IOException error) {
            throw new com.badlogic.gdx.utils.GdxRuntimeException("Cannot create game audio", error);
        }
        try {
            soundFile.writeBytes(wav.array(),false);
            return Gdx.audio.newSound(soundFile);
        } finally {
            soundFile.delete();
        }
    }

    void update(MazeRunnerGame.Mode mode, GameLevel level) {
        boolean playing=mode==MazeRunnerGame.Mode.PLAY;
        boolean result=mode==MazeRunnerGame.Mode.WON || mode==MazeRunnerGame.Mode.LOST;
        boolean inRun=playing || mode==MazeRunnerGame.Mode.PAUSE ||
                (level!=null && mode.name().equals("SETTINGS"));
        Sound next=!musicOn || result ? null : (inRun ? run : menu);
        float gain=inRun ? (playing ? .42f : .11f) : .37f;
        if(next!=current) {
            if(current!=null) current.stop();
            current=next;
            if(current!=null) loopId=current.loop(gain);
        } else if(current!=null && volume!=gain && loopId>=0) {
            current.setVolume(loopId,gain);
        }
        volume=gain;
        if(level!=null) {
            int remaining=level.lives().size(), health=level.player().getHealth();
            boolean unlocked=level.player().hasKey();
            if(level==last && effectsOn && playing) {
                if(!hasKey && unlocked) key.play(.52f);
                if(remaining<lives) heal.play(.52f);
                if(health<hp) hit.play(.68f);
            }
            hp=health;
            lives=remaining;
            hasKey=unlocked;
        }
        last=level;
    }

    void toggleMusic() {
        musicOn=!musicOn;
        prefs.putBoolean("music",musicOn).flush();
    }
    void toggleEffects() {
        effectsOn=!effectsOn;
        prefs.putBoolean("effects",effectsOn).flush();
    }
    void click() { if(effectsOn) click.play(.4f); }
    void finish(boolean won) { if(effectsOn) (won?victory:failure).play(.65f); }
    public void dispose() {
        menu.dispose(); run.dispose(); click.dispose(); victory.dispose(); failure.dispose();
        key.dispose(); heal.dispose(); hit.dispose();
    }
}
