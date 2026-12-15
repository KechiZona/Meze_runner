package com.azset.mazerunner;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Preferences;
import com.badlogic.gdx.audio.Music;
import com.badlogic.gdx.audio.Sound;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.utils.Disposable;

public class GameAudio implements Disposable {
    private final Preferences settings = Gdx.app.getPreferences("MazeRunnerAudio");
    private Music music;
    private String track;
    private int musicVolume = settings.getInteger("music", 40);
    private int effectsVolume = settings.getInteger("effects", 70);

    private final Sound key = Gdx.audio.newSound(Gdx.files.internal("audio/key.wav"));
    private final Sound hurt = Gdx.audio.newSound(Gdx.files.internal("audio/hurt.wav"));
    private final Sound win = Gdx.audio.newSound(Gdx.files.internal("audio/win.wav"));
    private final Sound lose = Gdx.audio.newSound(Gdx.files.internal("audio/lose.wav"));

    public void playMusic(String name) {
        if (name.equals(track)) {
            return;
        }
        if (music != null) {
            music.dispose();
        }
        track = name;
        music = Gdx.audio.newMusic(Gdx.files.internal("audio/" + name + ".ogg"));
        music.setLooping(true);
        music.setVolume(musicVolume / 100f);
        music.play();
    }

    public int getMusicVolume() {
        return musicVolume;
    }

    public int getEffectsVolume() {
        return effectsVolume;
    }

    public void changeVolume(boolean isMusic, int amount) {
        if (isMusic) {
            musicVolume = MathUtils.clamp(musicVolume + amount, 0, 100);
            music.setVolume(musicVolume / 100f);
            settings.putInteger("music", musicVolume);
        } else {
            effectsVolume = MathUtils.clamp(effectsVolume + amount, 0, 100);
            key.play(effectsVolume / 100f);
            settings.putInteger("effects", effectsVolume);
        }
        settings.flush();
    }

    public void playEffect(boolean won, boolean dead, boolean damaged, boolean pickedKey) {
        float volume = effectsVolume / 100f;
        if (won) {
            win.play(volume);
        } else if (dead) {
            lose.play(volume);
        } else if (damaged) {
            hurt.play(volume);
        } else if (pickedKey) {
            key.play(volume);
        }
    }

    @Override
    public void dispose() {
        music.dispose();
        key.dispose();
        hurt.dispose();
        win.dispose();
        lose.dispose();
    }
}
