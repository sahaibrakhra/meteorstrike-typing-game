package meteorstrike;

import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.Timeline;
import javafx.scene.Node;
import javafx.scene.layout.Pane;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Rectangle;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.text.Text;
import javafx.util.Duration;

import java.util.ArrayList;
import java.util.List;

/** Looping mini animations for the tutorial (these replace screenshots). 
 * 
 * @author Lance Zou
 * @author Sahaib Rakhra
*/
final class TutorialAnims {
    /** Size of each animation in pixels. */
    static final double W = 700, H = 420;
    /** How many animations there are. */
    static final int COUNT = 6;

    /** Holds static animations only, so it is never created. */
    private TutorialAnims() {}

    /** One looping animation: its picture and the timeline that drives it. */
    static final class Anim {
        /** Where the animation is drawn. */
        final Pane pane = new Pane();
        /** Drives the animation, or null before it is built. */
        Timeline tl;
        /** Creates an empty animation; its picture and timeline are added when it is built. */
        Anim() {}
        /** Starts or resumes the animation. */
        void play() { if (tl != null) tl.play(); }
        /** Stops the animation. */
        void stop() { if (tl != null) tl.stop(); }
    }

    /**
     * Builds one of the tutorial animations.
     *
     * @param i which one, 0 to COUNT - 1
     * @return the animation
     */
    static Anim create(int i) {
        switch (i) {
            case 0: return typing();
            case 1: return points();
            case 2: return shields();
            case 3: return levels();
            case 4: return login();
            default: return powerups();
        }
    }

    // ---------- helpers ----------
    /** A falling word in the tutorial, drawn the same way as in the game. */
    private static final class Chip {
        /** The chip's node on the animation. */
        final StackPane node;
        /** Draws the rock and its word. */
        final AsteroidSprite sprite;
        /** The word on the rock. */
        final String word;
        /**
         * Creates a rock for a word.
         *
         * @param w the word
         */
        Chip(String w) {
            word = w;
            sprite = new AsteroidSprite(w, 28, w.length());
            node = sprite.node;
        }
        /**
         * Shows how many letters have been typed.
         *
         * @param n the letters typed
         */
        void set(int n) { sprite.setTyped(word, n); }
    }

    /**
     * Creates an empty animation with a night sky background.
     *
     * @return the animation
     */
    private static Anim base() {
        Anim a = new Anim();
        a.pane.setMinSize(W, H);
        a.pane.setPrefSize(W, H);
        a.pane.setMaxSize(W, H);
        a.pane.getChildren().add(Ui.nightSky(W, H));
        a.pane.setClip(new Rectangle(W, H));
        return a;
    }

    /**
     * Adds the white frame and builds the looping timeline.
     *
     * @param a  the animation
     * @param ks the timeline's key frames
     * @return the animation
     */
    private static Anim finish(Anim a, List<KeyFrame> ks) {
        Rectangle frame = new Rectangle(W, H);
        frame.setFill(Color.TRANSPARENT);
        frame.setStroke(Color.WHITE);
        frame.setStrokeWidth(8);
        frame.setMouseTransparent(true);
        a.pane.getChildren().add(frame);
        a.tl = new Timeline(ks.toArray(new KeyFrame[0]));
        a.tl.setCycleCount(Timeline.INDEFINITE);
        return a;
    }

    /**
     * Creates bold text at a position.
     *
     * @param s     the text
     * @param x     the x position
     * @param y     the baseline y position
     * @param size  the font size
     * @param color the colour
     * @return the text
     */
    private static Text txt(String s, double x, double y, int size, String color) {
        Text t = new Text(s);
        t.setFont(Font.font("Arial", FontWeight.BOLD, size));
        t.setFill(Color.web(color));
        t.setX(x);
        t.setY(y);
        return t;
    }

    /**
     * Creates a key frame that runs something at a time.
     *
     * @param sec the time in seconds
     * @param r   what to run
     * @return the key frame
     */
    private static KeyFrame at(double sec, Runnable r) { return new KeyFrame(Duration.seconds(sec), e -> r.run()); }

    /**
     * Shows or hides nodes.
     *
     * @param v  true to show
     * @param ns the nodes
     */
    private static void vis(boolean v, Node... ns) { for (Node n : ns) n.setVisible(v); }

    /**
     * Creates the curve of a planet along the bottom of the animation.
     *
     * @param c the planet colour
     * @return the planet
     */
    private static Circle planetArc(Color c) {
        Circle p = new Circle(W / 2, H + 270, 330, c);
        p.setStroke(Color.WHITE);
        p.setStrokeWidth(4);
        return p;
    }

    // ---------- 1. type to destroy ----------
    /**
     * Animation 1: typing a word destroys its asteroid.
     *
     * @return the animation
     */
    private static Anim typing() {
        Anim a = base();
        Chip c = new Chip("meteor");
        c.node.setLayoutX(W / 2 - 80);
        Circle boom = new Circle(W / 2, 285, 14, Color.web(Ui.YELLOW));
        boom.setStroke(Color.web(Ui.RED));
        boom.setStrokeWidth(5);
        Text hint = txt("type:  m  e  t  e  o  r", W / 2 - 120, H - 20, 24, "#FFFFFF");
        a.pane.getChildren().addAll(planetArc(Color.web("#C9C9C9")), c.node, boom, hint);

        List<KeyFrame> ks = new ArrayList<>();
        ks.add(new KeyFrame(Duration.ZERO, e -> { vis(true, c.node); vis(false, boom); c.set(0); },
                new KeyValue(c.node.layoutYProperty(), 30.0)));
        ks.add(new KeyFrame(Duration.seconds(3.8), new KeyValue(c.node.layoutYProperty(), 250.0)));
        for (int i = 1; i <= 6; i++) { final int n = i; ks.add(at(0.6 + 0.4 * i, () -> c.set(n))); }
        ks.add(new KeyFrame(Duration.seconds(3.2), e -> { vis(false, c.node); vis(true, boom); },
                new KeyValue(boom.scaleXProperty(), 0.3), new KeyValue(boom.scaleYProperty(), 0.3),
                new KeyValue(boom.opacityProperty(), 1.0)));
        ks.add(new KeyFrame(Duration.seconds(3.9), new KeyValue(boom.scaleXProperty(), 5.0),
                new KeyValue(boom.scaleYProperty(), 5.0), new KeyValue(boom.opacityProperty(), 0.0)));
        ks.add(new KeyFrame(Duration.seconds(4.6)));
        return finish(a, ks);
    }

    // ---------- 2. points earned / lost, high scores ----------
    /**
     * Animation 2: points earned and lost, and high scores.
     *
     * @return the animation
     */
    private static Anim points() {
        Anim a = base();
        Chip c = new Chip("comet");
        c.node.setLayoutX(40);
        c.node.setLayoutY(110);
        Text score = txt("SCORE 0", 40, 60, 40, Ui.YELLOW);
        Text plus = txt("+50   medium asteroid", 40, 230, 28, Ui.CYAN);
        Text minus = txt("-5   wrong key", 40, 290, 28, "#FF5566");
        Text tip = txt("bigger asteroids = more points", 40, 350, 22, "#FFFFFF");
        Rectangle board = new Rectangle(390, 70, 270, 250);
        board.setFill(Color.web(Ui.BLACK));
        board.setStroke(Color.WHITE);
        board.setStrokeWidth(4);
        Text bt = txt("HIGH SCORES", 415, 108, 26, Ui.YELLOW);
        Text r1 = txt("1  RIKO    12,480", 415, 160, 22, "#FFFFFF");
        Text r2 = txt("2  YOU     11,950", 415, 205, 22, Ui.YELLOW);
        Text r3 = txt("3  SAM     11,900", 415, 250, 22, "#FFFFFF");
        Text cap = txt("Round over: score saved", 405, 345, 22, "#FFFFFF");
        a.pane.getChildren().addAll(c.node, score, plus, minus, tip, board, bt, r1, r2, r3, cap);
        Node[] boardNodes = {board, bt, r1, r2, r3, cap};

        List<KeyFrame> ks = new ArrayList<>();
        ks.add(at(0, () -> { vis(true, c.node, tip); vis(false, plus, minus); vis(false, boardNodes); c.set(0); score.setText("SCORE 0"); }));
        for (int i = 1; i <= 5; i++) { final int n = i; ks.add(at(0.7 + 0.25 * i, () -> c.set(n))); }
        ks.add(at(2.3, () -> { vis(false, c.node); vis(true, plus); score.setText("SCORE 50"); }));
        ks.add(at(3.4, () -> { vis(true, minus); score.setText("SCORE 45"); }));
        ks.add(at(4.8, () -> { vis(false, plus, minus, tip); vis(true, boardNodes); }));
        ks.add(new KeyFrame(Duration.seconds(7.5)));
        return finish(a, ks);
    }

    // ---------- 3. shields: status bar green -> yellow -> red ----------
    /**
     * Animation 3: the shield and its green, yellow and red status bar.
     *
     * @return the animation
     */
    private static Anim shields() {
        Anim a = base();
        Circle planet = planetArc(Color.web(Ui.RED));
        Rectangle bar = new Rectangle(0, H - 50, W, 50);
        bar.setFill(Ui.shieldColor(5));
        Text st = txt("SHIELD 5/5", 24, H - 14, 28, "#FFFFFF");
        Circle ast = new Circle(W / 2, -20, 22, Color.web(Ui.YELLOW));
        ast.setStroke(Color.web(Ui.BLACK));
        ast.setStrokeWidth(4);
        Text cap = txt("Each hit turns the bar from green to red", 80, 60, 26, Ui.YELLOW);
        a.pane.getChildren().addAll(planet, ast, bar, st, cap);

        List<KeyFrame> ks = new ArrayList<>();
        ks.add(new KeyFrame(Duration.ZERO, e -> { st.setText("SHIELD 5/5"); planet.setFill(Color.web(Ui.RED)); vis(true, ast); },
                new KeyValue(bar.fillProperty(), Ui.shieldColor(5)), new KeyValue(ast.centerYProperty(), -20.0)));
        for (int i = 0; i < 4; i++) {
            final int left = 4 - i;
            double t0 = 1.5 * i;
            ks.add(new KeyFrame(Duration.seconds(t0 + 1.3), e -> { st.setText("SHIELD " + left + "/5"); planet.setFill(Color.WHITE); vis(false, ast); },
                    new KeyValue(ast.centerYProperty(), H - 90.0), new KeyValue(bar.fillProperty(), Ui.shieldColor(left + 1))));
            ks.add(new KeyFrame(Duration.seconds(t0 + 1.7), e -> planet.setFill(Color.web(Ui.RED)),
                    new KeyValue(bar.fillProperty(), Ui.shieldColor(left))));
            ks.add(at(t0 + 1.5, () -> vis(true, ast)));
        }
        ks.add(new KeyFrame(Duration.seconds(8.0)));
        return finish(a, ks);
    }

    // ---------- 4. levels and difficulty ----------
    /**
     * Animation 4: levels and difficulty.
     *
     * @return the animation
     */
    private static Anim levels() {
        Anim a = base();
        String[] names = {"MOON", "MARS", "SATURN"};
        String[] cols = {"#C9C9C9", Ui.RED, Ui.YELLOW};
        String[] caps = {"Level 1 · Moon: short words, slow asteroids",
                "Level 2 · Mars: longer words, faster asteroids",
                "Level 3 · Saturn: long words, fastest asteroids"};
        double[] widths = {90, 190, 290};
        Circle[] pc = new Circle[3];
        for (int i = 0; i < 3; i++) {
            pc[i] = new Circle(120 + i * 230, 120, 55, Color.web(cols[i]));
            pc[i].setStroke(Color.WHITE);
            pc[i].setStrokeWidth(4);
            a.pane.getChildren().addAll(pc[i], txt("LEVEL " + (i + 1) + " " + names[i], 120 + i * 230 - 62, 205, 20, "#FFFFFF"));
        }
        a.pane.getChildren().addAll(txt(">>", 213, 130, 34, Ui.YELLOW), txt(">>", 443, 130, 34, Ui.YELLOW));
        Text cap = txt("", 30, 255, 24, Ui.YELLOW);
        Rectangle speedBg = new Rectangle(30, 275, 300, 20);
        speedBg.setFill(Color.web("#222222"));
        speedBg.setStroke(Color.WHITE);
        speedBg.setStrokeWidth(3);
        Rectangle speedFill = new Rectangle(30, 275, 10, 20);
        speedFill.setFill(Color.web(Ui.RED));
        Text speedT = txt("ASTEROID SPEED", 345, 292, 20, "#FFFFFF");
        a.pane.getChildren().addAll(cap, speedBg, speedFill, speedT);
        String[] dn = Main.DIFFS;
        Rectangle[] db = new Rectangle[3];
        for (int i = 0; i < 3; i++) {
            db[i] = new Rectangle(30 + i * 215, 340, 195, 50);
            db[i].setFill(Color.web(Ui.BLACK));
            db[i].setStroke(Color.WHITE);
            db[i].setStrokeWidth(3);
            a.pane.getChildren().addAll(db[i], txt(dn[i].toUpperCase(), 30 + i * 215 + 40, 373, 24, "#FFFFFF"));
        }
        Text pick = txt("Pick a difficulty before you start", 30, 330, 20, Ui.CYAN);
        a.pane.getChildren().add(pick);

        List<KeyFrame> ks = new ArrayList<>();
        ks.add(new KeyFrame(Duration.ZERO, e -> { for (Rectangle r : db) r.setFill(Color.web(Ui.BLACK)); },
                new KeyValue(speedFill.widthProperty(), 10.0)));
        for (int i = 0; i < 3; i++) {
            final int k = i;
            ks.add(new KeyFrame(Duration.seconds(1.6 * i), e -> {
                for (int j = 0; j < 3; j++) { pc[j].setStroke(Color.web(j == k ? Ui.YELLOW : "#FFFFFF")); pc[j].setStrokeWidth(j == k ? 9 : 4); }
                cap.setText(caps[k]);
            }, new KeyValue(speedFill.widthProperty(), 10.0 + 0 * k)));
            ks.add(new KeyFrame(Duration.seconds(1.6 * i + 1.4), new KeyValue(speedFill.widthProperty(), widths[i])));
        }
        for (int j = 0; j < 3; j++) {
            final int k = j;
            ks.add(at(5.2 + 0.8 * j, () -> { for (int m = 0; m < 3; m++) db[m].setFill(Color.web(m == k ? Ui.RED : Ui.BLACK)); }));
        }
        ks.add(new KeyFrame(Duration.seconds(8.0)));
        return finish(a, ks);
    }

    // ---------- 5. how to log in ----------
    /**
     * Animation 5: how to log in.
     *
     * @return the animation
     */
    private static Anim login() {
        Anim a = base();
        Rectangle card = new Rectangle(170, 50, 360, 340);
        card.setFill(Color.WHITE);
        card.setStroke(Color.web(Ui.BLACK));
        card.setStrokeWidth(4);
        Rectangle head = new Rectangle(170, 50, 360, 46);
        head.setFill(Color.web(Ui.BLACK));
        Text ht = txt("LOG IN", 192, 83, 28, "#FFFFFF");
        Text ul = txt("USERNAME", 195, 124, 15, "#555555");
        Rectangle ub = new Rectangle(195, 130, 310, 42);
        ub.setFill(Color.WHITE);
        ub.setStroke(Color.web(Ui.BLACK));
        ub.setStrokeWidth(3);
        Text pl = txt("PASSWORD", 195, 196, 15, "#555555");
        Rectangle pb = new Rectangle(195, 202, 310, 42);
        pb.setFill(Color.WHITE);
        pb.setStroke(Color.web(Ui.BLACK));
        pb.setStrokeWidth(3);
        Text user = txt("", 207, 160, 24, Ui.BLACK);
        Text pass = txt("", 207, 232, 24, Ui.BLACK);
        Rectangle btn = new Rectangle(195, 265, 310, 46);
        btn.setStroke(Color.web(Ui.BLACK));
        btn.setStrokeWidth(3);
        Text bt = txt("LOG IN", 302, 297, 26, "#FFFFFF");
        Rectangle linkHi = new Rectangle(240, 330, 220, 32);
        linkHi.setFill(Color.web(Ui.YELLOW));
        Text link = txt("Create account", 262, 354, 22, Ui.BLACK);
        link.setUnderline(true);
        Text cap = txt("", 20, 32, 26, Ui.YELLOW);
        Text welcome = txt("WELCOME BACK, MIKA!", 190, 382, 22, Ui.RED);
        a.pane.getChildren().addAll(card, head, ht, ul, ub, pl, pb, user, pass, btn, bt, linkHi, link, cap, welcome);

        List<KeyFrame> ks = new ArrayList<>();
        ks.add(new KeyFrame(Duration.ZERO, e -> {
            user.setText(""); pass.setText(""); vis(true, linkHi); vis(false, welcome);
            btn.setFill(Color.web(Ui.RED)); cap.setText("1  First time? Press CREATE ACCOUNT");
        }));
        ks.add(at(1.8, () -> { vis(false, linkHi); cap.setText("2  Type your username and password"); }));
        String u = "mika";
        for (int i = 1; i <= u.length(); i++) { final int n = i; ks.add(at(2.0 + 0.25 * i, () -> user.setText(u.substring(0, n)))); }
        for (int i = 1; i <= 4; i++) { final int n = i; ks.add(at(3.3 + 0.25 * i, () -> pass.setText("•".repeat(n)))); }
        ks.add(at(4.8, () -> { cap.setText("3  Press LOG IN"); btn.setFill(Color.web(Ui.YELLOW)); }));
        ks.add(at(5.4, () -> { btn.setFill(Color.web(Ui.RED)); vis(true, welcome); }));
        ks.add(new KeyFrame(Duration.seconds(7.5)));
        return finish(a, ks);
    }

    // ---------- 6. power-ups ----------
    /**
     * Animation 6: power-ups.
     *
     * @return the animation
     */
    private static Anim powerups() {
        Anim a = base();
        Chip[] ch = {new Chip("rocket"), new Chip("moon"), new Chip("star")};
        double[] xs = {50, 290, 500}, y0 = {20, 70, 10};
        Circle[] boom = new Circle[3];
        for (int i = 0; i < 3; i++) {
            ch[i].node.setLayoutX(xs[i]);
            boom[i] = new Circle(xs[i] + 45, y0[i] + 180, 14, Color.web(Ui.YELLOW));
            boom[i].setStroke(Color.web(Ui.RED));
            boom[i].setStrokeWidth(5);
            a.pane.getChildren().addAll(ch[i].node, boom[i]);
        }
        Rectangle k1 = new Rectangle(40, 330, 70, 70), k2 = new Rectangle(380, 330, 70, 70);
        for (Rectangle k : new Rectangle[]{k1, k2}) { k.setFill(Color.web(Ui.BLACK)); k.setStroke(Color.WHITE); k.setStrokeWidth(4); }
        Text t1 = txt("1", 66, 380, 44, "#FFFFFF"), t2 = txt("3", 406, 380, 44, "#FFFFFF");
        Text l1 = txt("SLOW", 125, 375, 28, Ui.CYAN), l2 = txt("BLAST", 465, 375, 28, Ui.CYAN);
        Text cap = txt("", 30, 290, 26, Ui.YELLOW);
        a.pane.getChildren().addAll(k1, k2, t1, t2, l1, l2, cap);

        List<KeyFrame> ks = new ArrayList<>();
        ks.add(new KeyFrame(Duration.ZERO, e -> {
            for (Chip c : ch) vis(true, c.node);
            for (Circle b : boom) vis(false, b);
            k1.setFill(Color.web(Ui.BLACK)); k2.setFill(Color.web(Ui.BLACK));
            cap.setText("Type coloured asteroids to earn power-ups");
        }, new KeyValue(ch[0].node.layoutYProperty(), y0[0]), new KeyValue(ch[1].node.layoutYProperty(), y0[1]),
                new KeyValue(ch[2].node.layoutYProperty(), y0[2])));
        ks.add(new KeyFrame(Duration.seconds(2.0), e -> { k1.setFill(Color.web(Ui.RED)); cap.setText("Press 1: Slow Time for 5 seconds"); },
                new KeyValue(ch[0].node.layoutYProperty(), y0[0] + 110), new KeyValue(ch[1].node.layoutYProperty(), y0[1] + 110),
                new KeyValue(ch[2].node.layoutYProperty(), y0[2] + 110)));
        ks.add(new KeyFrame(Duration.seconds(4.0), e -> k1.setFill(Color.web(Ui.BLACK)),
                new KeyValue(ch[0].node.layoutYProperty(), y0[0] + 160), new KeyValue(ch[1].node.layoutYProperty(), y0[1] + 160),
                new KeyValue(ch[2].node.layoutYProperty(), y0[2] + 160)));
        ks.add(new KeyFrame(Duration.seconds(4.4), e -> {
            k2.setFill(Color.web(Ui.RED)); cap.setText("Press 3: Mega Blast clears the screen");
            for (Chip c : ch) vis(false, c.node);
            for (Circle b : boom) vis(true, b);
        }, new KeyValue(boom[0].scaleXProperty(), 0.3), new KeyValue(boom[0].scaleYProperty(), 0.3), new KeyValue(boom[0].opacityProperty(), 1.0),
                new KeyValue(boom[1].scaleXProperty(), 0.3), new KeyValue(boom[1].scaleYProperty(), 0.3), new KeyValue(boom[1].opacityProperty(), 1.0),
                new KeyValue(boom[2].scaleXProperty(), 0.3), new KeyValue(boom[2].scaleYProperty(), 0.3), new KeyValue(boom[2].opacityProperty(), 1.0)));
        ks.add(new KeyFrame(Duration.seconds(5.1),
                new KeyValue(boom[0].scaleXProperty(), 5.0), new KeyValue(boom[0].scaleYProperty(), 5.0), new KeyValue(boom[0].opacityProperty(), 0.0),
                new KeyValue(boom[1].scaleXProperty(), 5.0), new KeyValue(boom[1].scaleYProperty(), 5.0), new KeyValue(boom[1].opacityProperty(), 0.0),
                new KeyValue(boom[2].scaleXProperty(), 5.0), new KeyValue(boom[2].scaleYProperty(), 5.0), new KeyValue(boom[2].opacityProperty(), 0.0)));
        ks.add(new KeyFrame(Duration.seconds(6.5)));
        return finish(a, ks);
    }
}
