package com.azset.mazerunner.map;

import com.azset.mazerunner.GameLevel;
import com.azset.mazerunner.model.Key;
import com.azset.mazerunner.model.KeyRenderer;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.utils.Disposable;

public class MapRenderer implements Disposable {
    private static final String ROOT = "maze_runner_sprites/assets/";
    private final Texture openExit = new Texture(Gdx.files.internal(ROOT + "tile_exit_open.png"));
    private final Texture lockedExit = new Texture(Gdx.files.internal(ROOT + "tile_exit_locked.png"));
    private final Texture life = new Texture(Gdx.files.internal(ROOT + "life_pickup.png"));
    private final KeyRenderer keys = new KeyRenderer();
    private final Texture halo;
    private final SpriteBatch batch;
    private float clock;

    public MapRenderer(SpriteBatch batch) {
        this.batch = batch;
        Pixmap p = new Pixmap(64,64,Pixmap.Format.RGBA8888);
        for (int i=0;i<64;i++) {
            for (int j=0;j<64;j++) {
                float a = Math.max(0,1-(float)Math.hypot(i-31.5,j-31.5)/32);
                p.setColor(1,1,1,a*a);
                p.drawPixel(i,j);
            }
        }
        halo = new Texture(p);
        p.dispose();
    }

    private void glow(float x,float y,float size, Color color) {
        batch.setColor(color);
        batch.draw(halo,x-size/2,y-size/2,size,size);
        batch.setColor(Color.WHITE);
    }

    public void render(GameLevel level, CircuitBoard board) {
        GameMap map = level.map();
        int size = map.getTileSize();
        clock += Gdx.graphics.getDeltaTime();
        float pulse = 3f + 0.35f * (float)Math.sin(clock*4);
        batch.draw(board.texture,0,0,map.getWidth()*size,map.getHeight()*size);
        int x=board.exitX*size, y=(map.getHeight()-1-board.exitY)*size;
        glow(x+size/2f,y+size/2f,pulse*size,level.exitOpen()?Color.GREEN:Color.ORANGE);
        batch.draw(level.exitOpen()?openExit:lockedExit,x,y,size,size);
        for (Key key : level.keys().getKeys()) {
            glow(key.getX()+key.getWidth()/2,key.getY()+key.getHeight()/2,pulse*size,Color.GOLD);
        }
        keys.render(batch,level.keys());
        for (int[] item : level.lives()) {
            float cx=(item[0]+.5f)*size, cy=(map.getHeight()-.5f-item[1])*size;
            glow(cx,cy,size*2,Color.PINK);
            batch.draw(life,cx-6,cy-6,12,12);
        }
        glow(level.player().getX()+6,level.player().getY()+6,pulse*size,Color.CYAN);
    }

    @Override public void dispose() {
        openExit.dispose();
        lockedExit.dispose();
        keys.dispose();
        life.dispose();
        halo.dispose();
    }
}
