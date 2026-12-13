package com.azset.mazerunner;

import com.badlogic.gdx.Preferences;
import java.lang.reflect.Proxy;
import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class AchievementsTest {
    private final Map<String, Object> data = new HashMap<>();
    private int writes;
    private final Preferences prefs = (Preferences) Proxy.newProxyInstance(
        Preferences.class.getClassLoader(), new Class<?>[]{Preferences.class},
        (self, method, args) -> switch (method.getName()) {
            case "contains" -> data.containsKey(args[0]);
            case "getString", "getInteger" -> data.getOrDefault(args[0],args.length>1 ? args[1] : null);
            case "putString", "putInteger" -> {
                data.put((String) args[0], args[1]);
                yield self;
            }
            case "remove" -> data.remove(args[0]);
            case "flush" -> { writes++; yield null; }
            default -> throw new UnsupportedOperationException(method.getName());
        });

    private Achievements load(String name) {
        return new Achievements(prefs,name,new RunRecords(prefs));
    }

    @Test void damageThenHealingDoesNotGiveUntouchable() {
        Achievements a=load("FEXI");
        a.start();
        a.observe(3,false,true,false,0,1);
        a.observe(3,true,false,true,950,30);
        assertEquals(1,a.badges());
        assertTrue(a.newRecord);
        assertEquals(1,a.unlocked);
    }

    @Test void repeatedFramesDoNotDoubleCount() {
        Achievements a=load("FEXI");
        a.start();
        for(int i=0;i<20;i++) a.observe(3,true,false,false,1000,1);
        for(int i=0;i<20;i++) a.observe(3,true,false,true,960,20);
        assertEquals(2,writes);
        Achievements saved=load(" fexi ");
        assertEquals(1,saved.keys);
        assertEquals(1,saved.wins);
        assertEquals(39,saved.badges());
        assertEquals(0,load("OTHER").badges());
    }

    @Test void unlockAllAndKeepBestAcrossRestarts() {
        Achievements a=load("FEXI");
        for(int i=0;i<10;i++){
            a.start();
            a.observe(3,true,false,false,0,0);
        }
        assertEquals(8,a.badges());
        for(int i=1;i<=3;i++){
            a.start();
            a.observe(i,false,false,true,990-i,5+i);
        }
        assertFalse(a.newRecord);
        assertEquals(16,a.unlocked);
        Achievements saved=load("fexi");
        assertEquals(63,saved.badges());
        assertEquals(989,saved.high);
        assertEquals(6000,saved.fastest);
    }

    @Test void threeVictoriesOnDefaultBoardUnlockMaster() {
        Achievements a=load("FEXI");
        for(int i=0;i<3;i++) {
            a.start();
            a.observe(3,true,false,true,940,30);
        }
        assertEquals(16, a.unlocked);
        assertEquals(16, load("FEXI").badges() & 16);
    }

    @Test void existingWinDoesNotBecomeAnotherPersonalBest() {
        new RunRecords(prefs).add("FEXI",980,1);
        Achievements a=load("fexi");
        a.start();
        a.observe(2,false,true,true,980,30);
        assertFalse(a.newRecord);
        assertEquals(3,a.clears);
        assertEquals(33,a.badges());
    }
}
