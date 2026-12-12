
package com.azset.mazerunner.model;

import com.azset.mazerunner.collision.BoxCollider;

public class Key extends GameObject {

    private final BoxCollider hitbox;

    public Key(float x, float y, float size) {
        super(x, y, size, size);

        float hitboxSize = size * 0.7f;
        float offset = (size - hitboxSize) / 2f;

        this.hitbox = new BoxCollider(
                x + offset,
                y + offset,
                hitboxSize,
                hitboxSize
        );
    }

    @Override
    public void update(float delta) {

    }

    public BoxCollider getHitbox() {
        return hitbox;
    }
}
