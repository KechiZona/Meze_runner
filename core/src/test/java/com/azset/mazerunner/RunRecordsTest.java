package com.azset.mazerunner;

import com.badlogic.gdx.Preferences;
import com.azset.mazerunner.RunRecords.Run;
import java.lang.reflect.Proxy;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class RunRecordsTest {
    private final Map<String, Object> data = new HashMap<>();
    private int writes;
    private final Preferences prefs = (Preferences) Proxy.newProxyInstance(
        Preferences.class.getClassLoader(), new Class<?>[]{Preferences.class},
        (self, method, args) -> switch (method.getName()) {
            case "contains" -> data.containsKey(args[0]);
            case "getString", "getInteger" -> data.get(args[0]);
            case "putString", "putInteger" -> {
                data.put((String) args[0], args[1]);
                yield self;
            }
            case "remove" -> data.remove(args[0]);
            case "flush" -> { writes++; yield null; }
            default -> throw new UnsupportedOperationException(method.getName());
        });

    @Test void mergesOldScoresOnce() {
        prefs.putString("alias", "FEXI");
        prefs.putString("player0", "FEXI").putInteger("score0", 888).putInteger("board0", 2);
        prefs.putString("player1", "CYAN_CORE").putInteger("score1", 978).putInteger("board1", 2);
        prefs.putString("player2", "FEXI").putInteger("score2", 980).putInteger("board2", 1);
        var expected = List.of(new Run("FEXI", 980, 1), new Run("CYAN_CORE", 978, 2));
        assertEquals(expected, new RunRecords(prefs).best);
        assertEquals(expected, new RunRecords(prefs).best);
        assertEquals(1, writes);
        assertEquals("FEXI", data.get("alias"));
        for (String key : List.of("player2", "score2", "board2")) assertFalse(data.containsKey(key));
    }

    @Test void lowerOrEqualScoresKeepOriginalLevel() {
        var records = new RunRecords(prefs);
        records.add("FEXI", 980, 1);
        records.add(" fexi ", 980, 3);
        records.add("FEXI", 888, 2);
        assertEquals(List.of(new Run("FEXI", 980, 1)), records.best);
        assertEquals(1, writes);
    }

    @Test void improvementReordersFullTable() {
        var records = new RunRecords(prefs);
        for (int i = 0; i < 10; i++) records.add("P" + i, i, 1);
        records.add("P0", 100, 3);
        records.add("OTHER", 1, 2);
        var saved = new RunRecords(prefs).best;
        assertEquals(10, saved.size());
        assertEquals(new Run("P0", 100, 3), saved.get(0));
        assertEquals("P1", saved.get(9).name());
        assertEquals(10, saved.stream().map(Run::name).distinct().count());
    }

    @Test void damagedSlotsDoNotHideLaterResults() {
        data.put("player0","BAD");
        data.put("score0","not-a-number");
        data.put("score1",820);
        data.put("player2"," ");
        data.put("score2",710);
        data.put("player3","NEG");
        data.put("score3",-3);
        data.put("player6"," player ");
        data.put("score6",650);
        data.put("player9","FEXI");
        data.put("score9",900);
        data.put("board9",3);
        var expected=List.of(new Run("FEXI",900,3),new Run("PLAYER",650,0));
        assertEquals(expected,new RunRecords(prefs).best);
        assertEquals(expected,new RunRecords(prefs).best);
        assertEquals(1,writes);
    }

    @Test void emptyAndInvalidNamesStayOutOfLeaderboard() {
        RunRecords records=new RunRecords(prefs);
        records.add(null,20,3);
        records.add("  ",300,3);
        records.add("this_name_is_far_too_long",400,3);
        assertTrue(records.best.isEmpty());
        assertEquals(0,writes);
    }
}
