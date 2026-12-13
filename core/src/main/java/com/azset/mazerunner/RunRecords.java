package com.azset.mazerunner;

import com.badlogic.gdx.Preferences;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

final class RunRecords {
    private static final int LIMIT = 10;
    record Run(String name, int score, int level) {}
    final List<Run> best = new ArrayList<>();
    private final Preferences prefs;

    RunRecords(Preferences prefs) {
        this.prefs = prefs;
        boolean changed = false;
        for (int i = 0; i < LIMIT; i++) {
            if (!prefs.contains("score" + i)) continue;
            Run run = new Run(prefs.getString("player" + i), prefs.getInteger("score" + i),
                prefs.getInteger("board" + i));
            offer(run);
            if (i >= best.size() || !run.equals(best.get(i))) changed = true;
        }
        if (changed) save();
    }

    void add(String name, int score, int level) {
        if (offer(new Run(name, score, level))) save();
    }

    private boolean offer(Run run) {
        String name = run.name().trim();
        if (name.isEmpty()) return false;
        for (int i = 0; i < best.size(); i++) {
            Run old = best.get(i);
            if (!old.name().equalsIgnoreCase(name)) continue;
            if (run.score() <= old.score()) return false;
            best.remove(i);
            break;
        }
        if (best.size() == LIMIT && run.score() <= best.get(LIMIT - 1).score()) return false;
        best.add(new Run(name, run.score(), run.level()));
        best.sort(Comparator.comparingInt(Run::score).reversed());
        if (best.size() > LIMIT) best.remove(LIMIT);
        return true;
    }

    private void save() {
        for (int i = 0; i < best.size(); i++) {
            Run r = best.get(i);
            prefs.putString("player" + i, r.name()).putInteger("score" + i, r.score())
                .putInteger("board" + i, r.level());
        }
        for (int i = best.size(); i < LIMIT; i++) {
            prefs.remove("player" + i);
            prefs.remove("score" + i);
            prefs.remove("board" + i);
        }
        prefs.flush();
    }
}
