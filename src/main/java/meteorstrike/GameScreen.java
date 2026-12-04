package meteorstrike;

import javafx.animation.AnimationTimer;
import javafx.animation.FadeTransition;
import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.ParallelTransition;
import javafx.animation.PauseTransition;
import javafx.animation.ScaleTransition;
import javafx.animation.Timeline;
import javafx.animation.TranslateTransition;
import javafx.geometry.Bounds;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Group;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Label;
import javafx.scene.effect.ColorAdjust;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Ellipse;
import javafx.scene.shape.Line;
import javafx.scene.shape.Polygon;
import javafx.scene.shape.Rectangle;
import javafx.util.Duration;
import meteorstrike.logic.Asteroid;
import meteorstrike.logic.AsteroidSize;
import meteorstrike.logic.Boss;
import meteorstrike.logic.GameLoop;
import meteorstrike.logic.GameState;
import meteorstrike.logic.Level;
import meteorstrike.logic.LevelSummary;
import meteorstrike.logic.Planet;
import meteorstrike.logic.PowerUp;
import meteorstrike.logic.PowerUpInventory;
import meteorstrike.logic.Score;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * Gameplay screen. All the rules live in {@link GameLoop} (spawning, falling, typing, power-ups, the boss,
 * win and lose); this class only draws what the loop reports and passes key presses to it.
 *
 * <p>Each frame the AnimationTimer calls {@link GameLoop#tick(double)}, then matches the loop's asteroids to
 * on-screen word chips, plays effects for anything that changed (explosions, shield hits, boss attacks) and
 * updates the HUD. Typed keys go to {@link GameLoop#handleKey(char)}: letters type, 1 to 3 use a power-up,
 * 0 pauses. When the loop reports LEVEL_CLEARED or GAME_OVER the attempt is saved with
 * {@link meteorstrike.logic.LevelSaver}.</p>
 *
 * @author Lance Zou
 * @author Sahaib Rakhra
 */
final class GameScreen {
    /** CSS for the black drop shadow under HUD text. */
    private static final String SHADOW = "-fx-effect:dropshadow(three-pass-box,black,0,1,2,2);";
    /** CSS for the large white text in the bottom status bar. */
    private static final String STATUS_TEXT = "-fx-font-size:24px;-fx-font-weight:bold;-fx-text-fill:white;" + SHADOW;

    /** Fill for a lost shield segment (one shared colour, so the HUD isn't marked changed every frame). */
    private static final Color SHIELD_EMPTY = Color.web("#000000", 0.35);

    /** Gap kept between the bottom of the play field and the line where asteroids hit the planet. */
    private static final double PLANET_LINE_GAP = 10;

    /**
     * Chips are layered by how low they are: an asteroid lower on screen (closer to the planet) is drawn on
     * top of the ones above it. Effects (explosions, floating text) keep view order 0 so they stay on top of
     * every chip, and the boss sits behind them all.
     */
    private static final double CHIP_LAYER = 100_000, BOSS_LAYER = 1_000_000;

    /** One asteroid on screen (a rock with its word), drawn for one back-end asteroid. */
    /** One asteroid on screen (a rock with its word), drawn for one back-end asteroid. */
    private static final class Chip {
        /** The node added to the play field. */
        StackPane node;
        /** Draws the rock and its word. */
        AsteroidSprite sprite;
        /** True while this is the asteroid being typed. */
        boolean targeted;
        /** How many typed letters are drawn, so the sprite is only repainted when it changes. */
        int typedShown = -1;
        /** Centre of the chip on screen, for explosions and floating text. */
        double cx, cy;
    }

    /** The level being played and the difficulty index. */
    private final int level, diff;
    /** The play field the asteroids and effects are drawn on. */
    private final Pane field = new Pane();
    /** The chip drawn for each back-end asteroid. */
    private final Map<Asteroid, Chip> chips = new IdentityHashMap<>();
    /** HUD score. */
    private final Label scoreL = Ui.lbl("", 20, Ui.YELLOW, true);
    /** HUD progress: asteroids destroyed, or the boss's health. */
    private final Label progL = Ui.lbl("", 18, "white", true);
    /** Shows the letters typed so far on the target word. */
    private final Label inputL = new Label("");
    /** Status bar shield text. */
    private final Label shieldL = new Label("");
    /** Holds the shield segments. */
    private final HBox shieldBar = new HBox(5);
    /** One rectangle per shield bar. */
    private Rectangle[] shieldSeg = new Rectangle[0];
    /** Status bar typing speed. */
    private final Label wpmL = new Label("WPM 0");
    /** Holds the three power-up icons. */
    private final HBox powBox = new HBox(16);
    /** Status bar background, coloured by shield level. */
    private final Rectangle statusBg = new Rectangle();
    /** The twinkling stars over the sky. */
    private final Circle[] twinkle = new Circle[28];
    /** How fast each star twinkles. */
    private final double[] twSpeed = new double[28];
    /** Random numbers for stars, rock pictures and the boss shape. */
    private final Random rnd = new Random();
    /** The Slow Time countdown label, or null when Slow Time is off. */
    private Label slowTimer;
    /** The power-up state last drawn, so the icons are only rebuilt when it changes. */
    private String powState = "";
    /** Whether the level is paused, and whether it has ended. */
    private boolean paused, over;
    /** The shield, Grapeshot blasts and free Mega Blasts last seen, to spot changes each frame. */
    private int lastShield, blastsSeen, pitySeen;
    /** The game rules for this level, created once the play field has its size. */
    private GameLoop loop;
    /** The planet the loop damages. */
    private Planet planetLogic;
    /** The planet surface, flashed when it is hit. */
    private Node planet;
    /** The astronaut mascot above the planet. */
    private Sprites.Astro astro;
    /** Runs one game frame per screen refresh. */
    private AnimationTimer timer;
    /** The boss drawing, or null until the boss fight starts. */
    private Group bossNode;
    /** The boss's health bar fill. */
    private Rectangle bossHp;
    /** The boss's name and health text. */
    private Label bossHpL;
    /** The boss's attack countdown text. */
    private Label bossTimerL;

    /**
     * Creates the screen for one level.
     *
     * @param level the level to play, 0 for the tutorial
     * @param diff  the difficulty index (0 Easy, 1 Normal, 2 Hardcore)
     */
    GameScreen(int level, int diff) {
        this.level = level;
        this.diff = diff;
    }

    /**
     * Builds the gameplay screen: sky, HUD, play field, typing strip, planet and status bar.
     *
     * @return the screen
     */
    Parent view() {
        int art = GameData.art(level);
        // night sky + twinkling stars
        Pane sky = new Pane(GameData.tinted(Sprites.sky(art, Ui.W, Ui.H, true), level));
        Pane tw = new Pane();
        tw.setMouseTransparent(true);
        for (int i = 0; i < twinkle.length; i++) {
            twinkle[i] = new Circle(1.6 + rnd.nextDouble() * 1.6, Color.WHITE);
            twinkle[i].setCenterX(rnd.nextDouble() * Ui.W);
            twinkle[i].setCenterY(rnd.nextDouble() * Ui.H * 0.75);
            twSpeed[i] = 0.8 + rnd.nextDouble() * 2.2;
            tw.getChildren().add(twinkle[i]);
        }

        // top HUD
        String title = level == Level.TUTORIAL_LEVEL
                ? "TUTORIAL · YOUR SHIELD CAN'T BREAK HERE"
                : "LEVEL " + level + " · " + GameData.name(level).toUpperCase() + " · " + Main.DIFFS[diff].toUpperCase()
                        + (level == Level.MAX_LEVEL ? " · BOSS" : "");
        Label lv = Ui.lbl(title, 20, "white", true);
        Region sp = new Region();
        HBox.setHgrow(sp, Priority.ALWAYS);
        HBox hud = new HBox(28, lv, sp, progL, scoreL, Ui.btn("PAUSE", Ui.RED, "white", 120, 38, this::pause));
        hud.setAlignment(Pos.CENTER_LEFT);
        hud.setPadding(new Insets(10, 20, 10, 20));
        hud.setStyle("-fx-background-color:rgba(10,10,10,0.85);-fx-border-color:" + Ui.RED + ";-fx-border-width:0 0 4 0;");

        Rectangle clip = new Rectangle();
        clip.widthProperty().bind(field.widthProperty());
        clip.heightProperty().bind(field.heightProperty());
        field.setClip(clip);

        // typing strip
        inputL.setMinHeight(42);
        inputL.setPrefWidth(340);
        inputL.setMaxWidth(340);
        inputL.setAlignment(Pos.CENTER);
        inputL.setStyle("-fx-font-family:Monospaced;-fx-font-size:24px;-fx-font-weight:bold;-fx-text-fill:white;"
                + "-fx-background-color:rgba(10,10,10,0.8);-fx-border-color:white;-fx-border-width:3;");

        // planet surface (changes per level) with the floating astronaut above it
        astro = Sprites.astro(0.36, false, 12);                      // floating astronaut, leaning toward the action
        Pane planetPane = Sprites.groundScene(art, Ui.W, 130, astro);
        GameData.tinted(planetPane.getChildren().get(0), level);     // tint the ground only, not the astronaut
        planet = planetPane;

        // bottom status bar: full width, colour = shield level
        shieldL.setStyle(STATUS_TEXT);
        wpmL.setStyle(STATUS_TEXT);
        Region sp2 = new Region();
        HBox.setHgrow(sp2, Priority.ALWAYS);
        shieldBar.setAlignment(Pos.CENTER_LEFT);
        HBox shieldBox = new HBox(14, shieldL, shieldBar);
        shieldBox.setAlignment(Pos.CENTER_LEFT);
        HBox content = new HBox(40, shieldBox, powBox, sp2, wpmL);
        content.setAlignment(Pos.CENTER_LEFT);
        content.setPadding(new Insets(0, 26, 0, 26));
        content.setMaxWidth(Double.MAX_VALUE);
        StackPane statusBar = new StackPane(statusBg, content);
        statusBg.setManaged(false);
        statusBg.widthProperty().bind(statusBar.widthProperty());
        statusBg.heightProperty().bind(statusBar.heightProperty());
        statusBg.setFill(Ui.shieldColor(5));
        statusBar.setMinHeight(64);
        statusBar.setPrefHeight(64);
        statusBar.setMaxHeight(64);
        statusBar.setStyle("-fx-border-color:" + Ui.BLACK + ";-fx-border-width:4 0 0 0;");

        VBox bottom = new VBox(inputL, planetPane, statusBar);
        bottom.setAlignment(Pos.CENTER);
        VBox.setMargin(inputL, new Insets(0, 0, 8, 0));

        BorderPane root = new BorderPane();
        root.setTop(hud);
        root.setCenter(field);
        root.setBottom(bottom);

        planetLogic = new Planet(GameData.PLANET_SHIELD);
        lastShield = planetLogic.getCurrentShield();
        buildShieldBar(planetLogic.getMaxShield());
        refresh();
        return new StackPane(sky, tw, root);
    }

    /**
     * Creates the game loop once the play field has its real size (after the first layout pass).
     *
     * @return true once the loop exists
     */
    private boolean ensureLoop() {
        if (loop != null) return true;
        double w = field.getWidth(), h = field.getHeight();
        if (w < 200 || h < 100) return false;
        loop = new GameLoop(new Level(level), GameData.difficulty(diff), GameData.words(), planetLogic,
                w, h - PLANET_LINE_GAP);
        lastShield = planetLogic.getCurrentShield();
        refresh();
        return true;
    }

    /** Starts the frame timer that runs the game. */
    void start() {
        timer = new AnimationTimer() {
            long last = 0;

            @Override
            public void handle(long now) {
                double t = now / 1e9;
                for (int i = 0; i < twinkle.length; i++)
                    twinkle[i].setOpacity(0.3 + 0.7 * Math.abs(Math.sin(t * twSpeed[i] + i)));
                if (last == 0) { last = now; return; }
                double dt = Math.min((now - last) / 1e9, 0.05);
                last = now;
                if (paused || over || !ensureLoop()) return;

                loop.tick(dt);
                sync();
                checkEnd();
            }
        };
        timer.start();
    }

    /** Stops the frame timer. */
    void stop() { if (timer != null) timer.stop(); }

    // ---------- drawing the loop's state ----------

    /** Matches on-screen chips to the loop's asteroids and plays effects for whatever changed. */
    private void sync() {
        List<Asteroid> live = loop.getAsteroids();
        Asteroid target = loop.getTarget();

        // asteroids that left the loop: destroyed (explode) or crashed into the planet (shield hit below)
        for (Asteroid a : new ArrayList<>(chips.keySet())) {
            if (live.contains(a)) continue;
            Chip c = chips.remove(a);
            field.getChildren().remove(c.node);
            boolean crashed = !a.isRedirected() && !a.isFullyTyped() && a.getY() >= field.getHeight() - PLANET_LINE_GAP;
            if (!crashed) {
                explode(c.cx, c.cy);
                floatText("+" + a.getSize().getPoints(), c.cx, c.cy - 20, Ui.CYAN);
                astro.cheer(true);
            }
        }

        // new and moving asteroids
        for (Asteroid a : live) {
            Chip c = chips.get(a);
            if (c == null) c = addChip(a);
            if (c.typedShown != a.getTypedCount()) {
                c.typedShown = a.getTypedCount();
                c.sprite.setTyped(a.getWord(), c.typedShown);
            }
            boolean isTarget = a == target;
            if (isTarget != c.targeted) {
                c.targeted = isTarget;
                c.sprite.setGlow(isTarget, glowColor(a));
            }
            double w = c.node.getWidth() > 0 ? c.node.getWidth() : c.node.prefWidth(-1);
            double h = c.node.getHeight() > 0 ? c.node.getHeight() : c.node.prefHeight(-1);
            double x = a.isRedirected() ? a.getX() - w / 2
                    : Math.max(4, Math.min(field.getWidth() - w - 4, a.getX() - w / 2));
            double y = a.getY() - h;
            c.node.setLayoutX(x);
            c.node.setLayoutY(y);
            c.node.setViewOrder(CHIP_LAYER - a.getY());         // lower on screen = drawn on top
            c.cx = x + w / 2;
            c.cy = y + h / 2;
        }

        inputL.setText(target == null ? "" : target.getWord().substring(0, target.getTypedCount()));
        Chip tc = target == null ? null : chips.get(target);
        if (tc != null) {                                    // astronaut watches the asteroid being typed
            Bounds tb = tc.node.localToScene(tc.node.getBoundsInLocal());
            astro.lookAtScene(tb.getCenterX(), tb.getCenterY());
        } else {
            astro.lookDefault();
        }

        // shield lost this frame: an asteroid crashed or the boss attacked
        int shield = planetLogic.getCurrentShield();
        if (shield < lastShield) hitPlanet(shield);
        lastShield = shield;

        // Grapeshot went off: draw its blast radius around the typed asteroid
        if (loop.getGrapeshotBlasts() > blastsSeen) {
            blastsSeen = loop.getGrapeshotBlasts();
            blastRing(loop.getLastBlastX(), loop.getLastBlastY() - 20);
        }

        // the screen was nearly full: the loop gave a free Mega Blast
        if (loop.getPityAwards() > pitySeen) {
            pitySeen = loop.getPityAwards();
            floatText("FREE MEGA BLAST! PRESS 3", field.getWidth() / 2 - 160, field.getHeight() - 90, PowerUp.MEGA_BLAST.getColorHex());
        }

        syncBoss();
        refresh();
    }

    /**
     * The glow colour for an asteroid that carries a power-up, or null for a plain one.
     *
     * @param a the asteroid
     * @return a hex colour, or null
     */
    private static String glowColor(Asteroid a) {
        return a.isPowerUp() ? a.getPowerUp().getColorHex() : null;
    }

    /**
     * Creates the chip for a new asteroid and adds it to the play field.
     *
     * @param a the asteroid
     * @return the new chip
     */
    private Chip addChip(Asteroid a) {
        Chip c = new Chip();
        int size = a.getSize() == AsteroidSize.BIG ? 28 : a.getSize() == AsteroidSize.MEDIUM ? 24 : 20;
        c.sprite = new AsteroidSprite(a.getWord(), size, rnd.nextInt(6));
        c.typedShown = 0;
        c.node = c.sprite.node;
        if (a.isPowerUp()) {                                     // power-up asteroids carry a small badge
            Label badge = Ui.lbl(a.getPowerUp().getDisplayName().toUpperCase(), 10, "white", true);
            badge.setStyle(badge.getStyle() + "-fx-background-color:" + Ui.BLACK
                    + ";-fx-border-color:" + a.getPowerUp().getColorHex() + ";-fx-border-width:2;-fx-padding:1 6;");
            badge.setTranslateY(-c.sprite.badgeOffset());
            badge.setMouseTransparent(true);
            c.node.getChildren().add(badge);
        }
        c.sprite.setGlow(false, glowColor(a));
        c.node.setLayoutY(-100);
        field.getChildren().add(c.node);
        c.node.applyCss();
        chips.put(a, c);
        return c;
    }

    // ---------- boss ----------

    /** Draws the boss once its fight starts and keeps its health bar and timer up to date. */
    private void syncBoss() {
        Boss boss = loop.getBoss();
        if (boss == null || !loop.isBossFightActive()) return;
        if (bossNode == null) {
            bossNode = buildBoss();
            bossNode.setViewOrder(BOSS_LAYER);
            field.getChildren().add(0, bossNode);
            banner(boss.getName().toUpperCase() + " ATTACKS!");
        }
        bossNode.setLayoutX(boss.getX());
        bossNode.setLayoutY(boss.getY());
        double f = Math.max(0, boss.getHealthFraction());
        bossHp.setWidth(200 * f);
        bossHp.setFill(Ui.shieldColor((int) Math.ceil(f * 5)));
        bossHpL.setText(boss.getName().toUpperCase() + "  " + boss.getCurrentHealth() + "/" + boss.getMaxHealth());
        bossTimerL.setText("attacks in " + (int) Math.ceil(boss.getAttackCooldownRemaining()) + "s");
    }

    /**
     * A code-drawn rock monster centred on (0, 0), with its name, health bar and attack timer below it.
     *
     * @return the boss drawing
     */
    private Group buildBoss() {
        Polygon body = new Polygon();
        int n = 14;
        for (int i = 0; i < n; i++) {
            double ang = i * 2 * Math.PI / n, r = 62 + (i % 2 == 0 ? 10 : -4) + rnd.nextDouble() * 6;
            body.getPoints().addAll(Math.cos(ang) * r, Math.sin(ang) * r * 0.85);
        }
        body.setFill(Color.web("#5B2A86"));
        body.setStroke(Color.web(Ui.BLACK));
        body.setStrokeWidth(5);
        Circle crater1 = new Circle(-30, -22, 12, Color.web("#3E1C5E"));
        Circle crater2 = new Circle(34, 24, 9, Color.web("#3E1C5E"));
        Ellipse eyeL = new Ellipse(-20, -4, 13, 9), eyeR = new Ellipse(20, -4, 13, 9);
        for (Ellipse e : new Ellipse[]{eyeL, eyeR}) {
            e.setFill(Color.web(Ui.YELLOW));
            e.setStroke(Color.web(Ui.BLACK));
            e.setStrokeWidth(3);
        }
        Circle pL = new Circle(-18, -2, 4, Color.web(Ui.RED)), pR = new Circle(22, -2, 4, Color.web(Ui.RED));
        Line mouth = new Line(-22, 26, 22, 26);
        mouth.setStroke(Color.web(Ui.BLACK));
        mouth.setStrokeWidth(5);

        Rectangle hpBg = new Rectangle(-100, 88, 200, 14);
        hpBg.setFill(Color.web(Ui.BLACK));
        bossHp = new Rectangle(-100, 88, 200, 14);
        bossHp.setFill(Color.web("#2EA043"));
        Rectangle hpFrame = new Rectangle(-100, 88, 200, 14);
        hpFrame.setFill(Color.TRANSPARENT);
        hpFrame.setStroke(Color.WHITE);
        hpFrame.setStrokeWidth(2);
        bossHpL = Ui.lbl("", 14, "white", true);
        withShadow(bossHpL);
        bossHpL.setLayoutX(-100);
        bossHpL.setLayoutY(64);
        bossTimerL = Ui.lbl("", 12, Ui.YELLOW, true);
        withShadow(bossTimerL);
        bossTimerL.setLayoutX(-100);
        bossTimerL.setLayoutY(104);

        Group g = new Group(body, crater1, crater2, eyeL, eyeR, pL, pR, mouth, hpBg, bossHp, hpFrame, bossHpL, bossTimerL);
        Timeline wobble = new Timeline(
                new KeyFrame(Duration.ZERO, new KeyValue(body.rotateProperty(), -4)),
                new KeyFrame(Duration.seconds(1.2), new KeyValue(body.rotateProperty(), 4)));
        wobble.setAutoReverse(true);
        wobble.setCycleCount(Timeline.INDEFINITE);
        wobble.play();
        return g;
    }

    /**
     * Shows a large message in the middle of the play field that fades away.
     *
     * @param text the message
     */
    private void banner(String text) {
        Label l = Ui.title(text, 40);
        l.setLayoutX(field.getWidth() / 2 - 220);
        l.setLayoutY(field.getHeight() / 2 - 30);
        field.getChildren().add(l);
        FadeTransition ft = new FadeTransition(Duration.millis(1600), l);
        ft.setDelay(Duration.millis(900));
        ft.setToValue(0);
        ft.setOnFinished(e -> field.getChildren().remove(l));
        ft.play();
    }

    // ---------- input ----------
    /**
     * Handles one typed character: 0 pauses, 1 to 3 use a power-up and letters type.
     *
     * @param ch the character typed
     */
    void onKey(String ch) {
        if (ch == null || ch.isEmpty() || over) return;
        char c = Character.toLowerCase(ch.charAt(0));
        if (c == '0') {                                      // 0 pauses and resumes
            if (paused) { Main.closeOverlay(); resume(); } else pause();
            return;
        }
        if (paused || loop == null) return;
        if (c >= '1' && c <= '3') {
            usePowerUp(c - '0');
            return;
        }
        if (!Character.isLetter(c)) return;

        if (loop.handleKey(c)) {
            astro.cheer(false);                           // correct letter: little hop
        } else {
            miss();
        }
        sync();                                           // show the letter (or the explosion) right away
        checkEnd();
    }

    /**
     * Uses the power-up on a number key and shows why if it cannot be used.
     *
     * @param key the number key, 1 to 3
     */
    private void usePowerUp(int key) {
        PowerUp p = PowerUpInventory.forKey(key);
        if (loop.activatePowerUp(key)) {
            floatText(p.getDisplayName().toUpperCase() + (p == PowerUp.GRAPESHOT ? " ARMED: TYPE A WORD!" : "!"), field.getWidth() / 2 - 60, field.getHeight() - 60, p.getColorHex());
            if (p == PowerUp.MEGA_BLAST) flashField();
            sync();
            checkEnd();
        } else {
            Ui.shake(powBox);
            String why = !loop.canUsePowerUp(p) ? "NO SLOW TIME IN THE BOSS FIGHT"
                    : p == PowerUp.GRAPESHOT && loop.isGrapeshotArmed() ? "GRAPESHOT IS ALREADY ARMED" : null;
            if (why != null) floatText(why, field.getWidth() / 2 - 180, field.getHeight() - 60, Ui.RED);
        }
    }

    /** Shows a wrong key: shakes the typing strip and shows the penalty. */
    private void miss() {
        Ui.shake(inputL);
        floatText("-" + Score.INCORRECT_KEYSTROKE_PENALTY, field.getWidth() / 2 + 130, field.getHeight() - 30, Ui.RED);
    }

    // ---------- effects ----------
    /**
     * Plays an explosion at a point.
     *
     * @param x the x position
     * @param y the y position
     */
    private void explode(double x, double y) {
        Circle boom = new Circle(x, y, 10, Color.web(Ui.YELLOW));
        boom.setStroke(Color.web(Ui.RED));
        boom.setStrokeWidth(4);
        field.getChildren().add(boom);
        ScaleTransition st = new ScaleTransition(Duration.millis(260), boom);
        st.setToX(4);
        st.setToY(4);
        FadeTransition ft = new FadeTransition(Duration.millis(260), boom);
        ft.setToValue(0);
        ParallelTransition pt = new ParallelTransition(st, ft);
        pt.setOnFinished(e -> field.getChildren().remove(boom));
        pt.play();
    }

    /**
     * Draws Grapeshot's blast radius growing and fading at a point.
     *
     * @param x the x position
     * @param y the y position
     */
    private void blastRing(double x, double y) {
        Circle ring = new Circle(x, y, PowerUp.GRAPESHOT_RADIUS);
        ring.setFill(Color.web(PowerUp.GRAPESHOT.getColorHex(), 0.25));
        ring.setStroke(Color.web(PowerUp.GRAPESHOT.getColorHex()));
        ring.setStrokeWidth(6);
        ring.setMouseTransparent(true);
        ring.setScaleX(0.2);
        ring.setScaleY(0.2);
        field.getChildren().add(ring);
        ScaleTransition st = new ScaleTransition(Duration.millis(300), ring);
        st.setToX(1);
        st.setToY(1);
        FadeTransition ft = new FadeTransition(Duration.millis(500), ring);
        ft.setToValue(0);
        ParallelTransition pt = new ParallelTransition(st, ft);
        pt.setOnFinished(e -> field.getChildren().remove(ring));
        pt.play();
    }

    /** Flashes the play field white, for Mega Blast. */
    private void flashField() {
        Rectangle r = new Rectangle(0, 0, field.getWidth(), field.getHeight());
        r.setFill(Color.WHITE);
        r.setMouseTransparent(true);
        field.getChildren().add(r);
        FadeTransition ft = new FadeTransition(Duration.millis(350), r);
        ft.setFromValue(0.8);
        ft.setToValue(0);
        ft.setOnFinished(e -> field.getChildren().remove(r));
        ft.play();
    }

    /**
     * Shows text that floats up and fades away.
     *
     * @param s     the text
     * @param x     the x position
     * @param y     the y position
     * @param color the text colour
     */
    private void floatText(String s, double x, double y, String color) {
        Label l = new Label(s);
        l.setStyle("-fx-font-size:24px;-fx-font-weight:bold;-fx-text-fill:" + color + ";" + SHADOW);
        l.setLayoutX(x);
        l.setLayoutY(y);
        field.getChildren().add(l);
        TranslateTransition tt = new TranslateTransition(Duration.millis(700), l);
        tt.setByY(-50);
        FadeTransition ft = new FadeTransition(Duration.millis(700), l);
        ft.setToValue(0);
        ParallelTransition pt = new ParallelTransition(tt, ft);
        pt.setOnFinished(e -> field.getChildren().remove(l));
        pt.play();
    }

    /**
     * Shows the planet being hit: flash, shake, astronaut reaction and a new status bar colour.
     *
     * @param shield the shield bars left
     */
    private void hitPlanet(int shield) {
        planet.setEffect(new ColorAdjust(0, -0.3, 0.9, 0));   // planet flash
        astro.hurt();                                          // astronaut reacts to the damage
        PauseTransition p = new PauseTransition(Duration.millis(140));
        p.setOnFinished(e -> planet.setEffect(null));
        p.play();
        Ui.shake(field);
        // status bar fades toward the new shield colour
        new Timeline(new KeyFrame(Duration.millis(700), new KeyValue(statusBg.fillProperty(), shieldColor(shield)))).play();
    }

    /**
     * Ui.shieldColor works on a 0..5 scale; scale the planet's shield onto it.
     *
     * @param shield the shield bars left
     * @return the colour
     */
    private Color shieldColor(int shield) {
        return Ui.shieldColor((int) Math.round(5.0 * shield / planetLogic.getMaxShield()));
    }

    // ---------- HUD / status bar ----------
    /**
     * Creates one status bar segment per shield bar.
     *
     * @param max the planet's maximum shield
     */
    private void buildShieldBar(int max) {
        shieldBar.getChildren().clear();
        shieldSeg = new Rectangle[max];
        for (int i = 0; i < max; i++) {
            shieldSeg[i] = new Rectangle(34, 24);
            shieldSeg[i].setArcWidth(8);
            shieldSeg[i].setArcHeight(8);
            shieldSeg[i].setStroke(Color.web(Ui.BLACK));
            shieldSeg[i].setStrokeWidth(3);
            shieldBar.getChildren().add(shieldSeg[i]);
        }
    }

    /** Updates the HUD and status bar from the loop. */
    private void refresh() {
        int shield = planetLogic.getCurrentShield();
        shieldL.setText("SHIELD " + shield + "/" + planetLogic.getMaxShield());
        for (int i = 0; i < shieldSeg.length; i++)
            shieldSeg[i].setFill(i < shield ? Color.WHITE : SHIELD_EMPTY);
        if (loop == null) {
            scoreL.setText("SCORE 00000");
            progL.setText("ASTEROIDS 0/" + new Level(level).getRequiredAsteroids());
            buildPowerBox(new PowerUpInventory(), false, false);
            return;
        }
        Score s = loop.getScore();
        scoreL.setText("SCORE " + String.format("%05d", s.getCurrentScore()));
        if (loop.isBossFightActive()) {
            progL.setText("BOSS HP " + loop.getBoss().getCurrentHealth() + "/" + loop.getBoss().getMaxHealth());
        } else {
            int need = loop.getLevel().getRequiredAsteroids();
            progL.setText("ASTEROIDS " + Math.min(s.getAsteroidsDestroyed(), need) + "/" + need);
        }
        if (s.getElapsedSeconds() > 3) wpmL.setText("WPM " + Math.round(s.getWpm()));
        buildPowerBox(loop.getPowerUps(), loop.isBossFightActive(), loop.isGrapeshotArmed());
    }

    /**
     * Rebuilds the power-up icons only when a count or Slow Time changes; otherwise just ticks the timer.
     *
     * @param inv       the player's power-ups
     * @param bossFight true during the boss fight
     * @param armed     true while Grapeshot is armed
     */
    private void buildPowerBox(PowerUpInventory inv, boolean bossFight, boolean armed) {
        boolean slowOn = inv.isSlowTimeActive();
        String state = inv.getCount(PowerUp.SLOW_TIME) + "," + inv.getCount(PowerUp.GRAPESHOT) + ","
                + inv.getCount(PowerUp.MEGA_BLAST) + "," + slowOn + "," + bossFight + "," + armed;
        if (state.equals(powState)) {
            if (slowTimer != null) slowTimer.setText(slowTimeText(inv));
            return;
        }
        powState = state;
        powBox.getChildren().clear();
        slowTimer = null;
        for (int key = 1; key <= 3; key++) {
            PowerUp p = PowerUpInventory.forKey(key);
            // Slow Time switches off once the boss fight starts; an armed Grapeshot is highlighted
            boolean active = (p == PowerUp.SLOW_TIME && slowOn) || (p == PowerUp.GRAPESHOT && armed);
            boolean usable = !(p == PowerUp.SLOW_TIME && bossFight);
            powBox.getChildren().add(powerIcon(key, p, inv.getCount(p), active, inv, usable));
        }
    }

    /**
     * Builds one power-up icon with its key, name, count and state.
     *
     * @param key    the number key that uses it
     * @param p      the power-up
     * @param count  the charges held
     * @param active true while it is running or armed
     * @param inv    the inventory, for the Slow Time countdown
     * @param usable false when it cannot be used right now
     * @return the icon
     */
    private Node powerIcon(int key, PowerUp p, int count, boolean active, PowerUpInventory inv, boolean usable) {
        Rectangle r = new Rectangle(44, 44);
        r.setFill(Color.web(Ui.BLACK));
        r.setStroke(Color.web(active ? Ui.YELLOW : p.getColorHex()));
        r.setStrokeWidth(active ? 5 : 3);
        Group g = new Group();
        Color col = Color.web(p.getColorHex());
        if (p == PowerUp.SLOW_TIME) {                     // clock icon
            Circle c = new Circle(0, 0, 13);
            c.setFill(Color.TRANSPARENT);
            c.setStroke(Color.WHITE);
            c.setStrokeWidth(3);
            Line h1 = new Line(0, 0, 0, -9), h2 = new Line(0, 0, 7, 4);
            h1.setStroke(Color.WHITE);
            h2.setStroke(Color.WHITE);
            h1.setStrokeWidth(3);
            h2.setStrokeWidth(3);
            g.getChildren().addAll(c, h1, h2);
        } else if (p == PowerUp.MEGA_BLAST) {             // bomb icon
            Circle c = new Circle(0, 3, 12, Color.WHITE);
            Line fuse = new Line(6, -6, 12, -14);
            fuse.setStroke(col);
            fuse.setStrokeWidth(3);
            g.getChildren().addAll(c, fuse, new Circle(13, -15, 3, col));
        } else {                                          // grapeshot: a spread of pellets
            for (int i = 0; i < 5; i++) {
                double ang = -Math.PI / 2 + (i - 2) * 0.45;
                g.getChildren().add(new Circle(Math.cos(ang) * 11, Math.sin(ang) * 11 + 6, 4, Color.WHITE));
            }
            g.getChildren().add(new Circle(0, 8, 5, col));
        }
        if ((count == 0 && !active) || !usable) g.setOpacity(0.35);
        Label lbl = Ui.lbl("[" + key + "] " + p.getDisplayName().toUpperCase() + " x" + count, 14, "white", true);
        withShadow(lbl);
        VBox txt = new VBox(0, lbl);
        if (!usable) {
            Label where = Ui.lbl("off in boss fight", 12, "#DDDDDD", true);
            withShadow(where);
            txt.getChildren().add(where);
            lbl.setOpacity(0.7);
        }
        if (active && p == PowerUp.GRAPESHOT) {
            Label armedL = Ui.lbl("ARMED", 14, Ui.YELLOW, true);
            withShadow(armedL);
            txt.getChildren().add(armedL);
        } else if (active) {
            slowTimer = Ui.lbl(slowTimeText(inv), 14, Ui.YELLOW, true);
            withShadow(slowTimer);
            txt.getChildren().add(slowTimer);
        }
        txt.setAlignment(Pos.CENTER_LEFT);
        HBox box = new HBox(8, new StackPane(r, g), txt);
        box.setAlignment(Pos.CENTER_LEFT);
        return box;
    }

    /**
     * Formats the Slow Time countdown.
     *
     * @param inv the inventory
     * @return whole seconds left, such as "3s"
     */
    private static String slowTimeText(PowerUpInventory inv) {
        return Math.max(0, (int) Math.ceil(inv.getSlowTimeRemaining())) + "s";
    }

    /**
     * Adds the HUD drop shadow to a label.
     *
     * @param l the label
     */
    private static void withShadow(Label l) {
        l.setStyle(l.getStyle() + SHADOW);
    }

    // ---------- pause / end states ----------
    /** Pauses the level and shows the pause menu. */
    void pause() {
        if (paused || over) return;
        paused = true;
        if (loop != null) loop.pause();
        VBox box = Ui.dialog("PAUSED",
                Ui.btn("RESUME", Ui.RED, "white", 340, 48, () -> { Main.closeOverlay(); resume(); }),
                Ui.btn("RESTART LEVEL", Ui.BLACK, "white", 340, 44, () -> { Main.closeOverlay(); Screens.toGame(level, diff); }),
                Ui.btn("QUIT TO MENU", Ui.YELLOW, Ui.BLACK, 340, 44,
                        () -> Screens.confirm("Leave this level? Progress in this level is lost.", Screens::home)),
                Ui.lbl("Esc or 0 pauses and resumes", 13, "#555555", true));
        Main.overlay(box, this::resume, true);               // Esc closes the popup and resumes
    }

    /** Resumes a paused level. */
    private void resume() {
        paused = false;
        if (loop != null) loop.resume();
    }

    /** Ends the level once the loop says it is won or lost. */
    private void checkEnd() {
        if (over || loop == null) return;
        GameState st = loop.getState();
        if (st == GameState.LEVEL_CLEARED) complete();
        else if (st == GameState.GAME_OVER) gameOver();
    }

    /**
     * Saves the attempt to the player's JSON files and adds it to this session's totals.
     *
     * @return a message about the save, or "" for the tutorial
     */
    private String saveResult() {
        GameData.recordSession(loop.createSummary(), loop.getPowerUpsUsed(), loop.isBossDefeated());
        if (level == Level.TUTORIAL_LEVEL) return "";
        if (GameData.account() == null) return "Not logged in: result not saved";
        try {
            return GameData.saver().saveLevelResult(loop) ? "Game successfully saved" : "Could not save the game";
        } catch (RuntimeException e) {
            return "Could not save the game";
        }
    }

    /**
     * Builds the results line for the end-of-level popups.
     *
     * @return the label
     */
    private Label summaryLine() {
        LevelSummary s = loop.createSummary();
        return Ui.lbl(String.format("Score: %d     Asteroids: %d     WPM: %d     Accuracy: %d%%",
                s.score(), s.asteroidsDestroyed(), Math.round(s.wpm()), Math.round(s.accuracy())), 17, Ui.BLACK, true);
    }

    /** Shows the level complete popup and saves the result. */
    private void complete() {
        over = true;
        timer.stop();
        astro.cheer(true);
        String saved = saveResult();
        Label saving = Ui.lbl(saved.isEmpty() ? "" : "saving...", 16, "white", true);
        saving.setPadding(new Insets(12, 20, 0, 0));
        if (!saved.isEmpty()) Screens.delay(0.9, () -> saving.setText(saved));

        List<Node> body = new ArrayList<>();
        body.add(summaryLine());
        int next = level + 1;
        if (level == Level.TUTORIAL_LEVEL) {
            body.add(Ui.btn("START LEVEL 1", Ui.RED, "white", 340, 50, () -> Screens.toGame(1, diff)));
        } else if (level < Level.MAX_LEVEL && next <= GameData.unlockedLevel()) {
            body.add(Ui.btn("NEXT LEVEL", Ui.RED, "white", 340, 50, () -> Screens.toGame(next, diff)));
        } else if (level == Level.MAX_LEVEL) {
            body.add(Ui.lbl("You beat the " + loop.getBoss().getName() + " and cleared every planet!", 17, Ui.RED, true));
        }
        body.add(Ui.btn("REPLAY", Ui.BLACK, "white", 340, 44, () -> Screens.toGame(level, diff)));
        body.add(Ui.btn("LEVEL SELECT", Ui.YELLOW, Ui.BLACK, 340, 44, Screens::toLevels));
        VBox box = Ui.dialog(level == Level.TUTORIAL_LEVEL ? "TUTORIAL COMPLETE" : "LEVEL COMPLETE", body.toArray(new Node[0]));
        StackPane layer = new StackPane(box, saving);
        StackPane.setAlignment(saving, Pos.TOP_RIGHT);
        Main.overlay(layer, null, false);
    }

    /** Shows the game over popup and saves the result. */
    private void gameOver() {
        over = true;
        timer.stop();
        String saved = saveResult();
        Label savedL = Ui.lbl(saved, 16, "white", true);
        savedL.setPadding(new Insets(12, 20, 0, 0));
        String goal = loop.isBossFightActive()
                ? "The " + loop.getBoss().getName() + " had " + loop.getBoss().getCurrentHealth() + " HP left."
                : "Asteroids destroyed: " + loop.getScore().getAsteroidsDestroyed() + "/" + loop.getLevel().getRequiredAsteroids();
        VBox box = Ui.dialog("SHIELD DOWN",
                summaryLine(),
                Ui.lbl(goal, 15, "#555555", true),
                Ui.btn("RETRY", Ui.RED, "white", 340, 50, () -> Screens.toGame(level, diff)),
                Ui.btn("LEVEL SELECT", Ui.BLACK, "white", 340, 44, Screens::toLevels),
                Ui.btn("MAIN MENU", Ui.YELLOW, Ui.BLACK, 340, 44, Screens::home));
        StackPane layer = new StackPane(box, savedL);
        StackPane.setAlignment(savedL, Pos.TOP_RIGHT);
        Main.overlay(layer, null, false);
    }
}
