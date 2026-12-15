package com.azset.mazerunner.model;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Preferences;
import java.util.ArrayList;
import java.util.List;

public class Leaderboard {
    private final Preferences data = Gdx.app.getPreferences("MazeRunnerScores");

    public String getName() {
        return data.getString("player", "Player");
    }

    public void setName(String name) {
        data.putString("player", name.trim());
        data.flush();
    }

    public void saveScore(int level, int score) {
        String key = level + ":" + getName();
        if (score > data.getInteger(key, -1)) {
            data.putInteger(key, score);
            data.flush();
        }
    }

    public List<String> topPlayers(int level) {
        String prefix = level + ":";
        List<String> names = new ArrayList<>();
        for (String key : data.get().keySet()) {
            if (key.startsWith(prefix)) {
                names.add(key.substring(prefix.length()));
            }
        }
        names.sort((a, b) -> Integer.compare(getScore(level, b), getScore(level, a)));
        return names.subList(0, Math.min(6, names.size()));
    }

    public int getScore(int level, String name) {
        return data.getInteger(level + ":" + name);
    }
}
