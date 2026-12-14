package com.pilot.slot;

import com.badlogic.gdx.*;
import com.badlogic.gdx.graphics.*;
import com.badlogic.gdx.graphics.g2d.*;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.*;
import com.badlogic.gdx.scenes.scene2d.utils.ScissorStack;
import com.badlogic.gdx.utils.viewport.FitViewport;
import com.badlogic.gdx.Preferences;
import com.pilot.slot.MultiLineMatchEngine.*;

public class PilotSlotApp extends ApplicationAdapter {
    private static final int COLS = 5, ROWS = 3, LINES = 20;
    private static final long BET_PER_LINE = 10;
    private static final float CELL_W = 180, CELL_H = 150, X0 = 190, Y0 = 160;
    private static final float[] FEED_AT = {0.47f, 0.72f, 0.97f, 1.22f, 1.47f};
    private static final Color[] SYMBOL_COLORS = {
        new Color(0xbf3340ff), new Color(0x3373bfff), new Color(0x408c59ff),
        new Color(0xd9a61aff), new Color(0x8c33bfff)
    };
    private static final Color[] LINE_COLORS = {
        Color.GOLD, Color.CYAN, Color.MAGENTA, Color.LIME, Color.ORANGE, Color.PINK
    };

    private FitViewport viewport;
    private ShapeRenderer shapes;
    private SpriteBatch batch;
    private BitmapFont font;
    private MultiLineMatchEngine engine;
    private final Rectangle clip = new Rectangle(X0, Y0, COLS * CELL_W, ROWS * CELL_H);
    private final Rectangle scissors = new Rectangle();
    private final Symbol[][] grid = new Symbol[COLS][ROWS];
    private final Symbol[] top = new Symbol[COLS];
    private final float[] offset = new float[COLS], landedAt = new float[COLS];
    private final int[] fed = new int[COLS];
    private SpinResult pending, settled;
    private long balance = 5000;
    private Preferences preferences;
    private static final Rectangle SPIN_BUTTON = new Rectangle(500, 28, 280, 86);
    private float spinTime, winTime;

    @Override
    public void create() {
        viewport = new FitViewport(1280, 720);
        shapes = new ShapeRenderer();
        batch = new SpriteBatch();
        font = new BitmapFont();
        font.getData().setScale(2);
        engine = new MultiLineMatchEngine();
        preferences = Gdx.app.getPreferences("pilot-slot-save");
        balance = Math.max(0L, preferences.getLong("balance", 5000L));
        for (int c = 0; c < COLS; c++) {
            top[c] = Symbol.values()[c % 3];
            for (int r = 0; r < ROWS; r++) grid[c][r] = Symbol.values()[(c + r) % 3];
        }
    }

    private void spin() {
        long cost = BET_PER_LINE * LINES;
        if (pending != null || balance < cost) return;
        balance -= cost;
        saveBalance();
        pending = engine.spin(BET_PER_LINE, LINES);
        settled = null;
        spinTime = winTime = 0;
        for (int c = 0; c < COLS; c++) { fed[c] = 0; landedAt[c] = -1; }
    }

    private void update(float dt) {
        if (pending == null) { winTime += dt; return; }
        spinTime += dt;
        boolean moving = false;
        for (int c = 0; c < COLS; c++) {
            if (landedAt[c] < 0) {
                moving = true;
                float next = offset[c] + 1800 * dt;
                while (next >= CELL_H && landedAt[c] < 0) {
                    next -= CELL_H;
                    for (int r = ROWS - 1; r > 0; r--) grid[c][r] = grid[c][r - 1];
                    grid[c][0] = top[c];
                    top[c] = Symbol.values()[MathUtils.random(4)];
                    if (fed[c] == ROWS) {
                        landedAt[c] = spinTime;
                        next = 0;
                    } else if (spinTime >= FEED_AT[c]) {
                        top[c] = pending.grid[c][ROWS - 1 - fed[c]++];
                    }
                }
                offset[c] = next;
            } else {
                float t = spinTime - landedAt[c];
                if (t < 0.15f) {
                    moving = true;
                    offset[c] = MathUtils.sin(t / 0.15f * MathUtils.PI) * 22;
                } else offset[c] = 0;
            }
        }
        if (!moving) {
            settled = pending;
            pending = null;
            balance += settled.totalWin;
            saveBalance();
            winTime = 0;
        }
    }

    private void saveBalance() {
        if (preferences != null) {
            preferences.putLong("balance", balance);
            preferences.flush();
        }
    }

    private void processInput() {
        if (Gdx.input.isKeyJustPressed(Input.Keys.SPACE)) {
            spin();
            return;
        }
        if (Gdx.input.justTouched()) {
            Vector2 point = new Vector2(Gdx.input.getX(), Gdx.input.getY());
            viewport.unproject(point);
            if (SPIN_BUTTON.contains(point)) spin();
        }
    }

    @Override
    public void render() {
        processInput();
        update(Gdx.graphics.getDeltaTime());
        clearScreen();
        viewport.apply();
        shapes.setProjectionMatrix(viewport.getCamera().combined);
        batch.setProjectionMatrix(viewport.getCamera().combined);
        drawReels();
        drawWin();
        drawHud();
    }

    private void clearScreen() {
        Gdx.gl.glClearColor(0.08f, 0.09f, 0.13f, 1);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);
    }

    private void drawReels() {
        shapes.begin(ShapeRenderer.ShapeType.Filled);
        shapes.setColor(0.14f, 0.16f, 0.22f, 1);
        shapes.rect(X0 - 10, Y0 - 10, clip.width + 20, clip.height + 20);
        shapes.end();
        viewport.calculateScissors(batch.getTransformMatrix(), clip, scissors);
        if (!ScissorStack.pushScissors(scissors)) return;
        shapes.begin(ShapeRenderer.ShapeType.Filled);
        for (int c = 0; c < COLS; c++)
            for (int r = -1; r < ROWS; r++) {
                shapes.setColor(SYMBOL_COLORS[symbol(c, r).ordinal()]);
                shapes.rect(X0 + c * CELL_W + 8, cellY(c, r) + 8, CELL_W - 16, CELL_H - 16);
            }
        shapes.end();
        batch.begin();
        font.setColor(Color.WHITE);
        for (int c = 0; c < COLS; c++)
            for (int r = -1; r < ROWS; r++)
                font.draw(batch, symbol(c, r).name(), X0 + c * CELL_W + 30, cellY(c, r) + CELL_H / 2 + 10);
        batch.end();
        ScissorStack.popScissors();
    }

    private Symbol symbol(int c, int r) { return r < 0 ? top[c] : grid[c][r]; }

    private float cellY(int c, int r) { return Y0 + (ROWS - 1 - r) * CELL_H - offset[c]; }

    private void drawWin() {
        if (settled == null || settled.lineWins.isEmpty()) return;
        LineWin win = settled.lineWins.get((int) (winTime / 1.2f) % settled.lineWins.size());
        shapes.begin(ShapeRenderer.ShapeType.Filled);
        if (win.lineIndex < 0) {
            shapes.setColor(Color.GOLD);
            for (int c = 0; c < COLS; c++)
                for (int r = 0; r < ROWS; r++)
                    if (grid[c][r] == Symbol.SCATTER) frame(X0 + c * CELL_W + 8, cellY(c, r) + 8);
        } else {
            int[] line = MultiLineMatchEngine.PAYLINES_20[win.lineIndex];
            shapes.setColor(LINE_COLORS[win.lineIndex % LINE_COLORS.length]);
            for (int c = 0; c < win.matchCount - 1; c++)
                shapes.rectLine(X0 + (c + 0.5f) * CELL_W, cellY(c, line[c]) + CELL_H / 2,
                        X0 + (c + 1.5f) * CELL_W, cellY(c + 1, line[c + 1]) + CELL_H / 2, 8);
        }
        shapes.end();
    }

    private void frame(float x, float y) {
        float w = CELL_W - 16, h = CELL_H - 16, t = 6;
        shapes.rect(x, y, w, t);
        shapes.rect(x, y + h - t, w, t);
        shapes.rect(x, y, t, h);
        shapes.rect(x + w - t, y, t, h);
    }

    private void drawHud() {
        shapes.begin(ShapeRenderer.ShapeType.Filled);
        shapes.setColor(pending != null ? Color.DARK_GRAY : (balance >= BET_PER_LINE * LINES ? Color.valueOf("267A63") : Color.DARK_GRAY));
        shapes.rect(SPIN_BUTTON.x, SPIN_BUTTON.y, SPIN_BUTTON.width, SPIN_BUTTON.height);
        shapes.end();
        batch.begin();
        font.setColor(Color.WHITE);
        font.draw(batch, "COINS: " + balance, 60, 80);
        font.draw(batch, "BET: " + BET_PER_LINE * LINES + " (" + LINES + " LINES)", 440, 80);
        font.draw(batch, "WIN: " + (settled == null ? 0 : settled.totalWin), 920, 80);
        font.draw(batch, pending != null ? "SPINNING" : "SPIN", SPIN_BUTTON.x + 92, SPIN_BUTTON.y + 54);
        font.setColor(Color.CYAN);
        String msg = pending != null ? "SPINNING..."
                : balance < BET_PER_LINE * LINES ? "NOT ENOUGH COINS" : "PRESS SPACE OR TAP SPIN";
        font.draw(batch, msg, 440, 675);
        batch.end();
    }

    @Override
    public void resize(int width, int height) { viewport.update(width, height, true); }

    @Override
    public void dispose() {
        shapes.dispose();
        batch.dispose();
        font.dispose();
    }
}
