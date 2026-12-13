package com.azset.mazerunner;

import com.azset.mazerunner.collision.CollisionSystem;
import com.azset.mazerunner.map.GameMap;
import com.azset.mazerunner.model.Player;
import org.junit.jupiter.api.Test;
import java.util.Properties;
import static org.junit.jupiter.api.Assertions.*;

class CornerTest {
    // A single central obstacle with one-tile passages on either side.
    private GameMap board(boolean locked) {
        Properties data = new Properties();
        data.setProperty("width", "5");
        data.setProperty("height", "5");
        data.setProperty("tileSize", "16");
        for (int y=0; y<5; y++) {
            for (int x=0; x<5; x++) {
                int tile = x==0 || x==4 || y==0 || y==4 ? 1 : 0;
                if (x==2 && y==2) tile = locked ? 3 : 1;
                data.setProperty(x+","+y, Integer.toString(tile));
            }
        }
        data.setProperty("0,1","2");
        if (locked) data.setProperty("key","1,3");
        else data.setProperty("4,1","3");
        return new GameMap(data);
    }

    @Test
    void turnsPastCornersInBothDirectionsWithoutCrossingWall() {
        GameMap map = board(false);
        for (boolean horizontal : new boolean[]{true,false}) {
            for (int sign : new int[]{-1,1}) {
                for (int side : new int[]{-1,1}) {
                    for (boolean sprint : new boolean[]{false,true}) {
                        GameLevel level = new GameLevel(map);
                        Player p = level.player();
                        float start = 40 - 14*sign, lane = 40 + 10*side;
                        p.setPosition((horizontal ? start : lane)-6, (horizontal ? lane : start)-6);
                        for (int i=0; i<12; i++) {
                            level.update(1f/60, horizontal ? sign : 0, horizontal ? 0 : sign, sprint);
                            assertFalse(new CollisionSystem(map).isColliding(p));
                        }
                        assertTrue(sign*((horizontal ? p.getX() : p.getY())+6-40)>0);
                    }
                }
            }
        }
    }

    @Test
    void directPressureCannotBypassWallOrLockedPort() {
        for (boolean locked : new boolean[]{false,true}) {
            GameLevel level = new GameLevel(board(locked));
            level.player().setPosition(18,34);
            level.update(.6f,1,0,true);
            assertTrue(level.player().getX()+11<=32);
            assertEquals(34f,level.player().getY());
            assertFalse(level.isComplete());
        }
    }
}
