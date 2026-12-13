package com.azset.mazerunner;

import com.azset.mazerunner.map.GameMap;
import java.util.Properties;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ContactTest {
    private GameLevel level() {
        Properties p = new Properties();
        p.setProperty("width","7");
        p.setProperty("height","5");
        p.setProperty("tileSize","16");
        for (int y=0;y<5;y++) for(int x=0;x<7;x++) p.setProperty(x+","+y,"0");
        p.setProperty("0,2","2");
        p.setProperty("6,0","3");
        p.setProperty("5,2","4");
        p.setProperty("lifePickup","2,2");
        return new GameLevel(new GameMap(p));
    }

    @Test void firstContactFromAllDirections() {
        for(int fps:new int[]{15,30,60,120,144}) for(boolean sprint:new boolean[]{true,false})
            for(int[] dir:new int[][]{{1,0},{-1,0},{0,1},{0,-1}}) {
                int x=dir[0], y=dir[1];
                GameLevel l=level();
                l.player().setPosition(82-14.25f*x,34-14.25f*y);
                l.update(0,0,0,false);
                assertEquals(3,l.player().getHealth());
                l.update(1f/fps,x,y,sprint);
                assertEquals(2,l.player().getHealth());
                assertEquals("-1 HP",l.lifeNotice());
                l.player().setPosition(34-22.25f*x,34-22.25f*y);
                l.update(1f/fps,x,y,sprint);
                assertEquals(3,l.player().getHealth());
                assertTrue(l.lives().isEmpty());
                assertEquals("+1 HP",l.lifeNotice());
            }
    }

    @Test void shieldShowsWhyStandingOnTrapDoesNotDrainEveryFrame() {
        GameLevel l=level();
        l.player().setPosition(82,34);
        l.update(.1f,0,0,false);
        l.update(.6f,0,0,false);
        assertEquals(2,l.player().getHealth());
        assertEquals("TRAP BLOCKED",l.lifeNotice());
        l.update(1.4f,0,0,false);
        assertEquals(1,l.player().getHealth());
        assertEquals("-1 HP",l.lifeNotice());
    }

    @Test void laterHitReplacesHealingNoticeImmediately() {
        GameLevel l=level();
        l.player().setPosition(18,34);
        l.player().takeDamage(1);
        l.update(2.1f,0,0,false);
        l.update(.01f,1,0,false);
        assertEquals("+1 HP",l.lifeNotice());
        l.player().setPosition(82,34);
        l.update(0,0,0,false);
        assertEquals("-1 HP",l.lifeNotice());
    }
}
