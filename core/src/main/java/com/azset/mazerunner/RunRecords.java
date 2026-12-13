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
            if (!prefs.contains("score"+i) && !prefs.contains("player"+i) && !prefs.contains("board"+i)) continue;
            try {
                if (!prefs.contains("score"+i) || !prefs.contains("player"+i)) {
                    changed = true;
                    continue;
                }
                int board = prefs.contains("board"+i) ? prefs.getInteger("board"+i) : 0;
                Run run = new Run(prefs.getString("player"+i), prefs.getInteger("score"+i), board);
                offer(run);
                if (i >= best.size() || !run.equals(best.get(i))) changed = true;
            } catch (NumberFormatException | ClassCastException malformed) {
                changed = true;
            }
        }
        if (changed) save();
    }

    static String playerName(String raw) {
        if (raw == null) return "";
        String name = raw.trim().toUpperCase(java.util.Locale.ROOT);
        return name.matches("[A-Z0-9_]{1,12}") ? name : "";
    }

    void add(String name, int score, int level) {
        if (offer(new Run(name, score, level))) save();
    }

    private boolean offer(Run run) {
        String name = playerName(run.name());
        if (name.isEmpty() || run.score()<0 || run.level()<0 || run.level()>3) return false;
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
