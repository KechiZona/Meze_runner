
package com.azset.mazerunner.model;

import java.util.Iterator;

public class KeyCollision {

    public static boolean touches(Player p, float x, float y, float w, float h) {
        return p.getX() <= x + w && p.getX() + p.getWidth() >= x
            && p.getY() <= y + h && p.getY() + p.getHeight() >= y;
    }

    public static void checkCollisions(
            Player player,
            KeyManager keyManager) {

        if (player.hasKey()) {
            return;
        }

        Iterator<Key> iterator =
                keyManager.getKeys().iterator();

        while (iterator.hasNext()) {

            Key key = iterator.next();

            if (touches(player, key.getX(), key.getY(), key.getWidth(), key.getHeight())) {

                player.collectKey();

                iterator.remove();

                break;
            }
        }
    }
}
