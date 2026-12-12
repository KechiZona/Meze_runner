
package com.azset.mazerunner.model;

import java.util.Iterator;

public class KeyCollision {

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

            if (player.getHitbox().overlaps(key.getHitbox())) {

                player.collectKey();

                iterator.remove();

                System.out.println("KEY COLLECTED!");

                break;
            }
        }
    }
}
