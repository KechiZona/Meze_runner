package com.azset.mazerunner;

import com.azset.mazerunner.map.GameMap;
import com.azset.mazerunner.model.EnemyAI;
import java.util.Properties;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class MovementPickupTest {
    private GameMap corridor(String item) {
        Properties p = new Properties();
        p.setProperty("width","5");
        p.setProperty("height","3");
        p.setProperty("tileSize","16");
        for (int y=0;y<3;y++) for (int x=0;x<5;x++)
            p.setProperty(x+","+y, y==1 ? "0" : "1");
        p.setProperty("0,1","2");
        p.setProperty("4,1","3");
        if (item.equals("corner")) {
            p.setProperty("0,2","0");
            p.setProperty("1,2","1");
            p.setProperty("0,1","1");
            p.setProperty("2,0","2");
            p.setProperty("lifePickup","1,1");
        } else {
            p.setProperty(item,"1,1");
            if (item.equals("enemy")) p.setProperty("lifePickup","1,1");
        }
        return new GameMap(p);
    }

    @Test void keyOnFirstVisibleOverlap() {
        GameLevel level = new GameLevel(corridor("key"));
        level.update(.04f,1,0,false);
        assertFalse(level.exitOpen());
        level.update(.005f,1,0,false);
        assertTrue(level.exitOpen());
        assertTrue(level.keys().getKeys().isEmpty());
    }

    @Test void lifeRestoresHpAndScoreInSameUpdate() {
        GameLevel level = new GameLevel(corridor("lifePickup"));
        level.player().takeDamage(1);
        level.update(0,0,0,false);
        assertEquals(2,level.player().getHealth());
        level.update(.005f,1,0,false);
        assertEquals(3,level.player().getHealth());
        assertEquals("+1 HP",level.lifeNotice());
        assertEquals(1000,level.score());
        assertTrue(level.lives().isEmpty());
    }

    @Test void healOnFirstApproachFrameEvenDuringDamageCooldown() {
        for (int fps : new int[]{15,30,60,120,144}) {
            for (boolean sprint : new boolean[]{true,false}) {
                GameLevel level = new GameLevel(corridor("lifePickup"));
                level.player().takeDamage(1);
                level.update(1f/fps,1,0,sprint);
                assertEquals(3,level.player().getHealth());
                assertTrue(level.lives().isEmpty());
                assertEquals("+1 HP",level.lifeNotice());
                level.update(.7f,0,0,false);
                assertEquals("",level.lifeNotice());
            }
        }
    }

    @Test void fullHealthKeepsLifeForLaterAndLeavingDoesNotMissIt() {
        GameLevel level = new GameLevel(corridor("lifePickup"));
        level.update(.01f,1,0,false);
        assertEquals("HP FULL",level.lifeNotice());
        assertEquals(1,level.lives().size());
        level.player().takeDamage(1);
        level.update(.016f,-1,0,true);
        assertEquals(3,level.player().getHealth());
        assertTrue(level.lives().isEmpty());
    }

    @Test void simultaneousDamageAndPickupReportHealingWithoutWaiting() {
        GameLevel level = new GameLevel(corridor("enemy"));
        level.player().setPosition(18,18);
        level.update(1f/60,0,0,false);
        assertEquals(3,level.player().getHealth());
        assertEquals("+1 HP",level.lifeNotice());
        assertTrue(level.lives().isEmpty());
    }

    @Test void diagonalThroughWallCornerDoesNotCollect() {
        GameLevel level = new GameLevel(corridor("corner"));
        level.player().takeDamage(1);
        level.player().setPosition(5,5);
        level.update(0,0,0,false);
        assertEquals(2,level.player().getHealth());
    }

    @Test void noStaleSearchState() {
        EnemyAI ai = new EnemyAI(corridor("key"));
        assertArrayEquals(new int[]{2,1},ai.findNextStep(1,1,3,1));
        assertArrayEquals(new int[]{2,1},ai.findNextStep(3,1,1,1));
        assertArrayEquals(new int[]{1,1},ai.findNextStep(1,1,1,1));
        assertNull(ai.findNextStep(1,1,4,1));
    }

    @Test void diagonalSlidesFlushAgainstWallAtDifferentFrameRates() {
        for(int fps:new int[]{15,30,60,144}) {
            GameLevel level=new GameLevel(corridor("key"));
            for(int i=0;i<fps/5;i++) level.update(1f/fps,1,1,false);
            assertEquals(27f,level.player().getY()+6,.001f);
            assertTrue(level.player().getX()>12);
        }
    }
}
