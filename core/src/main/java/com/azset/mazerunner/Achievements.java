package com.azset.mazerunner;

import com.badlogic.gdx.Preferences;
import java.util.Locale;

/** Local UI counters. Only completed victories contribute to time and score records. */
final class Achievements {
    private final Preferences prefs;
    private final String prefix;
    int wins, keys, fastest, high, clears;
    boolean perfect;

    Achievements(Preferences prefs, String name, RunRecords records) {
        this.prefs = prefs;
        prefix = "profile." + name.trim().toUpperCase(Locale.ROOT) + ".";
        wins = read("wins");
        keys = read("keys");
        fastest = read("fastestMs");
        high = read("high");
        clears = read("clears") & 7;
        perfect = read("perfect") != 0;
        for (RunRecords.Run run : records.best) {
            if (name.trim().equalsIgnoreCase(run.name())) {
                high = Math.max(high,run.score());
                wins = Math.max(wins,1);
                if (run.level()>0) clears |= 1 << (run.level()-1);
            }
        }
    }

    private int read(String key) {
        try {
            return Math.max(0,prefs.getInteger(prefix + key,0));
        } catch (NumberFormatException | ClassCastException malformed) {
            return 0;
        }
    }

    private void keyCollected() {
        prefs.putInteger(prefix+"keys",++keys).flush();
    }

    private boolean win(int level, int score, float seconds, boolean undamaged) {
        boolean record = score > high;
        high = Math.max(high,score);
        wins++;
        clears |= 1 << (level-1);
        perfect |= undamaged;
        int ms = Math.max(1,(int)(seconds*1000));
        if (fastest == 0 || ms < fastest) fastest = ms;
        prefs.putInteger(prefix+"wins",wins).putInteger(prefix+"high",high)
            .putInteger(prefix+"clears",clears).putInteger(prefix+"fastestMs",fastest)
            .putInteger(prefix+"perfect",perfect ? 1 : 0).flush();
        return record;
    }

    private boolean keySeen, damaged, finished;
    boolean newRecord;
    int unlocked;

    void start() {
        keySeen = damaged = finished = newRecord = false;
        unlocked = 0;
    }

    // Observe UI snapshots only. A pause, heal or repeated result frame must not reset progress.
    void observe(int level, boolean hasKey, boolean injured, boolean won, int score, float seconds) {
        if (finished) return;
        int before = badges();
        damaged |= injured;
        if (hasKey && !keySeen) {
            keySeen = true;
            keyCollected();
        }
        if (won) {
            finished = true;
            newRecord = win(level,score,seconds,!damaged);
        }
        unlocked |= badges() & ~before;
    }

    int badges() {
        return (wins>0 ? 1 : 0) | (fastest>0 && fastest<30000 ? 2 : 0)
            | (perfect ? 4 : 0) | (keys>=10 ? 8 : 0)
            | ((wins>=3 || (clears&7)==7) ? 16 : 0) | (high>950 ? 32 : 0);
    }
}
