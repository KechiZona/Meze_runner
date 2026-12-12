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
    private final Sound music, click, victory, failure;
    boolean effectsOn, musicOn;

    GameAudio(Preferences prefs) {
        this.prefs=prefs;
        music=tone(.24,147,220,294,370,196,294,392,294,131,196,262,330,165,247,330,247);
        click=tone(.05,660,880);
        victory=tone(.13,392,494,587,784);
        failure=tone(.15,294,220,147,73);
        effectsOn=prefs.getBoolean("effects",true);
        musicOn=prefs.getBoolean("music",true);
        if(musicOn) music.loop(.17f);
    }

    private static Sound tone(double length, int... notes) {
        int rate=22050, samples=(int)(rate*length), bytes=samples*notes.length*2;
        ByteBuffer wav=ByteBuffer.allocate(44+bytes).order(ByteOrder.LITTLE_ENDIAN);
        wav.putInt(0x46464952).putInt(36+bytes).putInt(0x45564157).putInt(0x20746d66).putInt(16);
        wav.putShort((short)1).putShort((short)1).putInt(rate).putInt(rate*2);
        wav.putShort((short)2).putShort((short)16).putInt(0x61746164).putInt(bytes);
        for(int note:notes) for(int i=0;i<samples;i++) {
            double phase=2*Math.PI*i*note/rate;
            double env=Math.min(1,i/100.)*Math.pow(1.-(double)i/samples,2);
            wav.putShort((short)(11000*env*(Math.sin(phase)+.22*Math.sin(phase*3))));
        }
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

    void toggleMusic() {
        musicOn=!musicOn;
        if(musicOn) music.loop(.17f); else music.stop();
        prefs.putBoolean("music",musicOn).flush();
    }
    void toggleEffects() {
        effectsOn=!effectsOn;
        prefs.putBoolean("effects",effectsOn).flush();
    }
    void click() { if(effectsOn) click.play(.4f); }
    void finish(boolean won) { if(effectsOn) (won?victory:failure).play(.65f); }
    public void dispose() {
        music.dispose(); click.dispose(); victory.dispose(); failure.dispose();
    }
}
