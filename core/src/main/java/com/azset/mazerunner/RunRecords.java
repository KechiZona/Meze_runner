package com.azset.mazerunner;

import com.badlogic.gdx.Preferences;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

final class RunRecords {
    record Run(String name, int score, int level) {}
    final List<Run> best = new ArrayList<>();
    private final Preferences prefs;

    RunRecords(Preferences prefs) {
        this.prefs = prefs;
        for (int i=0;i<10 && prefs.contains("score"+i);i++) {
            best.add(new Run(prefs.getString("player"+i), prefs.getInteger("score"+i), prefs.getInteger("board"+i)));
        }
    }

    void add(String name, int score, int level) {
        best.add(new Run(name,score,level));
        best.sort(Comparator.comparingInt(Run::score).reversed());
        if (best.size()>10) best.remove(10);
        for(int i=0;i<best.size();i++) {
            Run r=best.get(i);
            prefs.putString("player"+i,r.name()).putInteger("score"+i,r.score()).putInteger("board"+i,r.level());
        }
        prefs.flush();
    }
}
