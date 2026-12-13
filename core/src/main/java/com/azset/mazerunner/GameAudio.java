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
    enum Track { SILENT, MENU, RUN, PAUSED }
    private enum Cue { MENU, RUN, CLICK, VICTORY, FAILURE, KEY, HIT }
    private final java.util.EnumMap<Cue, Sound> sounds = new java.util.EnumMap<>(Cue.class);
    private final Preferences prefs;
    private Track requested = Track.SILENT;
    private Sound current;
    private long loopId = -1;
    private boolean paused;
    boolean effectsOn, musicOn;

    GameAudio(Preferences prefs) {
        this.prefs=prefs;
        effectsOn=prefs.getBoolean("effects",true);
        musicOn=prefs.getBoolean("music",true);
        if (Gdx.audio == null) return;
        try {
            sounds.put(Cue.CLICK,tone(.05,660,880));
            sounds.put(Cue.KEY,tone(.075,659,988,1319));
            sounds.put(Cue.HIT,tone(.065,196,123,82));
            sounds.put(Cue.VICTORY,tone(.13,392,494,587,784));
            sounds.put(Cue.FAILURE,tone(.15,294,220,147,73));
            sounds.put(Cue.MENU,load(ChipTrack.compose(false)));
            sounds.put(Cue.RUN,load(ChipTrack.compose(true)));
        } catch (RuntimeException | LinkageError error) {
            unavailable(error);
        }
    }

    private void unavailable(Throwable error) {
        dispose();
        if(Gdx.app!=null) Gdx.app.log("Maze Runner","Audio unavailable",error);
    }

    void music(Track next) {
        requested=next;
        Sound target=!musicOn || next==Track.SILENT ? null :
                sounds.get(next==Track.MENU ? Cue.MENU : Cue.RUN);
        try {
            if(current!=target) {
                if(current!=null && loopId>=0) current.stop(loopId);
                current=null;
                loopId=-1;
                paused=false;
                if(target!=null && next!=Track.PAUSED) {
                    loopId=target.loop(next==Track.MENU ? .37f : .42f);
                    if(loopId>=0) current=target;
                }
            }
            if(current!=null && paused!=(next==Track.PAUSED)) {
                paused=next==Track.PAUSED;
                if(paused) current.pause(loopId);
                else current.resume(loopId);
            }
        } catch (RuntimeException | LinkageError error) {
            unavailable(error);
        }
    }

    void toggleMusic() {
        musicOn=!musicOn;
        music(requested);
        prefs.putBoolean("music",musicOn).flush();
    }

    void toggleEffects() {
        effectsOn=!effectsOn;
        prefs.putBoolean("effects",effectsOn).flush();
    }

    private void play(Cue cue,float gain) {
        Sound sound=sounds.get(cue);
        if(!effectsOn || sound==null) return;
        try {
            sound.play(gain);
        } catch (RuntimeException | LinkageError error) {
            unavailable(error);
        }
    }

    void click() { play(Cue.CLICK,.4f); }
    void key() { play(Cue.KEY,.52f); }
    void damage() { play(Cue.HIT,.68f); }
    void finish(boolean won) { play(won?Cue.VICTORY:Cue.FAILURE,.65f); }

    @Override public void dispose() {
        current=null;
        loopId=-1;
        for(Sound sound:sounds.values()) {
            try {
                sound.dispose();
            } catch (RuntimeException | LinkageError error) {
                if(Gdx.app!=null) Gdx.app.log("Maze Runner","Audio disposal failed",error);
            }
        }
        sounds.clear();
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
}
