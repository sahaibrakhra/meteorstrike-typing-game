package typing;

import javafx.animation.AnimationTimer;
import javafx.animation.FadeTransition;
import javafx.animation.ParallelTransition;
import javafx.animation.PauseTransition;
import javafx.animation.ScaleTransition;
import javafx.animation.TranslateTransition;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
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
 * Gameplay: asteroids fall toward the planet, the player types the word on each one.
 * Working: spawning, per-letter highlight, score / mistakes, shield bars, speed ramp, power-ups (keys 1, 2),
 * pause (Esc or 0), level complete / game over popups.
 * TODO: boss fight, 1000-word bank loaded from file, real save, sounds.
 */
final class GameScreen {
    private static final String[][] WORDS = {
        {"cat", "sun", "moon", "star", "sky", "rock", "jump", "fast", "blue", "ring", "beam", "dust"},
        {"planet", "rocket", "comet", "orbit", "galaxy", "meteor", "engine", "shield", "gravity", "launch", "signal", "cosmos"},
        {"asteroid", "telescope", "spaceship", "universe", "satellite", "explosion", "atmosphere", "adventure", "navigation", "brightness"}};
    private static final String[] PLANETS = {"Moon", "Mars", "Saturn"};
    private static final String[] PLANET_COLORS = {"#C9C9C9", "#E8203A", "#FFD500"};

    private static final class Asteroid {
        String word; int typed; double y;
        StackPane node;
        final Text done = new Text(), rest = new Text();
    }

    private final int level;
    private final boolean hardcore;
    private final int goal;
    private final Pane field = new Pane();
    private final List<Asteroid> list = new ArrayList<>();
    private final Label scoreL = Ui.lbl("", 18, Ui.YELLOW, true);
    private final Label progL = Ui.lbl("", 16, "white", true);
    private final Label powL = Ui.lbl("", 14, Ui.CYAN, true);
    private final Label inputL = new Label("");
    private final Rectangle[] bars = new Rectangle[5];
    private final Random rnd = new Random();
    private Circle planet;
    private AnimationTimer timer;
    private int score, destroyed, shield = 5, pSlow = 1, pBomb = 1;
    private double slowT;
    private boolean paused, over;
    private Asteroid target;

    GameScreen(int level, boolean hardcore) {
        this.level = level;
        this.hardcore = hardcore;
        this.goal = 15 + level * 5;
    }

    Parent view() {
        BorderPane root = new BorderPane();
        root.setStyle("-fx-background-color:#14122B;");

        Label lv = Ui.lbl("LEVEL " + level + " · " + PLANETS[level - 1].toUpperCase() + (hardcore ? " · HARDCORE" : ""), 18, "white", true);
        Region sp = new Region();
        HBox.setHgrow(sp, Priority.ALWAYS);
        HBox hud = new HBox(18, lv, sp, powL, progL, scoreL, Ui.btn("PAUSE", Ui.YELLOW, Ui.BLACK, 96, 34, this::pause));
        hud.setAlignment(Pos.CENTER_LEFT);
        hud.setPadding(new Insets(8, 14, 8, 14));
        hud.setStyle("-fx-background-color:" + Ui.BLACK + ";-fx-border-color:" + Ui.YELLOW + ";-fx-border-width:0 0 3 0;");

        Rectangle fieldClip = new Rectangle();
        fieldClip.widthProperty().bind(field.widthProperty());
        fieldClip.heightProperty().bind(field.heightProperty());
        field.setClip(fieldClip);

        HBox shields = new HBox(6);
        shields.setAlignment(Pos.CENTER);
        for (int i = 0; i < bars.length; i++) {
            bars[i] = new Rectangle(60, 14);
            bars[i].setStroke(Color.WHITE);
            bars[i].setStrokeWidth(2);
            shields.getChildren().add(bars[i]);
        }

        inputL.setMinHeight(38);
        inputL.setPrefWidth(320);
        inputL.setMaxWidth(320);
        inputL.setAlignment(Pos.CENTER);
        inputL.setStyle("-fx-font-family:Monospaced;-fx-font-size:22px;-fx-font-weight:bold;-fx-text-fill:white;"
                + "-fx-border-color:white;-fx-border-width:2;");

        planet = new Circle(330, Color.web(PLANET_COLORS[level - 1]));
        planet.setStroke(Color.web(Ui.BLACK));
        planet.setStrokeWidth(5);
        planet.setTranslateY(215);
        StackPane planetPane = new StackPane(planet);
        planetPane.setMinSize(0, 90);
        planetPane.setPrefSize(100, 90);
        planetPane.setMaxHeight(90);
        Rectangle pc = new Rectangle();
        pc.widthProperty().bind(planetPane.widthProperty());
        pc.heightProperty().bind(planetPane.heightProperty());
        planetPane.setClip(pc);

        VBox bottom = new VBox(8, shields, inputL, planetPane);
        bottom.setAlignment(Pos.CENTER);
        bottom.setPadding(new Insets(6, 0, 0, 0));

        root.setTop(hud);
        root.setCenter(field);
        root.setBottom(bottom);
        refresh();
        updateShields();
        return root;
    }

    void start() {
        timer = new AnimationTimer() {
            long last = 0;
            double acc = 0;

            @Override
            public void handle(long now) {
                if (last == 0) { last = now; return; }
                double dt = Math.min((now - last) / 1e9, 0.05);
                last = now;
                if (paused || over) return;
                if (slowT > 0) slowT -= dt;
                acc += dt;
                double interval = Math.max(0.8, (2.8 - 0.3 * level - 0.05 * destroyed) / (hardcore ? 1.4 : 1.0));
                if (acc >= interval) { acc = 0; spawn(); }
                double speed = (40 + 20 * level + 2.5 * destroyed) * (hardcore ? 1.5 : 1.0) * (slowT > 0 ? 0.5 : 1.0);
                for (Iterator<Asteroid> it = list.iterator(); it.hasNext(); ) {
                    Asteroid a = it.next();
                    a.y += speed * dt;
                    a.node.setLayoutY(a.y);
                    if (a.y > field.getHeight() - 30) {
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

    void stop() { if (timer != null) timer.stop(); }

    // ---------- spawning ----------
    private static String chip(boolean targeted) {
        return "-fx-background-color:" + (targeted ? "white" : Ui.YELLOW) + ";-fx-border-color:" + (targeted ? Ui.RED : Ui.BLACK)
                + ";-fx-border-width:" + (targeted ? 4 : 3) + ";-fx-background-radius:30;-fx-border-radius:30;-fx-padding:6 16;";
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
        for (int i = 0; i < 12; i++) {           // avoid two asteroids starting with the same letter
            String c = pool[rnd.nextInt(pool.length)];
            if (!firstLetterTaken(c.charAt(0))) { word = c; break; }
        }
        if (word == null) return;
        Asteroid a = new Asteroid();
        a.word = word;
        a.y = -40;
        Font f = Font.font("Monospaced", FontWeight.BOLD, 22);
        a.done.setFont(f);
        a.rest.setFont(f);
        a.done.setFill(Color.web(Ui.RED));
        a.rest.setFill(Color.web(Ui.BLACK));
        a.rest.setText(word);
        a.node = new StackPane(new TextFlow(a.done, a.rest));
        a.node.setStyle(chip(false));
        a.node.setLayoutX(rnd.nextDouble() * Math.max(10, w - (50 + word.length() * 14)));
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
        if (c == '1') { if (pSlow > 0) { pSlow--; slowT = 5; refresh(); } return; }
        if (c == '2') {
            if (pBomb > 0) { pBomb--; refresh(); for (Asteroid a : new ArrayList<>(list)) destroy(a); }
            return;
        }
        if (c < 'a' || c > 'z') return;

        if (target == null) {                     // lock onto the lowest asteroid that starts with this letter
            Asteroid best = null;
            for (Asteroid a : list) if (a.word.charAt(0) == c && (best == null || a.y > best.y)) best = a;
            if (best == null) { miss(); return; }
            target = best;
            best.node.setStyle(chip(true));
        }
        if (target.word.charAt(target.typed) == c) {
            target.typed++;
            target.done.setText(target.word.substring(0, target.typed));
            target.rest.setText(target.word.substring(target.typed));
            inputL.setText(target.word.substring(0, target.typed));
            if (target.typed == target.word.length()) destroy(target);
        } else {
            miss();
        }
    }

    private void miss() {
        score = Math.max(0, score - 5);
        refresh();
        Ui.shake(inputL);
        inputL.setStyle(inputL.getStyle() + "-fx-text-fill:" + Ui.RED + ";");
        PauseTransition p = new PauseTransition(Duration.millis(200));
        p.setOnFinished(e -> inputL.setStyle(inputL.getStyle().replace("-fx-text-fill:" + Ui.RED + ";", "")));
        p.play();
        floatText("-5", field.getWidth() / 2 + 120, field.getHeight() - 40, Ui.RED);
    }

    private void destroy(Asteroid a) {
        if (over || !list.remove(a)) return;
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
        ScaleTransition st = new ScaleTransition(Duration.millis(250), boom);
        st.setToX(4);
        st.setToY(4);
        FadeTransition ft = new FadeTransition(Duration.millis(250), boom);
        ft.setToValue(0);
        ParallelTransition pt = new ParallelTransition(st, ft);
        pt.setOnFinished(e -> field.getChildren().remove(boom));
        pt.play();
    }

    private void floatText(String s, double x, double y, String color) {
        Label l = new Label(s);
        l.setStyle("-fx-font-size:22px;-fx-font-weight:bold;-fx-text-fill:" + color + ";-fx-effect:dropshadow(three-pass-box,black,0,1,2,2);");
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
        updateShields();
        Color base = Color.web(PLANET_COLORS[level - 1]);
        planet.setFill(Color.WHITE);                    // flash
        PauseTransition p = new PauseTransition(Duration.millis(140));
        p.setOnFinished(e -> planet.setFill(base));
        p.play();
        Ui.shake(field);
        if (shield <= 0) gameOver();
    }

    private void updateShields() {
        for (int i = 0; i < bars.length; i++) bars[i].setFill(i < shield ? Color.web(Ui.CYAN) : Color.TRANSPARENT);
    }

    private void refresh() {
        scoreL.setText("SCORE " + String.format("%05d", score));
        progL.setText("ASTEROIDS " + destroyed + "/" + goal);
        powL.setText("[1] SLOW x" + pSlow + "   [2] BOMB x" + pBomb);
    }

    // ---------- pause / end states ----------
    void pause() {
        if (paused || over) return;
        paused = true;
        VBox box = Ui.panel(Ui.title("PAUSED", 30, Ui.BLACK),
                Ui.btn("RESUME", Ui.RED, "white", 260, 44, () -> { Main.closeOverlay(); paused = false; }),
                Ui.btn("RESTART LEVEL", Ui.YELLOW, Ui.BLACK, 260, 40, () -> { Main.closeOverlay(); Screens.toGame(level, hardcore); }),
                Ui.btn("QUIT TO MENU", "white", Ui.BLACK, 260, 40,
                        () -> Screens.confirm("Leave this level? Progress in this level is lost.", Screens::toMenu)));
        Main.overlay(box, () -> paused = false, true);   // Esc closes the popup and resumes
    }

    private void complete() {
        over = true;
        timer.stop();
        Screens.clearedLevel(level);
        Label saving = Ui.lbl("saving...", 14, "white", true);
        saving.setPadding(new Insets(10, 16, 0, 0));
        Screens.delay(0.9, () -> saving.setText("Game successfully saved"));   // TODO: real save to JSON

        VBox box = Ui.panel(Ui.title("LEVEL COMPLETE", 32, Ui.BLACK),
                Ui.lbl("Score: " + score + "    Asteroids destroyed: " + destroyed, 15, Ui.BLACK, true),
                level < 3
                        ? Ui.btn("NEXT LEVEL", Ui.RED, "white", 260, 46, () -> Screens.toGame(level + 1, hardcore))
                        : Ui.lbl("You cleared every planet!", 15, Ui.RED, true),
                Ui.btn("REPLAY", Ui.YELLOW, Ui.BLACK, 260, 40, () -> Screens.toGame(level, hardcore)),
                Ui.btn("LEVEL SELECT", "white", Ui.BLACK, 260, 40, Screens::toLevels));
        StackPane layer = new StackPane(box, saving);
        StackPane.setAlignment(saving, Pos.TOP_RIGHT);
        Main.overlay(layer, null, false);
    }

    private void gameOver() {
        over = true;
        timer.stop();
        VBox box = Ui.panel(Ui.title("SHIELD DOWN", 32, Ui.BLACK),
                Ui.lbl("Score: " + score + "    Asteroids destroyed: " + destroyed + "/" + goal, 15, Ui.BLACK, true),
                Ui.btn("RETRY", Ui.RED, "white", 260, 46, () -> Screens.toGame(level, hardcore)),
                Ui.btn("LEVEL SELECT", Ui.YELLOW, Ui.BLACK, 260, 40, Screens::toLevels),
                Ui.btn("MAIN MENU", "white", Ui.BLACK, 260, 40, Screens::toMenu));
        Main.overlay(box, null, false);
    }
}
