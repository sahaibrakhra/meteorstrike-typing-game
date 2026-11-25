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
import javafx.scene.shape.Line;
import javafx.scene.shape.Rectangle;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.text.Text;
import javafx.scene.text.TextFlow;
import javafx.util.Duration;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

/**
 * Gameplay on a night-sky background. Asteroids fall toward the planet; type the word on each one.
 * The bottom status bar spans the whole screen, shows shield / active power-ups / WPM, and its background
 * fades from green to yellow to red as the planet takes damage.
 * Working: spawning, per-letter highlight, score (+10/letter, -5 per mistake), speed ramp, 3 difficulties,
 * power-ups (1 = slow, 2 = bomb), pause (Esc or 0), level complete / game over.
 * TODO: boss fight, 1000-word bank from file, real save, sounds.
 */
final class GameScreen {
    private static final String[][] WORDS = {
        {"cat", "sun", "moon", "star", "sky", "rock", "jump", "fast", "blue", "ring", "beam", "dust"},
        {"planet", "rocket", "comet", "orbit", "galaxy", "meteor", "engine", "shield", "gravity", "launch", "signal", "cosmos"},
        {"asteroid", "telescope", "spaceship", "universe", "satellite", "explosion", "atmosphere", "adventure", "navigation", "brightness"}};
    private static final String[] PLANETS = {"Moon", "Mars", "Saturn"};
    private static final String[] PLANET_COLORS = {"#C9C9C9", "#E60012", "#FFE600"};
    private static final String SHADOW = "-fx-effect:dropshadow(three-pass-box,black,0,1,2,2);";

    private static final class Asteroid {
        String word; int typed; double y;
        StackPane node;
        final Text done = new Text(), rest = new Text();
    }

    private final int level, diff, goal;
    private final double mult;
    private final Pane field = new Pane();
    private final List<Asteroid> list = new ArrayList<>();
    private final Label scoreL = Ui.lbl("", 20, Ui.YELLOW, true);
    private final Label progL = Ui.lbl("", 18, "white", true);
    private final Label inputL = new Label("");
    private final Label shieldL = new Label("");
    private final HBox shieldBar = new HBox(5);
    private final Rectangle[] shieldSeg = new Rectangle[5];
    private final Label wpmL = new Label("WPM 0");
    private final HBox powBox = new HBox(16);
    private final Rectangle statusBg = new Rectangle();
    private final Circle[] twinkle = new Circle[28];
    private final double[] twSpeed = new double[28];
    private final Random rnd = new Random();
    private Label slowTimer;
    private boolean slowActive, paused, over;
    private int score, destroyed, shield = 5, pSlow = 1, pBomb = 1, correctChars;
    private double slowT, activeSec;
    private Asteroid target;
    private Node planet;
    private Sprites.Astro astro;
    private AnimationTimer timer;

    GameScreen(int level, int diff) {
        this.level = level;
        this.diff = diff;
        this.mult = Main.MULT[diff];
        this.goal = 15 + level * 5;
    }

    Parent view() {
        // night sky + twinkling stars
        Pane sky = new Pane(Sprites.sky(level, Ui.W, Ui.H, true));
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
        Label lv = Ui.lbl("LEVEL " + level + " · " + PLANETS[level - 1].toUpperCase() + " · " + Main.DIFFS[diff].toUpperCase(), 20, "white", true);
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
        Pane planetPane = Sprites.groundScene(level, Ui.W, 130, astro);
        planet = planetPane;

        // bottom status bar: full width, colour = shield level
        shieldL.setStyle("-fx-font-size:24px;-fx-font-weight:bold;-fx-text-fill:white;" + SHADOW);
        wpmL.setStyle("-fx-font-size:24px;-fx-font-weight:bold;-fx-text-fill:white;" + SHADOW);
        Region sp2 = new Region();
        HBox.setHgrow(sp2, Priority.ALWAYS);
        for (int i = 0; i < shieldSeg.length; i++) {          // 5-segment shield bar
            shieldSeg[i] = new Rectangle(34, 24);
            shieldSeg[i].setArcWidth(8);
            shieldSeg[i].setArcHeight(8);
            shieldSeg[i].setStroke(Color.web(Ui.BLACK));
            shieldSeg[i].setStrokeWidth(3);
            shieldBar.getChildren().add(shieldSeg[i]);
        }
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
        refresh();
        return new StackPane(sky, tw, root);
    }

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
                if (paused || over) return;

                if (target != null) {                          // astronaut watches the asteroid being typed
                    Bounds tb = target.node.localToScene(target.node.getBoundsInLocal());
                    astro.lookAtScene(tb.getCenterX(), tb.getCenterY());
                } else {
                    astro.lookDefault();
                }
                activeSec += dt;
                if (activeSec > 3) wpmL.setText("WPM " + Math.round((correctChars / 5.0) / (activeSec / 60.0)));
                if (slowT > 0) {
                    slowT -= dt;
                    if (slowTimer != null) slowTimer.setText(Math.max(0, (int) Math.ceil(slowT)) + "s");
                } else if (slowActive) {
                    slowActive = false;
                    buildPowerBox();
                }
                spawnClock += dt;
                double interval = Math.max(0.7, (2.8 - 0.3 * level - 0.05 * destroyed) / mult);
                if (spawnClock >= interval) { spawnClock = 0; spawn(); }
                double speed = (40 + 20 * level + 2.5 * destroyed) * mult * (slowT > 0 ? 0.5 : 1.0);
                for (Iterator<Asteroid> it = list.iterator(); it.hasNext(); ) {
                    Asteroid a = it.next();
                    a.y += speed * dt;
                    a.node.setLayoutY(a.y);
                    if (a.y > field.getHeight() - 20) {
                        it.remove();
                        field.getChildren().remove(a.node);
                        if (a == target) { target = null; inputL.setText(""); }
                        hitPlanet();
                        if (over) return;
                    }
                }
            }
        };
        timer.start();
    }

    private double spawnClock = 0;

    void stop() { if (timer != null) timer.stop(); }

    // ---------- spawning ----------
    private static String chip(boolean targeted) {
        return "-fx-background-color:" + (targeted ? "white" : Ui.YELLOW) + ";-fx-border-color:" + (targeted ? Ui.RED : Ui.BLACK)
                + ";-fx-border-width:" + (targeted ? 4 : 3) + ";-fx-background-radius:30;-fx-border-radius:30;-fx-padding:6 18;";
    }

    private boolean firstLetterTaken(char c) {
        for (Asteroid a : list) if (a.word.charAt(0) == c) return true;
        return false;
    }

    private void spawn() {
        double w = field.getWidth();
        if (w < 200) return;
        String[] pool = WORDS[Math.min(level, 3) - 1];
        String word = null;
        for (int i = 0; i < 12; i++) {          // avoid two asteroids starting with the same letter
            String c = pool[rnd.nextInt(pool.length)];
            if (!firstLetterTaken(c.charAt(0))) { word = c; break; }
        }
        if (word == null) return;
        Asteroid a = new Asteroid();
        a.word = word;
        a.y = -40;
        Font f = Font.font("Monospaced", FontWeight.BOLD, 24);
        a.done.setFont(f);
        a.rest.setFont(f);
        a.done.setFill(Color.web(Ui.RED));
        a.rest.setFill(Color.web(Ui.BLACK));
        a.rest.setText(word);
        a.node = new StackPane(new TextFlow(a.done, a.rest));
        a.node.setStyle(chip(false));
        a.node.setLayoutX(rnd.nextDouble() * Math.max(10, w - (60 + word.length() * 15)));
        a.node.setLayoutY(a.y);
        field.getChildren().add(a.node);
        list.add(a);
    }

    // ---------- input ----------
    void onKey(String ch) {
        if (ch == null || ch.isEmpty() || over) return;
        char c = Character.toLowerCase(ch.charAt(0));
        if (c == '0') { pause(); return; }
        if (paused) return;
        if (c == '1') {
            if (pSlow > 0) { pSlow--; slowT = 5; slowActive = true; refresh(); }
            return;
        }
        if (c == '2') {
            if (pBomb > 0) { pBomb--; refresh(); for (Asteroid a : new ArrayList<>(list)) destroy(a); }
            return;
        }
        if (c < 'a' || c > 'z') return;

        if (target == null) {                    // lock onto the lowest asteroid starting with this letter
            Asteroid best = null;
            for (Asteroid a : list) if (a.word.charAt(0) == c && (best == null || a.y > best.y)) best = a;
            if (best == null) { miss(); return; }
            target = best;
            best.node.setStyle(chip(true));
        }
        if (target.word.charAt(target.typed) == c) {
            correctChars++;
            target.typed++;
            target.done.setText(target.word.substring(0, target.typed));
            target.rest.setText(target.word.substring(target.typed));
            inputL.setText(target.word.substring(0, target.typed));
            astro.cheer(false);                           // correct letter: little hop
            if (target.typed == target.word.length()) destroy(target);
        } else {
            miss();
        }
    }

    private void miss() {
        score = Math.max(0, score - 5);
        refresh();
        Ui.shake(inputL);
        floatText("-5", field.getWidth() / 2 + 130, field.getHeight() - 30, Ui.RED);
    }

    private void destroy(Asteroid a) {
        if (over || !list.remove(a)) return;
        astro.cheer(true);                                // word finished: big celebration
        double cx = a.node.getLayoutX() + a.node.getWidth() / 2;
        double cy = a.node.getLayoutY() + a.node.getHeight() / 2;
        field.getChildren().remove(a.node);
        if (a == target) { target = null; inputL.setText(""); }
        int pts = a.word.length() * 10;
        score += pts;
        destroyed++;
        explode(cx, cy);
        floatText("+" + pts, cx, cy - 20, Ui.CYAN);
        refresh();
        if (destroyed >= goal) complete();
    }

    // ---------- effects ----------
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

    private void hitPlanet() {
        shield--;
        refresh();
        planet.setEffect(new ColorAdjust(0, -0.3, 0.9, 0));   // planet flash
        astro.hurt();                                          // astronaut reacts to the damage
        PauseTransition p = new PauseTransition(Duration.millis(140));
        p.setOnFinished(e -> planet.setEffect(null));
        p.play();
        Ui.shake(field);
        // status bar fades toward the new shield colour
        new Timeline(new KeyFrame(Duration.millis(700), new KeyValue(statusBg.fillProperty(), Ui.shieldColor(shield)))).play();
        if (shield <= 0) gameOver();
    }

    // ---------- HUD / status bar ----------
    private void refresh() {
        scoreL.setText("SCORE " + String.format("%05d", score));
        progL.setText("ASTEROIDS " + destroyed + "/" + goal);
        shieldL.setText("SHIELD " + Math.max(0, shield) + "/5");
        for (int i = 0; i < shieldSeg.length; i++)
            if (shieldSeg[i] != null) shieldSeg[i].setFill(i < shield ? Color.WHITE : Color.web("#000000", 0.35));
        buildPowerBox();
    }

    private void buildPowerBox() {
        powBox.getChildren().clear();
        slowTimer = null;
        if (pSlow > 0 || slowT > 0) powBox.getChildren().add(powerIcon(true, pSlow, slowT > 0));
        if (pBomb > 0) powBox.getChildren().add(powerIcon(false, pBomb, false));
        if (powBox.getChildren().isEmpty()) powBox.getChildren().add(Ui.lbl("no power-ups", 14, "white", true));
    }

    private Node powerIcon(boolean slow, int count, boolean active) {
        Rectangle r = new Rectangle(44, 44);
        r.setFill(Color.web(Ui.BLACK));
        r.setStroke(Color.web(active ? Ui.YELLOW : "#FFFFFF"));
        r.setStrokeWidth(active ? 5 : 3);
        Group g = new Group();
        if (slow) {                                   // clock icon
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
        } else {                                      // bomb icon
            Circle c = new Circle(0, 3, 12, Color.WHITE);
            Line fuse = new Line(6, -6, 12, -14);
            fuse.setStroke(Color.web(Ui.YELLOW));
            fuse.setStrokeWidth(3);
            g.getChildren().addAll(c, fuse, new Circle(13, -15, 3, Color.web(Ui.YELLOW)));
        }
        Label key = Ui.lbl("[" + (slow ? "1" : "2") + "] " + (slow ? "SLOW" : "BOMB") + " x" + count, 14, "white", true);
        key.setStyle(key.getStyle() + SHADOW);
        VBox txt = new VBox(0, key);
        if (active) {
            slowTimer = Ui.lbl(Math.max(0, (int) Math.ceil(slowT)) + "s", 14, Ui.YELLOW, true);
            slowTimer.setStyle(slowTimer.getStyle() + SHADOW);
            txt.getChildren().add(slowTimer);
        }
        txt.setAlignment(Pos.CENTER_LEFT);
        HBox box = new HBox(8, new StackPane(r, g), txt);
        box.setAlignment(Pos.CENTER_LEFT);
        return box;
    }

    // ---------- pause / end states ----------
    void pause() {
        if (paused || over) return;
        paused = true;
        VBox box = Ui.dialog("PAUSED",
                Ui.btn("RESUME", Ui.RED, "white", 340, 48, () -> { Main.closeOverlay(); paused = false; }),
                Ui.btn("RESTART LEVEL", Ui.BLACK, "white", 340, 44, () -> { Main.closeOverlay(); Screens.toGame(level, diff); }),
                Ui.btn("QUIT TO MENU", Ui.YELLOW, Ui.BLACK, 340, 44,
                        () -> Screens.confirm("Leave this level? Progress in this level is lost.", Screens::toMenu)),
                Ui.lbl("Esc or 0 pauses and resumes", 13, "#555555", true));
        Main.overlay(box, () -> paused = false, true);       // Esc closes the popup and resumes
    }

    private void complete() {
        over = true;
        timer.stop();
        Screens.clearedLevel(level);
        Label saving = Ui.lbl("saving...", 16, "white", true);
        saving.setPadding(new Insets(12, 20, 0, 0));
        Screens.delay(0.9, () -> saving.setText("Game successfully saved"));   // TODO: real save to JSON
        VBox box = Ui.dialog("LEVEL COMPLETE",
                Ui.lbl("Score: " + score + "     Asteroids destroyed: " + destroyed, 17, Ui.BLACK, true),
                level < 3
                        ? Ui.btn("NEXT LEVEL", Ui.RED, "white", 340, 50, () -> Screens.toGame(level + 1, diff))
                        : Ui.lbl("You cleared every planet!", 17, Ui.RED, true),
                Ui.btn("REPLAY", Ui.BLACK, "white", 340, 44, () -> Screens.toGame(level, diff)),
                Ui.btn("LEVEL SELECT", Ui.YELLOW, Ui.BLACK, 340, 44, Screens::toLevels));
        StackPane layer = new StackPane(box, saving);
        StackPane.setAlignment(saving, Pos.TOP_RIGHT);
        Main.overlay(layer, null, false);
    }

    private void gameOver() {
        over = true;
        timer.stop();
        VBox box = Ui.dialog("SHIELD DOWN",
                Ui.lbl("Score: " + score + "     Asteroids destroyed: " + destroyed + "/" + goal, 17, Ui.BLACK, true),
                Ui.btn("RETRY", Ui.RED, "white", 340, 50, () -> Screens.toGame(level, diff)),
                Ui.btn("LEVEL SELECT", Ui.BLACK, "white", 340, 44, Screens::toLevels),
                Ui.btn("MAIN MENU", Ui.YELLOW, Ui.BLACK, 340, 44, Screens::toMenu));
        Main.overlay(box, null, false);
    }
}
