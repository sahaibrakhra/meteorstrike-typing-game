package meteorstrike;

import javafx.animation.Interpolator;
import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.Timeline;
import javafx.beans.property.SimpleDoubleProperty;
import javafx.event.EventHandler;
import javafx.geometry.Point2D;
import javafx.scene.Cursor;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.effect.BlurType;
import javafx.scene.effect.DropShadow;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.Pane;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.scene.paint.CycleMethod;
import javafx.scene.paint.LinearGradient;
import javafx.scene.paint.Paint;
import javafx.scene.paint.RadialGradient;
import javafx.scene.paint.Stop;
import javafx.scene.shape.ArcType;
import javafx.scene.shape.StrokeLineCap;
import javafx.util.Duration;

import java.util.Random;

/**
 * Code-drawn art (no image files): astronaut mascot, per-level night skies, per-level planet surfaces and the
 * menu planet scene. Levels: 1 = Moon, 2 = Mars, 3 = Saturn.
 * 
 * @author Lance Zou
 * @author Sahaib Rakhra
 */
public final class Sprites {
    /** Outline colour. */
    private static final Color INK = Color.web(Ui.BLACK);
    /** The palette red. */
    private static final Color RED = Color.web(Ui.RED);
    /** The palette yellow. */
    private static final Color YELLOW = Color.web(Ui.YELLOW);
    /** The palette cyan. */
    private static final Color CYAN = Color.web(Ui.CYAN);

    /** Holds static drawing code only, so it is never created. */
    private Sprites() {}

    // =====================================================================================
    // helpers
    // =====================================================================================
    /**
     * Maps a level to one of the three drawn planets.
     *
     * @param level the level number
     * @return 1 (Moon), 2 (Mars) or 3 (Saturn)
     */
    private static int lvl(int level) { return Math.max(1, Math.min(3, level)); }

    /**
     * Draws a filled rounded box with a thick black outline.
     *
     * @param g    where to draw
     * @param x    the left edge
     * @param y    the top edge
     * @param w    the width
     * @param h    the height
     * @param arc  the corner rounding
     * @param fill the fill
     */
    private static void box(GraphicsContext g, double x, double y, double w, double h, double arc, Paint fill) {
        g.setFill(fill);
        g.fillRoundRect(x, y, w, h, arc, arc);
        g.setStroke(INK);
        g.setLineWidth(5);
        g.strokeRoundRect(x, y, w, h, arc, arc);
    }

    /**
     * Draws a filled oval with a thick black outline.
     *
     * @param g    where to draw
     * @param cx   the centre x
     * @param cy   the centre y
     * @param rx   the horizontal radius
     * @param ry   the vertical radius
     * @param fill the fill
     */
    private static void ball(GraphicsContext g, double cx, double cy, double rx, double ry, Paint fill) {
        g.setFill(fill);
        g.fillOval(cx - rx, cy - ry, rx * 2, ry * 2);
        g.setStroke(INK);
        g.setLineWidth(5);
        g.strokeOval(cx - rx, cy - ry, rx * 2, ry * 2);
    }

    /**
     * Limits drawing to a circle until the next restore.
     *
     * @param g  where to draw
     * @param cx the centre x
     * @param cy the centre y
     * @param r  the radius
     */
    private static void clipCircle(GraphicsContext g, double cx, double cy, double r) {
        g.beginPath();
        g.arc(cx, cy, r, r, 0, 360);
        g.closePath();
        g.clip();
    }

    // =====================================================================================
    // astronaut mascot
    // =====================================================================================
    // ---- Kerbal-style astronaut: big round helmet, green face, huge eyes ----
    /** Colour of the astronaut's suit. */
    private static final Color ORANGE = Color.web("#F5821F");
    /** Where the astronaut's eyes sit and how big they are, in unscaled drawing units. */
    private static final double EYE_Y = 122, EYE_LX = 133, EYE_RX = 167, EYE_RAD_X = 17, EYE_RAD_Y = 22;

    /**
     * Blends between two values.
     *
     * @param a the value at t = 0
     * @param b the value at t = 1
     * @param t how far to blend, 0 to 1
     * @return the blended value
     */
    private static double lerp(double a, double b, double t) { return a + (b - a) * t; }

    /**
     * Everything except the eyes. armL / armR = arm angles in degrees; mood 0 = smile, 1 = happy, 2 = ouch.
     *
     * @param g    where to draw
     * @param armL the left arm angle in degrees
     * @param armR the right arm angle in degrees
     * @param mood the face to draw
     */
    private static void drawKerbalBody(GraphicsContext g, double armL, double armR, int mood) {
        g.setLineCap(StrokeLineCap.ROUND);
        Color white = Color.web("#F2F2F2");
        Color grey = Color.web("#5A5A66");

        g.setStroke(INK);                                           // helmet antenna
        g.setLineWidth(5);
        g.strokeLine(196, 78, 212, 46);
        ball(g, 213, 42, 7, 7, ORANGE);

        box(g, 66, 188, 168, 104, 24, ORANGE);                      // parachute pack
        box(g, 78, 202, 144, 14, 5, Color.web("#C85F10"));

        box(g, 104, 296, 42, 76, 14, white);                        // short legs
        box(g, 154, 296, 42, 76, 14, white);
        box(g, 96, 358, 58, 52, 14, grey);                          // chunky boots
        box(g, 146, 358, 58, 52, 14, grey);
        g.setFill(ORANGE);
        g.fillRect(101, 396, 48, 8);
        g.fillRect(151, 396, 48, 8);

        g.save();                                                   // left arm
        g.translate(92, 212);
        g.rotate(armL);
        box(g, -17, -10, 34, 80, 15, white);
        box(g, -19, 56, 38, 14, 5, ORANGE);
        ball(g, 0, 82, 19, 18, ORANGE);
        g.restore();

        box(g, 94, 178, 112, 126, 30, white);                       // torso
        box(g, 96, 282, 108, 16, 0, ORANGE);                        // waist band
        box(g, 118, 206, 64, 40, 8, INK);                           // chest panel
        g.setFill(CYAN);
        g.fillOval(127, 220, 11, 11);
        g.setFill(YELLOW);
        g.fillOval(145, 220, 11, 11);
        g.setFill(RED);
        g.fillOval(163, 220, 11, 11);

        g.save();                                                   // right arm
        g.translate(208, 212);
        g.rotate(armR);
        box(g, -17, -10, 34, 80, 15, white);
        box(g, -19, 56, 38, 14, 5, ORANGE);
        ball(g, 0, 82, 19, 18, ORANGE);
        g.restore();

        box(g, 112, 168, 76, 24, 10, ORANGE);                       // neck ring
        ball(g, 150, 115, 72, 66, white);                           // big round helmet
        ball(g, 150, 124, 54, 46, new LinearGradient(0, 0, 0, 1, true, CycleMethod.NO_CYCLE,
                new Stop(0, Color.web("#93E35E")), new Stop(1, Color.web("#3F9A2E"))));   // green face in the visor
        g.setStroke(INK);                                           // mouth
        g.setFill(INK);
        g.setLineWidth(4);
        if (mood == 1) {                                            // happy: open grin
            g.fillArc(136, 142, 28, 24, 180, 180, ArcType.CHORD);
            g.setFill(Color.web("#E0505A"));
            g.fillOval(144, 156, 12, 7);
        } else if (mood == 2) {                                     // ouch: round mouth
            g.fillOval(143, 148, 14, 18);
        } else {
            g.strokeArc(136, 146, 28, 16, 200, 140, ArcType.OPEN);
        }
    }

    /**
     * How far a pupil at (ex, ey) shifts to look toward (mx, my).
     *
     * @param ex the eye centre x
     * @param ey the eye centre y
     * @param mx the x position to look at
     * @param my the y position to look at
     * @return the pupil offset as {x, y}
     */
    private static double[] look(double ex, double ey, double mx, double my) {
        double dx = mx - ex, dy = my - ey, d = Math.hypot(dx, dy);
        if (d < 1) return new double[]{0, 0};
        double f = Math.min(1, d / 120);
        return new double[]{dx / d * f * 7, dy / d * f * 10};
    }

    /**
     * Draws one eye with its pupil and glint.
     *
     * @param g  where to draw
     * @param ex the eye centre x
     * @param ey the eye centre y
     * @param ox the pupil's x offset
     * @param oy the pupil's y offset
     * @param ps the pupil size (1 = normal)
     */
    private static void eye(GraphicsContext g, double ex, double ey, double ox, double oy, double ps) {
        g.setFill(Color.WHITE);
        g.fillOval(ex - EYE_RAD_X, ey - EYE_RAD_Y, EYE_RAD_X * 2, EYE_RAD_Y * 2);
        g.save();
        g.beginPath();
        g.arc(ex, ey, EYE_RAD_X, EYE_RAD_Y, 0, 360);
        g.closePath();
        g.clip();
        g.setFill(INK);
        g.fillOval(ex + ox - 10 * ps, ey + oy - 12 * ps, 20 * ps, 24 * ps);
        g.setFill(Color.WHITE);
        g.fillOval(ex + ox - 5 * ps, ey + oy - 8 * ps, 6 * ps, 7 * ps);             // glint
        g.restore();
        g.setStroke(INK);
        g.setLineWidth(4);
        g.strokeOval(ex - EYE_RAD_X, ey - EYE_RAD_Y, EYE_RAD_X * 2, EYE_RAD_Y * 2);
    }

    /**
     * Eyes + visor glare. l / r = pupil offsets of the left / right eye, ps = pupil size (1 = normal).
     *
     * @param g  where to draw
     * @param l  the left pupil offset
     * @param r  the right pupil offset
     * @param ps the pupil size
     */
    private static void drawKerbalEyes(GraphicsContext g, double[] l, double[] r, double ps) {
        eye(g, EYE_LX, EYE_Y, l[0], l[1], ps);
        eye(g, EYE_RX, EYE_Y, r[0], r[1], ps);
        g.save();
        g.translate(122, 98);
        g.rotate(-28);
        g.setFill(Color.web("#FFFFFF", 0.5));
        g.fillOval(-14, -5, 28, 10);
        g.restore();
    }

    /**
     * A floating, slightly tilted astronaut that bobs and drifts. Eyes can follow the mouse ({@code trackMouse}) or be
     * pointed with {@link #lookAtScene}. {@link #cheer(boolean)} and {@link #hurt()} play reactions.
     */
    public static final class Astro {
        /** The node to add to a screen. */
        public final StackPane root;
        /** Scale, and the scaled width and height. */
        private final double k, w, h;
        /** The body and the eyes are drawn on separate canvases, so looking around only repaints the eyes. */
        private final Canvas body, eyes;
        /** Drawing contexts for the body and eye canvases. */
        private final GraphicsContext bg, eg;
        /** The rig holds the drawing and bobs; react moves for cheers and hurts. */
        private final Pane rig, react;
        /** Arm pose: 0 = arms down, 1 = arms up. */
        private final SimpleDoubleProperty pose = new SimpleDoubleProperty(0);
        /** The normal red shadow and the glow shown when hurt. */
        private final DropShadow shadow, hurtGlow;
        /** The endless bob and side-to-side drift. */
        private final Timeline bob, drift;
        /** Turns mouse movement into looking, when mouse tracking is on. */
        private final EventHandler<MouseEvent> track;
        /** Face: 0 = smile, 1 = happy, 2 = ouch. */
        private int mood = 0;
        /** Pupil size, 1 = normal. */
        private double pupil = 1.0;
        /** Pupil offsets of the left and right eye. */
        private double[] offL = {-5, 2}, offR = {-5, 2};
        /** The reaction now playing, or null. */
        private Timeline reactTl;
        /** Until when (in milliseconds) a hurt or big cheer blocks small cheers. */
        private long hurtUntil = 0, bigUntil = 0;

        /**
         * Creates an astronaut.
         *
         * @param k          the scale (1 = 300 x 430)
         * @param trackMouse true if the eyes follow the mouse
         * @param tilt       the resting tilt in degrees
         */
        Astro(double k, boolean trackMouse, double tilt) {
            this.k = k;
            this.w = 300 * k;
            this.h = 430 * k;
            body = new Canvas(w, h);
            eyes = new Canvas(w, h);
            bg = body.getGraphicsContext2D();
            eg = eyes.getGraphicsContext2D();
            double so = Math.max(2, 8 * k);
            shadow = new DropShadow(BlurType.THREE_PASS_BOX, RED, 0, 1, so, so);
            hurtGlow = new DropShadow(BlurType.GAUSSIAN, Color.web("#FF2030"), 26, 0.85, 0, 0);
            body.setEffect(shadow);

            rig = new Pane(body, eyes);
            fixSize(rig);
            rig.setRotate(tilt);
            react = new Pane(rig);
            fixSize(react);
            root = new StackPane(react);
            fixSize(root);

            pose.addListener((o, a, b) -> drawBody());
            drawBody();
            drawEyes();

            double amp = 8 + 6 * k;                                  // gentle zero-g bob, sway and drift
            bob = new Timeline(
                    new KeyFrame(Duration.ZERO, new KeyValue(rig.translateYProperty(), 0.0),
                            new KeyValue(rig.rotateProperty(), tilt - 2.5)),
                    new KeyFrame(Duration.seconds(2.1), new KeyValue(rig.translateYProperty(), -amp, Interpolator.EASE_BOTH),
                            new KeyValue(rig.rotateProperty(), tilt + 2.5, Interpolator.EASE_BOTH)));
            bob.setAutoReverse(true);
            bob.setCycleCount(Timeline.INDEFINITE);
            drift = new Timeline(
                    new KeyFrame(Duration.ZERO, new KeyValue(rig.translateXProperty(), -5.0)),
                    new KeyFrame(Duration.seconds(3.3), new KeyValue(rig.translateXProperty(), 5.0, Interpolator.EASE_BOTH)));
            drift.setAutoReverse(true);
            drift.setCycleCount(Timeline.INDEFINITE);

            track = e -> lookAtScene(e.getSceneX(), e.getSceneY());
            root.sceneProperty().addListener((o, old, sc) -> {
                if (old != null) old.removeEventFilter(MouseEvent.MOUSE_MOVED, track);
                if (sc == null) {
                    bob.pause();
                    drift.pause();
                } else {
                    bob.play();
                    drift.play();
                    if (trackMouse) sc.addEventFilter(MouseEvent.MOUSE_MOVED, track);
                }
            });
            root.setCursor(Cursor.HAND);
            root.setOnMouseClicked(e -> cheer(true));                // click him to make him cheer
        }

        /**
         * Fixes a region to the astronaut's size.
         *
         * @param r the region
         */
        private void fixSize(Region r) {
            r.setMinSize(w, h);
            r.setPrefSize(w, h);
            r.setMaxSize(w, h);
        }

        /** Repaints the body with the current pose and mood. */
        private void drawBody() {
            bg.clearRect(0, 0, w, h);
            bg.save();
            bg.scale(k, k);
            drawKerbalBody(bg, lerp(20, 150, pose.get()), lerp(-24, -150, pose.get()), mood);
            bg.restore();
        }

        /** Repaints the eyes with the current pupil offsets and size. */
        private void drawEyes() {
            eg.clearRect(0, 0, w, h);
            eg.save();
            eg.scale(k, k);
            drawKerbalEyes(eg, offL, offR, pupil);
            eg.restore();
        }

        /**
         * Points the eyes, repainting only if they moved noticeably.
         *
         * @param l the left pupil offset
         * @param r the right pupil offset
         */
        private void setLook(double[] l, double[] r) {
            if (Math.abs(l[0] - offL[0]) + Math.abs(l[1] - offL[1]) + Math.abs(r[0] - offR[0]) + Math.abs(r[1] - offR[1]) < 0.5) return;
            offL = l;
            offR = r;
            drawEyes();
        }

        /**
         * Look toward a point given in scene coordinates (e.g. the mouse, or a falling asteroid).
         *
         * @param sx the scene x position
         * @param sy the scene y position
         */
        public void lookAtScene(double sx, double sy) {
            Point2D p = eyes.sceneToLocal(sx, sy);
            if (p == null) return;
            double px = p.getX() / k, py = p.getY() / k;
            setLook(look(EYE_LX, EYE_Y, px, py), look(EYE_RX, EYE_Y, px, py));
        }

        /** Look up and to the right (toward the sky). */
        public void lookDefault() { setLook(new double[]{5, -6}, new double[]{5, -6}); }

        /**
         * Happy reaction. big = arms up + bigger hop (word finished); small = quick hop (correct letter).
         *
         * @param big true for the big reaction, false for the small one
         */
        public void cheer(boolean big) {
            long now = System.currentTimeMillis();
            if (!big && (now < hurtUntil || now < bigUntil)) return;
            if (big) bigUntil = now + 450;
            if (reactTl != null) reactTl.stop();
            mood = 1;
            pupil = 1.0;
            body.setEffect(shadow);
            drawBody();
            drawEyes();
            double hop = big ? -26 : -11;
            double end = big ? 720 : 360;
            reactTl = new Timeline(
                    new KeyFrame(Duration.ZERO, new KeyValue(react.translateYProperty(), react.getTranslateY()),
                            new KeyValue(react.translateXProperty(), react.getTranslateX()),
                            new KeyValue(react.rotateProperty(), react.getRotate()), new KeyValue(pose, pose.get())),
                    new KeyFrame(Duration.millis(140), new KeyValue(react.translateYProperty(), hop, Interpolator.EASE_OUT),
                            new KeyValue(react.rotateProperty(), big ? -9 : -4, Interpolator.EASE_BOTH),
                            new KeyValue(pose, big ? 1.0 : 0.45, Interpolator.EASE_OUT)),
                    new KeyFrame(Duration.millis(end * 0.55), new KeyValue(react.translateYProperty(), hop * 0.7),
                            new KeyValue(react.rotateProperty(), big ? 9 : 4, Interpolator.EASE_BOTH)),
                    new KeyFrame(Duration.millis(end), new KeyValue(react.translateYProperty(), 0.0, Interpolator.EASE_IN),
                            new KeyValue(react.translateXProperty(), 0.0), new KeyValue(react.rotateProperty(), 0.0),
                            new KeyValue(pose, 0.0, Interpolator.EASE_BOTH)));
            reactTl.setOnFinished(e -> { mood = 0; drawBody(); });
            reactTl.play();
        }

        /** Ouch reaction (shield damaged): shake, round mouth, tiny pupils, red glow. */
        public void hurt() {
            hurtUntil = System.currentTimeMillis() + 650;
            if (reactTl != null) reactTl.stop();
            mood = 2;
            pupil = 0.45;
            body.setEffect(hurtGlow);
            pose.set(0.35);
            drawBody();
            drawEyes();
            reactTl = new Timeline(new KeyFrame(Duration.ZERO,
                    new KeyValue(react.translateXProperty(), react.getTranslateX()),
                    new KeyValue(react.translateYProperty(), react.getTranslateY()),
                    new KeyValue(react.rotateProperty(), react.getRotate())));
            for (int i = 1; i <= 6; i++) {
                double sgn = (i % 2 == 0) ? -1 : 1, fade = 1 - i / 7.0;
                reactTl.getKeyFrames().add(new KeyFrame(Duration.millis(i * 60),
                        new KeyValue(react.translateXProperty(), sgn * 10 * fade),
                        new KeyValue(react.rotateProperty(), sgn * 14 * fade),
                        new KeyValue(react.translateYProperty(), -6 * fade)));
            }
            reactTl.getKeyFrames().add(new KeyFrame(Duration.millis(480),
                    new KeyValue(react.translateXProperty(), 0.0), new KeyValue(react.translateYProperty(), 0.0),
                    new KeyValue(react.rotateProperty(), 0.0), new KeyValue(pose, 0.0)));
            reactTl.setOnFinished(e -> {
                mood = 0;
                pupil = 1.0;
                body.setEffect(shadow);
                drawBody();
                drawEyes();
            });
            reactTl.play();
        }
    }

    /**
     * Floating astronaut at scale k (1.0 = 300 x 430), tilted by tilt degrees (positive leans right).
     *
     * @param k          the scale
     * @param trackMouse true if the eyes follow the mouse
     * @param tilt       the tilt in degrees
     * @return the astronaut
     */
    public static Astro astro(double k, boolean trackMouse, double tilt) {
        return new Astro(k, trackMouse, tilt);
    }

    /**
     * Big mascot for the login screen; his eyes follow the mouse cursor.
     *
     * @return the astronaut's node
     */
    public static StackPane astronaut() {
        return astro(1.0, true, -8).root;
    }

    // =====================================================================================
    // celestial bodies
    // =====================================================================================
    /**
     * Draws the Earth with its atmosphere glow.
     *
     * @param g  where to draw
     * @param cx the centre x
     * @param cy the centre y
     * @param r  the radius
     */
    private static void earth(GraphicsContext g, double cx, double cy, double r) {
        g.setFill(new RadialGradient(0, 0, cx, cy, r * 1.5, false, CycleMethod.NO_CYCLE,
                new Stop(0.6, Color.web("#6EC6FF", 0.35)), new Stop(1, Color.web("#6EC6FF", 0))));
        g.fillOval(cx - r * 1.5, cy - r * 1.5, r * 3, r * 3);                      // atmosphere glow
        g.setFill(new RadialGradient(0, 0, cx - r * 0.4, cy - r * 0.4, r * 1.6, false, CycleMethod.NO_CYCLE,
                new Stop(0, Color.web("#7FD0FF")), new Stop(1, Color.web("#0B3F8F"))));
        g.fillOval(cx - r, cy - r, r * 2, r * 2);
        g.save();
        clipCircle(g, cx, cy, r);
        g.setFill(Color.web("#3FAE57"));                                            // continents
        g.fillOval(cx - r * 0.65, cy - r * 0.35, r * 0.75, r * 0.45);
        g.fillOval(cx + r * 0.0, cy + r * 0.1, r * 0.6, r * 0.5);
        g.fillOval(cx - r * 0.2, cy - r * 0.75, r * 0.5, r * 0.25);
        g.setFill(Color.web("#FFFFFF", 0.6));                                       // clouds
        g.fillOval(cx - r * 0.7, cy + r * 0.2, r * 0.8, r * 0.2);
        g.fillOval(cx + r * 0.1, cy - r * 0.45, r * 0.7, r * 0.18);
        g.setFill(Color.web("#000010", 0.5));                                       // night side
        g.fillOval(cx + r * 0.5 - r, cy - r, r * 2, r * 2);
        g.restore();
        g.setStroke(INK);
        g.setLineWidth(Math.max(1.5, r * 0.07));
        g.strokeOval(cx - r, cy - r, r * 2, r * 2);
    }

    /**
     * Draws a shaded moon with craters.
     *
     * @param g  where to draw
     * @param cx the centre x
     * @param cy the centre y
     * @param r  the radius
     * @param c1 the light colour
     * @param c2 the dark colour
     */
    private static void moonBody(GraphicsContext g, double cx, double cy, double r, String c1, String c2) {
        g.setFill(new RadialGradient(0, 0, cx - r * 0.4, cy - r * 0.4, r * 1.7, false, CycleMethod.NO_CYCLE,
                new Stop(0, Color.web(c1)), new Stop(1, Color.web(c2))));
        g.fillOval(cx - r, cy - r, r * 2, r * 2);
        g.save();
        clipCircle(g, cx, cy, r);
        g.setFill(Color.web("#000000", 0.18));
        g.fillOval(cx - r * 0.55, cy - r * 0.45, r * 0.5, r * 0.5);
        g.fillOval(cx + r * 0.15, cy + r * 0.05, r * 0.4, r * 0.4);
        g.fillOval(cx - r * 0.25, cy + r * 0.4, r * 0.3, r * 0.3);
        g.setFill(Color.web("#000010", 0.35));
        g.fillOval(cx + r * 0.5 - r, cy - r, r * 2, r * 2);
        g.restore();
        g.setStroke(INK);
        g.setLineWidth(Math.max(1.5, r * 0.1));
        g.strokeOval(cx - r, cy - r, r * 2, r * 2);
    }

    /**
     * Draws half of Saturn's rings, so the planet can sit between the two halves.
     *
     * @param g    where to draw
     * @param cx   the centre x
     * @param cy   the centre y
     * @param r    the planet's radius
     * @param back true for the half behind the planet
     */
    private static void ring(GraphicsContext g, double cx, double cy, double r, boolean back) {
        g.save();
        g.translate(cx, cy);
        g.rotate(-18);
        double rx = r * 1.85, ry = r * 0.42;
        double[] sc = {1.0, 0.9, 0.8};
        String[] col = {"#E8D08A", "#C7A55A", "#F3E2AE"};
        double[] wd = {0.09, 0.07, 0.05};
        for (int i = 0; i < 3; i++) {
            g.setStroke(Color.web(col[i]));
            g.setLineWidth(Math.max(1.5, r * wd[i]));
            g.strokeArc(-rx * sc[i], -ry * sc[i], rx * 2 * sc[i], ry * 2 * sc[i], back ? 0 : 180, 180, ArcType.OPEN);
        }
        g.restore();
    }

    /**
     * A whole planet for level 1 (Moon), 2 (Mars) or 3 (Saturn, with rings).
     *
     * @param g  where to draw
     * @param lv the drawn planet, 1 to 3
     * @param cx the centre x
     * @param cy the centre y
     * @param r  the radius
     */
    private static void planet(GraphicsContext g, int lv, double cx, double cy, double r) {
        if (lv == 3) ring(g, cx, cy, r, true);
        String a = lv == 1 ? "#F1F1F1" : (lv == 2 ? "#FF8A5C" : "#FBE6A0");
        String b = lv == 1 ? "#7D7D88" : (lv == 2 ? "#8A1A0C" : "#B2822E");
        g.setFill(new RadialGradient(0, 0, cx - r * 0.4, cy - r * 0.45, r * 1.7, false, CycleMethod.NO_CYCLE,
                new Stop(0, Color.web(a)), new Stop(1, Color.web(b))));
        g.fillOval(cx - r, cy - r, r * 2, r * 2);
        g.save();
        clipCircle(g, cx, cy, r);
        Random q = new Random(lv * 99L);
        if (lv == 1) {
            for (int i = 0; i < 9; i++) {
                double ang = q.nextDouble() * Math.PI * 2, d = Math.sqrt(q.nextDouble()) * r * 0.85;
                double x = cx + Math.cos(ang) * d, y = cy + Math.sin(ang) * d, cr = r * (0.06 + q.nextDouble() * 0.14);
                g.setFill(Color.web("#3A3A44", 0.28));
                g.fillOval(x - cr, y - cr, cr * 2, cr * 2);
                g.setStroke(Color.web("#FFFFFF", 0.35));
                g.setLineWidth(Math.max(1, r * 0.02));
                g.strokeArc(x - cr, y - cr, cr * 2, cr * 2, 200, 140, ArcType.OPEN);
            }
        } else if (lv == 2) {
            g.setFill(Color.web("#5A140A", 0.35));
            for (int i = 0; i < 5; i++) {
                double x = cx + (q.nextDouble() - 0.5) * r * 1.4, y = cy + (q.nextDouble() - 0.3) * r * 1.2;
                g.fillOval(x - r * 0.3, y - r * 0.12, r * 0.6, r * 0.24);
            }
            g.setFill(Color.web("#FFFFFF", 0.9));                                   // polar caps
            g.fillOval(cx - r * 0.5, cy - r * 1.08, r * 1.0, r * 0.36);
            g.fillOval(cx - r * 0.3, cy + r * 0.88, r * 0.6, r * 0.2);
        } else {
            for (int i = 0; i < 7; i++) {
                double y = cy - r + i * (2 * r / 7);
                g.setFill(i % 2 == 0 ? Color.web("#8C5F1C", 0.22) : Color.web("#FFFFFF", 0.15));
                g.fillRect(cx - r, y, r * 2, r * 0.17);
            }
        }
        g.setFill(Color.web("#000010", 0.38));                                      // night side
        g.fillOval(cx + r * 0.45 - r, cy - r, r * 2, r * 2);
        g.restore();
        g.setStroke(INK);
        g.setLineWidth(Math.max(1.5, r * 0.08));
        g.strokeOval(cx - r, cy - r, r * 2, r * 2);
        if (lv == 3) ring(g, cx, cy, r, false);
    }

    /**
     * Jupiter (banded gas giant with the Great Red Spot), seen from Saturn's surface in level 3.
     *
     * @param g  where to draw
     * @param cx the centre x
     * @param cy the centre y
     * @param r  the radius
     */
    private static void jupiter(GraphicsContext g, double cx, double cy, double r) {
        g.setFill(new RadialGradient(0, 0, cx - r * 0.4, cy - r * 0.45, r * 1.7, false, CycleMethod.NO_CYCLE,
                new Stop(0, Color.web("#F2D8B0")), new Stop(1, Color.web("#8A5A3A"))));
        g.fillOval(cx - r, cy - r, r * 2, r * 2);
        g.save();
        clipCircle(g, cx, cy, r);
        String[] cols = {"#B5703F", "#F6E3C4", "#7A4A30", "#E4B488", "#A5603A", "#F6E3C4", "#8A5538", "#D9A878", "#B5703F"};
        double[] hs = {0.10, 0.14, 0.09, 0.16, 0.12, 0.10, 0.14, 0.09, 0.12};
        double y = cy - r;
        for (int i = 0; i < cols.length; i++) {
            double bh = r * 2 * hs[i];
            g.setFill(Color.web(cols[i], 0.38));
            g.fillRect(cx - r, y, r * 2, bh);
            y += bh * 1.12;
        }
        g.setFill(Color.web("#C2452D", 0.92));                                      // Great Red Spot
        g.fillOval(cx + r * 0.0, cy + r * 0.28, r * 0.52, r * 0.30);
        g.setStroke(Color.web("#F6C9A8", 0.8));
        g.setLineWidth(Math.max(1, r * 0.03));
        g.strokeOval(cx + r * 0.0, cy + r * 0.28, r * 0.52, r * 0.30);
        g.setFill(Color.web("#000010", 0.38));                                      // night side
        g.fillOval(cx + r * 0.45 - r, cy - r, r * 2, r * 2);
        g.restore();
        g.setStroke(INK);
        g.setLineWidth(Math.max(1.5, r * 0.07));
        g.strokeOval(cx - r, cy - r, r * 2, r * 2);
    }

    /**
     * Planet picture for the level-select screen (170 x 150): the planet you are playing on.
     *
     * @param level the drawn planet, 1 to 3
     * @return the picture
     */
    public static Canvas planetIcon(int level) {
        int lv = lvl(level);
        Canvas c = new Canvas(170, 150);
        GraphicsContext g = c.getGraphicsContext2D();
        g.setLineCap(StrokeLineCap.ROUND);
        planet(g, lv, 85, 75, lv == 3 ? 44 : 58);
        c.setEffect(new DropShadow(BlurType.THREE_PASS_BOX, Color.web("#000000", 0.6), 0, 1, 5, 5));
        return c;
    }

    // =====================================================================================
    // night sky per level
    // =====================================================================================
    /**
     * Night sky. Level 1 (Moon): black sky, bright stars, Earth. Level 2 (Mars): dusty rust-coloured sky, two
     * moons, a small cold sun. Level 3 (Saturn): violet sky with nebulae, Jupiter, moons and Saturn's rings arching overhead.
     * {@code bodies=false} leaves out the big celestial bodies (used for the small menu scene).
     *
     * @param level  the drawn planet, 1 to 3
     * @param w      the width
     * @param h      the height
     * @param bodies true to draw the big celestial bodies
     * @return the sky
     */
    public static Canvas sky(int level, double w, double h, boolean bodies) {
        int lv = lvl(level);
        double k = Math.min(w / 1280.0, h / 720.0);
        Canvas c = new Canvas(w, h);
        GraphicsContext g = c.getGraphicsContext2D();
        g.setLineCap(StrokeLineCap.ROUND);

        String[][] gr = {{"#000004", "#070A1C", "#181C33"}, {"#08040F", "#2B1018", "#7A3522"}, {"#04021A", "#1C1055", "#5B3490"}};
        String[] s = gr[lv - 1];
        g.setFill(new LinearGradient(0, 0, 0, 1, true, CycleMethod.NO_CYCLE,
                new Stop(0, Color.web(s[0])), new Stop(0.65, Color.web(s[1])), new Stop(1, Color.web(s[2]))));
        g.fillRect(0, 0, w, h);

        Random q = new Random(lv * 31L + 7);

        String[][] nb = {{"#5A6BD8", "#8A9BFF"}, {"#C8502A", "#7A2A55"}, {"#C03CCF", "#2FB6E8", "#6A4BE0"}};
        int blobs = lv == 3 ? 5 : 3;
        for (int i = 0; i < blobs; i++) {
            String col = nb[lv - 1][i % nb[lv - 1].length];
            double cx = q.nextDouble() * w, cy = q.nextDouble() * h * 0.7;
            double rad = (150 + q.nextDouble() * 220) * k * (lv == 3 ? 1.2 : 0.9);
            double al = lv == 1 ? 0.10 : 0.17;
            g.setFill(new RadialGradient(0, 0, cx, cy, rad, false, CycleMethod.NO_CYCLE,
                    new Stop(0, Color.web(col, al)), new Stop(1, Color.web(col, 0))));
            g.fillOval(cx - rad, cy - rad, rad * 2, rad * 2);
        }

        int n = (int) (w * h / (lv == 1 ? 1700 : 2400));
        for (int i = 0; i < n; i++) {
            double x = q.nextDouble() * w, y = q.nextDouble() * h;
            double fade = lv == 2 ? 1 - 0.85 * (y / h) : 1 - 0.4 * (y / h);
            double r = 0.5 + q.nextDouble() * 1.5;
            int t = q.nextInt(10);
            String col = t == 0 ? "#FFE9A8" : (t == 1 ? "#A8D8FF" : "#FFFFFF");
            g.setFill(Color.web(col, (0.35 + q.nextDouble() * 0.65) * fade));
            g.fillOval(x, y, r * 2, r * 2);
        }
        int sparkles = w > 600 ? 14 : 2;
        for (int i = 0; i < sparkles; i++) {
            double x = q.nextDouble() * w, y = q.nextDouble() * h * 0.7;
            g.setFill(Color.web("#FFFFFF", 0.9));
            g.fillOval(x - 1.8, y - 1.8, 3.6, 3.6);
            g.setStroke(Color.web("#FFFFFF", 0.55));
            g.setLineWidth(1);
            g.strokeLine(x - 7, y, x + 7, y);
            g.strokeLine(x, y - 7, x, y + 7);
        }

        if (bodies) {
            if (lv == 1) {
                earth(g, w * 0.76, h * 0.27, 66 * k);
            } else if (lv == 2) {
                moonBody(g, w * 0.22, h * 0.22, 24 * k, "#C9B8A6", "#5E5148");
                moonBody(g, w * 0.80, h * 0.13, 12 * k, "#B8A898", "#4E433A");
                double sx = w * 0.10, sy = h * 0.58, gr2 = 110 * k;
                g.setFill(new RadialGradient(0, 0, sx, sy, gr2, false, CycleMethod.NO_CYCLE,
                        new Stop(0, Color.web("#CFE9FF", 0.55)), new Stop(1, Color.web("#CFE9FF", 0))));
                g.fillOval(sx - gr2, sy - gr2, gr2 * 2, gr2 * 2);
                g.setFill(Color.web("#EAF6FF"));
                g.fillOval(sx - 9 * k, sy - 9 * k, 18 * k, 18 * k);
            } else {
                g.save();                                                           // Saturn's rings arching overhead
                g.translate(w * 0.55, h * 1.08);
                g.rotate(-12);
                double[] rw = {44, 22, 10}, ra = {0.14, 0.18, 0.26};
                String[] rc = {"#E8D08A", "#C7A55A", "#F3E2AE"};
                for (int i = 0; i < 3; i++) {
                    g.setStroke(Color.web(rc[i], ra[i]));
                    g.setLineWidth(rw[i] * k);
                    double rx = w * (0.85 - i * 0.05), ry = h * (0.62 - i * 0.04);
                    g.strokeArc(-rx, -ry, rx * 2, ry * 2, 0, 180, ArcType.OPEN);
                }
                g.restore();
                jupiter(g, w * 0.28, h * 0.30, 96 * k);
                moonBody(g, w * 0.74, h * 0.20, 15 * k, "#D8D8E8", "#6A6A80");
                moonBody(g, w * 0.88, h * 0.45, 8 * k, "#B9E3F5", "#4F7A99");
            }
        }

        if (lv >= 2) {                                                              // horizon haze
            String hz = lv == 2 ? "#E0703A" : "#8A5CC8";
            g.setFill(new LinearGradient(0, h * 0.55, 0, h, false, CycleMethod.NO_CYCLE,
                    new Stop(0, Color.web(hz, 0)), new Stop(1, Color.web(hz, lv == 2 ? 0.28 : 0.2))));
            g.fillRect(0, h * 0.55, w, h * 0.45);
        }
        return c;
    }

    // =====================================================================================
    // planet surface the astronaut stands on (gameplay)
    // =====================================================================================
    /**
     * The height of the horizon curve at a point.
     *
     * @param x the x position
     * @param w the surface width
     * @return the y of the surface
     */
    private static double surfY(double x, double w) {          // gentle horizon curve: top ~38 at the centre
        final double R = 3000, top = 38;
        double dx = x - w / 2;
        return top + R - Math.sqrt(R * R - dx * dx);
    }

    /**
     * Picks a random spot on the ground.
     *
     * @param q the random source
     * @param w the surface width
     * @param h the surface height
     * @return x, y and depth (0 = far, 1 = near)
     */
    private static double[] spot(Random q, double w, double h) {   // x, y, depth (0 = far, 1 = near)
        double x = q.nextDouble() * w, sy = surfY(x, w);
        double y = sy + 8 + q.nextDouble() * (h - sy - 8);
        return new double[]{x, y, (y - sy) / (h - sy)};
    }

    /**
     * Draws a flattened crater.
     *
     * @param g     where to draw
     * @param x     the centre x
     * @param y     the centre y
     * @param rx    the horizontal radius
     * @param dark  the shadow colour
     * @param aDark the shadow opacity
     */
    private static void crater(GraphicsContext g, double x, double y, double rx, String dark, double aDark) {
        double ry = rx * 0.32;
        g.setFill(Color.web(dark, aDark));
        g.fillOval(x - rx, y - ry, rx * 2, ry * 2);
        g.setStroke(Color.web("#FFFFFF", 0.28));
        g.setLineWidth(1.6);
        g.strokeArc(x - rx, y - ry, rx * 2, ry * 2, 180, 180, ArcType.OPEN);
    }

    /**
     * Draws a wavy ridge line across the ground.
     *
     * @param g   where to draw
     * @param y0  the base height
     * @param ny  the height offset at each 80 px step
     * @param col the colour
     * @param a   the opacity
     * @param lw  the line width
     * @param dy  extra vertical offset
     */
    private static void ridge(GraphicsContext g, double y0, double[] ny, String col, double a, double lw, double dy) {
        g.setStroke(Color.web(col, a));
        g.setLineWidth(lw);
        g.beginPath();
        g.moveTo(0, y0 + dy);
        for (int i = 0; i < ny.length; i++) {
            double x = i * 80;
            g.quadraticCurveTo(x + 40, y0 + ny[i] - 6 + dy, x + 80, y0 + ny[i] + dy);
        }
        g.stroke();
    }

    /**
     * Draws a level's ground details, such as craters, rocks and dunes.
     *
     * @param g  where to draw
     * @param lv the drawn planet, 1 to 3
     * @param w  the surface width
     * @param h  the surface height
     */
    private static void details(GraphicsContext g, int lv, double w, double h) {
        Random q = new Random(lv * 17L + 3);
        if (lv == 1) {                                                              // Moon: craters + pebbles
            for (int i = 0; i < 16; i++) {
                double[] p = spot(q, w, h);
                crater(g, p[0], p[1], 5 + p[2] * 24, "#3C3C4A", 0.38);
            }
            for (int i = 0; i < 45; i++) {
                double[] p = spot(q, w, h);
                g.setFill(Color.web("#8E8E9A", 0.7));
                g.fillOval(p[0], p[1], 2 + p[2] * 4, 1 + p[2] * 2);
            }
        } else {
            boolean mars = lv == 2;
            for (int i = 0; i < 6; i++) {                                           // dunes / ice ridges
                double y0 = 52 + i * 15;
                double[] ny = new double[(int) (w / 80) + 1];
                for (int j = 0; j < ny.length; j++) ny[j] = (q.nextDouble() - 0.5) * 10;
                ridge(g, y0, ny, mars ? "#6A180E" : "#B28B3E", 0.30, 3, 0);
                ridge(g, y0, ny, mars ? "#FF9A70" : "#FFF6D0", mars ? 0.25 : 0.35, 2, -3);
            }
            if (mars) {
                for (int i = 0; i < 5; i++) {
                    double[] p = spot(q, w, h);
                    crater(g, p[0], p[1], 6 + p[2] * 20, "#5A140A", 0.35);
                }
                for (int i = 0; i < 14; i++) {                                      // rocks
                    double[] p = spot(q, w, h);
                    double sz = 3 + p[2] * 14;
                    double[] px = new double[6], py = new double[6];
                    for (int j = 0; j < 6; j++) {
                        double a = j * Math.PI / 3, rr = sz * (0.7 + q.nextDouble() * 0.5);
                        px[j] = p[0] + Math.cos(a) * rr;
                        py[j] = p[1] + Math.sin(a) * rr * 0.65;
                    }
                    g.setFill(Color.web("#5B1710"));
                    g.fillPolygon(px, py, 6);
                    g.setStroke(Color.web(Ui.BLACK, 0.7));
                    g.setLineWidth(1.5);
                    g.strokePolygon(px, py, 6);
                    g.setFill(Color.web("#FF9A70", 0.35));
                    g.fillOval(p[0] - sz * 0.4, p[1] - sz * 0.45, sz * 0.6, sz * 0.25);
                }
                for (int i = 0; i < 70; i++) {                                      // dust specks
                    double[] p = spot(q, w, h);
                    g.setFill(Color.web("#FFC09A", 0.35));
                    g.fillOval(p[0], p[1], 1 + p[2] * 2, 1 + p[2]);
                }
            } else {
                for (int i = 0; i < 8; i++) {                                       // blue ice + frost patches
                    double[] p = spot(q, w, h);
                    double ew = 20 + p[2] * 70;
                    g.setFill(Color.web("#A7DBF5", 0.30));
                    g.fillOval(p[0] - ew / 2, p[1], ew, ew * 0.22);
                }
                for (int i = 0; i < 10; i++) {
                    double[] p = spot(q, w, h);
                    double ew = 14 + p[2] * 50;
                    g.setFill(Color.web("#FFFFFF", 0.25));
                    g.fillOval(p[0] - ew / 2, p[1], ew, ew * 0.2);
                }
                g.setStroke(Color.web("#5C86AD", 0.55));                            // cracks in the ice
                g.setLineWidth(1.5);
                for (int i = 0; i < 10; i++) {
                    double[] p = spot(q, w, h);
                    double x = p[0], y = p[1];
                    g.beginPath();
                    g.moveTo(x, y);
                    for (int j = 0; j < 6; j++) {
                        x += 8 + q.nextDouble() * 32;
                        y += (q.nextDouble() - 0.5) * 8;
                        g.lineTo(x, y);
                    }
                    g.stroke();
                }
            }
        }
    }

    /**
     * Draws the planet surface under the play field.
     *
     * @param level the level number
     * @param w     the width
     * @param h     the height
     * @return the drawing
     */
    public static Canvas ground(int level, double w, double h) {
        int lv = lvl(level);
        Canvas c = new Canvas(w, h);
        GraphicsContext g = c.getGraphicsContext2D();
        g.setLineCap(StrokeLineCap.ROUND);
        int n = (int) (w / 8) + 1;
        double[] cx = new double[n], cy = new double[n];
        for (int i = 0; i < n; i++) {
            cx[i] = Math.min(w, i * 8.0);
            cy[i] = surfY(cx[i], w);
        }

        if (lv >= 2) {                                                              // atmosphere glow on the horizon
            String glow = lv == 2 ? "#FF8A5C" : "#FFE9A8";
            double[] gw = {30, 18, 8}, ga = {0.07, 0.10, 0.16};
            for (int i = 0; i < 3; i++) {
                g.setStroke(Color.web(glow, ga[i]));
                g.setLineWidth(gw[i]);
                g.strokePolyline(cx, cy, n);
            }
        }

        double[] px = new double[n + 2], py = new double[n + 2];
        System.arraycopy(cx, 0, px, 0, n);
        System.arraycopy(cy, 0, py, 0, n);
        px[n] = w;
        py[n] = h;
        px[n + 1] = 0;
        py[n + 1] = h;
        String[][] sf = {{"#C9C9D2", "#6E6E7A"}, {"#D9512F", "#6A180E"}, {"#F4E3AE", "#B28B3E"}};
        g.setFill(new LinearGradient(0, 38, 0, h, false, CycleMethod.NO_CYCLE,
                new Stop(0, Color.web(sf[lv - 1][0])), new Stop(1, Color.web(sf[lv - 1][1]))));
        g.fillPolygon(px, py, n + 2);

        g.save();
        g.beginPath();
        g.moveTo(px[0], py[0]);
        for (int i = 1; i < n + 2; i++) g.lineTo(px[i], py[i]);
        g.closePath();
        g.clip();
        details(g, lv, w, h);
        g.restore();

        g.setStroke(INK);                                                           // outline + rim light
        g.setLineWidth(5);
        g.strokePolyline(cx, cy, n);
        double[] hy = new double[n];
        for (int i = 0; i < n; i++) hy[i] = cy[i] + 5;
        g.setStroke(Color.web("#FFFFFF", 0.45));
        g.setLineWidth(2);
        g.strokePolyline(cx, hy, n);

        double fx = w - 190, fy = surfY(fx, w);                                     // flag
        g.setStroke(INK);
        g.setLineWidth(6);
        g.strokeLine(fx, fy + 2, fx, fy - 62);
        g.setStroke(Color.WHITE);
        g.setLineWidth(2);
        g.strokeLine(fx, fy + 2, fx, fy - 62);
        double[] fxs = {fx + 2, fx + 50, fx + 2}, fys = {fy - 62, fy - 51, fy - 38};
        g.setFill(RED);
        g.fillPolygon(fxs, fys, 3);
        g.setStroke(INK);
        g.setLineWidth(3);
        g.strokePolygon(fxs, fys, 3);
        return c;
    }

    /**
     * Gameplay ground: planet surface for the level with the (floating) astronaut hovering just above it.
     *
     * @param level the level number
     * @param w     the width
     * @param h     the height
     * @param astro the astronaut to place above the ground
     * @return the scene
     */
    public static Pane groundScene(int level, double w, double h, Astro astro) {
        int lv = lvl(level);
        Canvas ground = ground(lv, w, h);
        double ax = 170;
        double ah = astro.root.getPrefHeight();
        astro.root.setLayoutX(ax - astro.root.getPrefWidth() / 2);
        astro.root.setLayoutY(surfY(ax, w) - ah * (410.0 / 430.0) - 10);      // hovering above the ground
        Pane p = new Pane(ground, astro.root);
        p.setMinSize(w, h);
        p.setPrefSize(w, h);
        p.setMaxSize(w, h);
        return p;
    }

    // =====================================================================================
    // menu planet scene (300 x 170), follows the selected level
    // =====================================================================================
    /**
     * Draws the small planet scene on the menu, for the selected level.
     *
     * @param level the level number
     * @return the scene
     */
    public static StackPane planetScene(int level) {
        int lv = lvl(level);
        final double w = 300, h = 170;
        Canvas c = sky(lv, w, h, false);
        GraphicsContext g = c.getGraphicsContext2D();
        g.setLineCap(StrokeLineCap.ROUND);

        double cx = 190, cy = 92, r = lv == 3 ? 40 : 50;

        g.setStroke(new LinearGradient(100, 130, 150, 80, false, CycleMethod.NO_CYCLE,    // meteor streak
                new Stop(0, Color.web("#FFB000")), new Stop(1, Color.web("#FFB000", 0))));
        g.setLineWidth(9);
        g.strokeLine(96, 134, 150, 76);
        ball(g, 92, 138, 11, 11, Color.web("#FF7A00"));
        g.setFill(YELLOW);
        g.fillOval(88, 134, 7, 7);

        if (lv == 1) {
            earth(g, 52, 42, 15);
        } else if (lv == 2) {
            moonBody(g, 48, 40, 12, "#C9B8A6", "#5E5148");
            moonBody(g, 262, 28, 7, "#B8A898", "#4E433A");
        } else {
            moonBody(g, 52, 42, 13, "#D8D8E8", "#6A6A80");
        }
        planet(g, lv, cx, cy, r);

        StackPane s = new StackPane(c);
        s.setStyle("-fx-border-color:" + Ui.BLACK + ";-fx-border-width:3;");
        s.setEffect(new DropShadow(BlurType.THREE_PASS_BOX, RED, 0, 1, 5, 5));
        s.setMinSize(Region.USE_PREF_SIZE, Region.USE_PREF_SIZE);
        s.setMaxSize(Region.USE_PREF_SIZE, Region.USE_PREF_SIZE);
        return s;
    }
}
