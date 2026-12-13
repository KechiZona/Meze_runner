package com.azset.mazerunner;

import com.azset.mazerunner.map.GameMap;
import com.azset.mazerunner.map.CircuitBoard;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.Input.Buttons;
import com.azset.mazerunner.map.MapLoader;
import com.azset.mazerunner.map.MapRenderer;
import com.azset.mazerunner.model.EnemyRenderer;
import com.azset.mazerunner.model.Player;
import com.badlogic.gdx.Game;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input.Keys;
import com.badlogic.gdx.InputAdapter;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.utils.ScreenUtils;
import com.badlogic.gdx.utils.viewport.FitViewport;

public class MazeRunnerGame extends Game {
    static final int LEVEL_COUNT = 3;
    private final OrthographicCamera cam = new OrthographicCamera();
    private final FitViewport viewport = new FitViewport(960, 540, cam);
    private final CircuitBoard[] boards = new CircuitBoard[LEVEL_COUNT];
    private final Vector2 cursor = new Vector2();
    private float zoom = 1;
    private int hovered, selected = 1;
    private String draft;
    private SpriteBatch batch;
    private Texture playerTexture;
    private EnemyRenderer enemyRenderer;
    private MapRenderer mapRenderer;
    private GameOverlay overlay;
    private GameLevel level;
    private int number = 1;

    @Override
    public void create() {
        batch = new SpriteBatch();
        playerTexture = new Texture(Gdx.files.internal("maze_runner_sprites/assets/player1.png"));
        mapRenderer = new MapRenderer(batch);
        enemyRenderer = new EnemyRenderer();
        MapLoader loader = new MapLoader();
        boards[0] = new CircuitBoard(loader.load("maps/level1.properties"), "I/O Port", "37eacb");
        boards[1] = new CircuitBoard(loader.load("maps/level2.properties"), "RAM Bus", "ffaf56");
        boards[2] = new CircuitBoard(loader.load("maps/level3.properties"), "Core Lock", "a9e97e");
        prefs=Gdx.app.getPreferences("MazeRunner.local");
        records=new RunRecords(prefs);
        alias=prefs.getString("alias","CYAN_CORE");
        audio=new GameAudio(prefs);
        overlay = new GameOverlay(batch, boards);
        Gdx.input.setInputProcessor(new InputAdapter() {
            @Override
            public boolean keyTyped(char ch) {
                if (draft == null) return false;
                if (ch == '\b' && !draft.isEmpty()) draft = draft.substring(0, draft.length()-1);
                char c = Character.toUpperCase(ch);
                if (draft.length()<12 && ((c>='A' && c<='Z') || (c>='0' && c<='9') || c=='_'))
                    draft += c;
                return true;
            }

            @Override
            public boolean scrolled(float amountX, float amountY) {
                if(mode!=Mode.PLAY) return false;
                zoom = MathUtils.clamp(zoom + amountY * 0.1f, 0.45f, 1f);
                return true;
            }
        });
    }

    public boolean isWin() {
        return level != null && level.isComplete();
    }

    private void start(int selected) {
        mode=Mode.PLAY;
        number = selected;
        level = new GameLevel(boards[number-1].map);
        zoom = 1f;
    }

    private int held(int key, int alternate) {
        return Gdx.input.isKeyPressed(key) || Gdx.input.isKeyPressed(alternate) ? 1 : 0;
    }

    enum Mode { MENU, SELECT, SETTINGS, PLAY, PAUSE, WON, LOST, RANKS }
    private Mode mode = Mode.MENU;
    private Mode settingsOrigin = Mode.MENU;
    private int windowWidth=1280, windowHeight=720;
    private RunRecords records;
    private GameAudio audio;
    private com.badlogic.gdx.Preferences prefs;
    private String alias;

    private boolean pressed(int key) { return Gdx.input.isKeyJustPressed(key); }

    private void saveName() {
        if (draft.isEmpty()) return;
        alias = draft;
        prefs.putString("alias",alias).flush();
        draft = null;
    }

    private void menu() {
        mode=Mode.MENU;
        level=null;
    }

    private void handleInput() {
        cursor.set(Gdx.input.getX()-viewport.getScreenX(),
                Gdx.graphics.getHeight()-Gdx.input.getY()-viewport.getScreenY());
        cursor.scl(960f/viewport.getScreenWidth(),540f/viewport.getScreenHeight());
        hovered = mode==Mode.SELECT ? overlay.hit(cursor.x,cursor.y) : 0;
        GameOverlay.Control button=overlay.buttonAt(mode,cursor.x,cursor.y);
        GameOverlay.Control action=Gdx.input.isButtonJustPressed(Buttons.LEFT)?button:null;
        boolean esc=pressed(Keys.ESCAPE), enter=pressed(Keys.ENTER);
        if (draft != null) {
            if (esc || action==GameOverlay.Control.DONE) draft=null;
            else if (enter || action==GameOverlay.Control.NAME) saveName();
            return;
        }
        if(action!=null || esc || enter || pressed(Keys.P) || pressed(Keys.R)) audio.click();
        if(action==GameOverlay.Control.RETURN || action==GameOverlay.Control.BACK || action==GameOverlay.Control.HOME) {
            menu();
            return;
        }
        if(action==GameOverlay.Control.OPTIONS || action==GameOverlay.Control.PAUSE_OPTIONS) {
            settingsOrigin=mode;
            mode=Mode.SETTINGS;
            return;
        }
        switch(mode) {
            case SETTINGS -> {
                if(esc || action==GameOverlay.Control.DONE) mode=settingsOrigin;
                else if(pressed(Keys.N) || action==GameOverlay.Control.NAME) draft="";
                else if(action==GameOverlay.Control.SFX) audio.toggleEffects();
                else if(action==GameOverlay.Control.MUSIC) audio.toggleMusic();
                else if(action==GameOverlay.Control.FULL) {
                    if(Gdx.graphics.isFullscreen()) Gdx.graphics.setWindowedMode(windowWidth,windowHeight);
                    else {
                        windowWidth=Gdx.graphics.getWidth();
                        windowHeight=Gdx.graphics.getHeight();
                        Gdx.graphics.setFullscreenMode(Gdx.graphics.getDisplayMode());
                    }
                }
            }
            case MENU -> {
                if(esc || action==GameOverlay.Control.EXIT) Gdx.app.exit();
                else if(enter || action==GameOverlay.Control.START) mode=Mode.SELECT;
                else if(pressed(Keys.L) || action==GameOverlay.Control.RANK) mode=Mode.RANKS;
                else for(int i=1;i<=LEVEL_COUNT;i++) if(pressed(Keys.NUM_0+i)) start(i);
            }
            case SELECT -> {
                if(esc || action==GameOverlay.Control.CANCEL) menu();
                else if(enter || action==GameOverlay.Control.LAUNCH) start(selected);
                else if(hovered>0 && Gdx.input.isButtonJustPressed(Buttons.LEFT)) {
                    selected=hovered;
                    audio.click();
                } else if(pressed(Keys.LEFT)) selected=Math.max(1,selected-1);
                else if(pressed(Keys.RIGHT)) selected=Math.min(LEVEL_COUNT,selected+1);
                else for(int i=1;i<=LEVEL_COUNT;i++) if(pressed(Keys.NUM_0+i)) selected=i;
            }
            case RANKS -> { if(esc || enter || pressed(Keys.L)) menu(); }
            case PAUSE -> {
                if(esc || enter || pressed(Keys.P) || action==GameOverlay.Control.RESUME) mode=Mode.PLAY;
                else if(pressed(Keys.R) || action==GameOverlay.Control.RESTART) start(number);
                else if(pressed(Keys.M)) menu();
            }
            case WON, LOST -> {
                if(esc) menu();
                else if(pressed(Keys.R)) start(number);
                else if(enter || action==GameOverlay.Control.PRIMARY) {
                    if(mode==Mode.LOST) start(number);
                    else if(number<LEVEL_COUNT) start(number+1);
                    else mode=Mode.RANKS;
                }
            }
            case PLAY -> {
                if(esc || pressed(Keys.P)) mode=Mode.PAUSE;
                else if(pressed(Keys.R)) start(number);
                else {
                    int dx=held(Keys.D, Keys.RIGHT)-held(Keys.A, Keys.LEFT);
                    int dy=held(Keys.W, Keys.UP)-held(Keys.S, Keys.DOWN);
                    level.update(Math.min(.1f,Gdx.graphics.getDeltaTime()),dx,dy,held(Keys.SHIFT_LEFT,Keys.SHIFT_RIGHT)!=0);
                    if(level.isComplete() || level.player().isDead()) {
                        mode=level.isComplete()?Mode.WON:Mode.LOST;
                        audio.finish(mode==Mode.WON);
                        if(mode==Mode.WON) records.add(alias,level.score(),number);
                    }
                }
            }
        }
    }

    @Override
    public void render() {
        handleInput();
        audio.update(mode,level);
        ScreenUtils.clear(0.035f, 0.055f, 0.105f, 1);
        viewport.apply();
        if (mode==Mode.PLAY) {
            drawWorld();
        }
        overlay.draw(level,number,hovered,selected,mode,records,audio,alias,draft);
    }

    private void drawWorld() {
        GameMap map = level.map();
        Player player = level.player();
        float mapWidth = map.getWidth() * map.getTileSize();
        float mapHeight = map.getHeight() * map.getTileSize();
        cam.zoom = Math.max(mapWidth/922f, mapHeight/464f) * zoom;
        float halfWidth = Math.min(mapWidth, cam.viewportWidth * cam.zoom) / 2;
        float halfHeight = Math.min(mapHeight, 484 * cam.zoom) / 2;
        cam.position.set(
                MathUtils.clamp(player.getX() + player.getWidth() / 2, halfWidth, mapWidth - halfWidth),
                MathUtils.clamp(player.getY() + player.getHeight() / 2, halfHeight, mapHeight - halfHeight) + 24 * cam.zoom,
                0);
        cam.update();
        batch.setProjectionMatrix(cam.combined);
        batch.begin();
        mapRenderer.render(level,boards[number-1]);
        enemyRenderer.render(batch, level.enemies());
        if (player.isInvulnerable() && ((int)(level.elapsedSeconds()*8) % 2 == 0)) {
            batch.setColor(1,1,1,.48f);
        }
        batch.draw(playerTexture, player.getX(), player.getY(), player.getWidth(), player.getHeight());
        batch.setColor(com.badlogic.gdx.graphics.Color.WHITE);
        batch.end();
    }

    @Override
    public void resize(int width, int height) {
        viewport.update(width, height, true);
    }

    @Override
    public void dispose() {
        Gdx.input.setInputProcessor(null);
        for (CircuitBoard board : boards) board.dispose();
        mapRenderer.dispose();
        playerTexture.dispose();
        enemyRenderer.dispose();
        audio.dispose();
        overlay.dispose();
        batch.dispose();
    }
}
