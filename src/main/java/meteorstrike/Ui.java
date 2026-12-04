package meteorstrike;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.effect.BlurType;
import javafx.scene.effect.DropShadow;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.paint.CycleMethod;
import javafx.scene.paint.LinearGradient;
import javafx.scene.paint.Stop;
import javafx.scene.transform.Shear;
import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.Timeline;
import javafx.util.Duration;

import java.util.Random;

/**
 * Shared look-and-feel: Persona 5 Royal inspired. Red / black / white blocks, hard offset shadows,
 * skewed buttons, halftone + star backdrops. The UI is laid out in a 1280x720 design space which Main
 * scales to the 1920x1080 window.
 * 
 * @author Lance Zou
 * @author Sahaib Rakhra
 */
public final class Ui {
    /** Width and height of the design space every screen is laid out in. */
    public static final double W = 1280, H = 720;
    /** The colour palette, as hex strings. */
    public static final String RED = "#E60012", BLACK = "#0A0A0A", YELLOW = "#FFE600", CYAN = "#19C8D8",
            PAPER = "#F4F1EA", GRAY = "#9A9A9A",
            GLOW = "#FFC857";            // keyboard-focus highlight: soft warm amber (was cyan)
    /** CSS for the display font used on headings and buttons. */
    private static final String DISPLAY = "-fx-font-family:'Impact','Arial Black',sans-serif;";

    /** Holds static helpers only, so it is never created. */
    private Ui() {}

    // ---------- effects ----------
    /**
     * A hard drop shadow offset down and to the right.
     *
     * @param color the shadow colour
     * @return the effect
     */
    private static DropShadow hardShadow(String color) {
        return new DropShadow(BlurType.THREE_PASS_BOX, Color.web(color), 0, 1, 5, 5);
    }

    /**
     * The glow shown around the node with keyboard focus.
     *
     * @return the effect
     */
    private static DropShadow glow() {      // keyboard-focus highlight
        return new DropShadow(BlurType.GAUSSIAN, Color.web(GLOW), 24, 0.6, 0, 0);
    }

    /**
     * Make any node show a glow while it has keyboard focus (Tab highlight).
     *
     * @param n the node
     */
    public static void glowOnFocus(Node n) {
        n.focusedProperty().addListener((o, a, f) -> n.setEffect(f ? glow() : null));
    }

    // ---------- buttons ----------
    /**
     * Checks whether a background colour needs a white border.
     *
     * @param c the background colour
     * @return true for black and red
     */
    private static boolean dark(String c) { return c.equals(BLACK) || c.equals(RED); }

    /**
     * Builds a button's CSS.
     *
     * @param bg      the background colour
     * @param fg      the text colour
     * @param fs      the font size
     * @param focused true while the button has keyboard focus
     * @return the CSS
     */
    private static String btnStyle(String bg, String fg, int fs, boolean focused) {
        String border = focused ? "#FFFFFF" : (dark(bg) ? "#FFFFFF" : BLACK);
        return "-fx-background-color:" + bg + ";-fx-text-fill:" + fg + ";" + DISPLAY + "-fx-font-size:" + fs
                + "px;-fx-border-color:" + border + ";-fx-border-width:" + (focused ? 5 : 3)
                + ";-fx-background-radius:0;-fx-border-radius:0;-fx-cursor:hand;";
    }

    /**
     * Skewed menu button. Hover or keyboard focus = swaps to red (or white if already red), pops bigger and
     * (focus only) glows amber. Pressing flashes yellow.
     *
     * @param text   the button text
     * @param bg     the background colour
     * @param fg     the text colour
     * @param w      the width
     * @param h      the height
     * @param action what the button does
     * @return the button
     */
    public static Button btn(String text, String bg, String fg, double w, double h, Runnable action) {
        Button b = new Button(text);
        b.setPrefSize(w, h);
        b.setMinSize(w, h);
        b.setMaxSize(w, h);
        int fs = (int) Math.max(13, Math.min(24, h * 0.42));
        DropShadow shadow = hardShadow(dark(bg) ? "#888888" : BLACK);
        b.getTransforms().add(new Shear(-0.18, 0, w / 2, h / 2));
        Runnable paint = () -> {
            boolean act = b.isHover() || b.isFocused();
            boolean pr = b.isPressed();
            String nb = pr ? YELLOW : (act ? (bg.equals(RED) ? "white" : RED) : bg);
            String nf = pr ? BLACK : (act ? (bg.equals(RED) ? RED : "white") : fg);
            b.setStyle(btnStyle(nb, nf, fs, b.isFocused()));
            b.setScaleX(act ? 1.06 : 1);
            b.setScaleY(act ? 1.06 : 1);
            b.setEffect(b.isFocused() ? glow() : shadow);
        };
        b.hoverProperty().addListener((o, a, c) -> paint.run());
        b.focusedProperty().addListener((o, a, c) -> paint.run());
        b.pressedProperty().addListener((o, a, c) -> paint.run());
        paint.run();
        b.setOnAction(e -> action.run());
        return b;
    }

    /**
     * Segmented toggle (difficulty, session/lifetime...). Selected = red; focused = yellow border + glow.
     *
     * @param text the toggle text
     * @param g    the group it belongs to
     * @return the toggle
     */
    public static ToggleButton toggle(String text, ToggleGroup g) {
        ToggleButton t = new ToggleButton(text);
        t.setToggleGroup(g);
        t.setPrefSize(130, 38);
        Runnable paint = () -> {
            boolean sel = t.isSelected();
            t.setStyle("-fx-background-color:" + (sel ? RED : (t.isHover() ? "#FFE5E8" : "white"))
                    + ";-fx-text-fill:" + (sel ? "white" : BLACK) + ";" + DISPLAY + "-fx-font-size:16px;-fx-border-color:"
                    + (t.isFocused() ? YELLOW : BLACK) + ";-fx-border-width:" + (t.isFocused() ? 5 : 3)
                    + ";-fx-background-radius:0;-fx-border-radius:0;-fx-cursor:hand;");
            t.setEffect(t.isFocused() ? glow() : null);
        };
        t.selectedProperty().addListener((o, a, b) -> paint.run());
        t.hoverProperty().addListener((o, a, b) -> paint.run());
        t.focusedProperty().addListener((o, a, b) -> paint.run());
        t.addEventFilter(MouseEvent.MOUSE_PRESSED, e -> { if (t.isSelected()) e.consume(); });
        paint.run();
        return t;
    }

    // ---------- text ----------
    /**
     * Creates a text label.
     *
     * @param text  the text
     * @param size  the font size
     * @param color the text colour
     * @param bold  true for bold
     * @return the label
     */
    public static Label lbl(String text, int size, String color, boolean bold) {
        Label l = new Label(text);
        l.setStyle("-fx-font-size:" + size + "px;-fx-text-fill:" + color + ";" + (bold ? "-fx-font-weight:bold;" : ""));
        return l;
    }

    /**
     * Screen heading: white on a black slab with a red offset shadow.
     *
     * @param text the heading text
     * @param size the font size
     * @return the heading
     */
    public static Label title(String text, int size) {
        Label l = new Label(text);
        l.setStyle(DISPLAY + "-fx-font-size:" + size + "px;-fx-text-fill:white;-fx-background-color:" + BLACK
                + ";-fx-padding:2 18;-fx-effect:dropshadow(three-pass-box," + RED + ",0,1,5,5);");
        l.setRotate(-2);
        return l;
    }

    /**
     * Game logo: white on a red slab.
     *
     * @param text the logo text
     * @param size the font size
     * @return the logo
     */
    public static Label logo(String text, int size) {
        Label l = new Label(text);
        l.setStyle(DISPLAY + "-fx-font-size:" + size + "px;-fx-text-fill:white;-fx-background-color:" + RED
                + ";-fx-padding:4 24;-fx-border-color:" + BLACK + ";-fx-border-width:5;"
                + "-fx-effect:dropshadow(three-pass-box," + BLACK + ",0,1,7,7);");
        l.setRotate(-4);
        return l;
    }

    // ---------- containers ----------
    /**
     * Creates a white panel with a black border and a red shadow.
     *
     * @param kids what goes inside
     * @return the panel
     */
    public static VBox panel(Node... kids) {
        VBox p = new VBox(10, kids);
        p.setPadding(new Insets(16));
        p.setStyle("-fx-background-color:white;-fx-border-color:" + BLACK + ";-fx-border-width:3;");
        p.setEffect(hardShadow(RED));
        p.setMaxSize(Region.USE_PREF_SIZE, Region.USE_PREF_SIZE);
        return p;
    }

    /**
     * Popup / card with a clear black title bar, so every sub-window has a readable heading.
     *
     * @param title the title bar text
     * @param body  what goes under the title
     * @return the popup
     */
    public static VBox dialog(String title, Node... body) {
        Label h = new Label(title);
        h.setMaxWidth(Double.MAX_VALUE);
        h.setStyle(DISPLAY + "-fx-font-size:28px;-fx-text-fill:white;-fx-background-color:" + BLACK
                + ";-fx-padding:8 20;-fx-border-color:" + RED + ";-fx-border-width:0 0 0 12;");
        VBox inner = new VBox(10, body);
        inner.setPadding(new Insets(18));
        VBox d = new VBox(h, inner);
        d.setStyle("-fx-background-color:white;-fx-border-color:" + BLACK + ";-fx-border-width:4;");
        d.setEffect(hardShadow(RED));
        d.setMaxSize(Region.USE_PREF_SIZE, Region.USE_PREF_SIZE);
        return d;
    }

    /** CSS for a text field without focus. */
    private static final String FIELD = "-fx-background-color:white;-fx-border-color:" + BLACK
            + ";-fx-border-width:3;-fx-background-radius:0;-fx-border-radius:0;-fx-font-size:16px;-fx-padding:9;";
    /** CSS for a text field with keyboard focus. */
    private static final String FIELD_FOCUS = "-fx-background-color:white;-fx-border-color:" + RED
            + ";-fx-border-width:5;-fx-background-radius:0;-fx-border-radius:0;-fx-font-size:16px;-fx-padding:7;";

    /**
     * Gives a text field the game style and a thicker red border while focused.
     *
     * @param f the field
     */
    private static void styleField(TextField f) {
        f.setStyle(FIELD);
        f.focusedProperty().addListener((o, a, foc) -> f.setStyle(foc ? FIELD_FOCUS : FIELD));
    }

    /**
     * Creates a styled text field.
     *
     * @param prompt the hint shown while it is empty
     * @return the field
     */
    public static TextField field(String prompt) {
        TextField f = new TextField();
        f.setPromptText(prompt);
        styleField(f);
        return f;
    }

    /**
     * Creates a styled password field.
     *
     * @param prompt the hint shown while it is empty
     * @return the field
     */
    public static PasswordField pass(String prompt) {
        PasswordField f = new PasswordField();
        f.setPromptText(prompt);
        styleField(f);
        return f;
    }

    /**
     * Creates the footer bar of key hints at the bottom of a screen.
     *
     * @param hints the hints to show
     * @return the footer
     */
    public static HBox footer(String hints) {
        Label l = lbl(hints, 13, "white", true);
        HBox f = new HBox(l);
        f.setAlignment(Pos.CENTER_LEFT);
        f.setPadding(new Insets(5, 16, 5, 16));
        f.setStyle("-fx-background-color:" + BLACK + ";-fx-border-color:" + RED + ";-fx-border-width:3 0 0 0;");
        return f;
    }

    /**
     * Shakes a node from side to side, to show a mistake.
     *
     * @param n the node
     */
    public static void shake(Node n) {
        new Timeline(
                new KeyFrame(Duration.ZERO, new KeyValue(n.translateXProperty(), 0)),
                new KeyFrame(Duration.millis(50), new KeyValue(n.translateXProperty(), -8)),
                new KeyFrame(Duration.millis(100), new KeyValue(n.translateXProperty(), 8)),
                new KeyFrame(Duration.millis(150), new KeyValue(n.translateXProperty(), -6)),
                new KeyFrame(Duration.millis(200), new KeyValue(n.translateXProperty(), 6)),
                new KeyFrame(Duration.millis(250), new KeyValue(n.translateXProperty(), 0))).play();
    }

    /**
     * Shield colour: green (full) -> yellow -> red (empty). Used by the gameplay status bar.
     *
     * @param shield the shield bars left, 0 to 5
     * @return the colour
     */
    public static Color shieldColor(int shield) {
        double f = Math.max(0, Math.min(1, shield / 5.0));
        Color g = Color.web("#2EA043"), y = Color.web("#E8C400"), r = Color.web("#D7192D");
        return f >= 0.5 ? y.interpolate(g, (f - 0.5) * 2) : r.interpolate(y, f * 2);
    }

    // ---------- backdrops ----------
    /**
     * Draws a five-pointed star.
     *
     * @param g      where to draw
     * @param cx     the centre x
     * @param cy     the centre y
     * @param r      the outer radius
     * @param fill   the fill colour
     * @param stroke the outline colour
     */
    private static void star(GraphicsContext g, double cx, double cy, double r, Color fill, Color stroke) {
        double[] xs = new double[10], ys = new double[10];
        for (int i = 0; i < 10; i++) {
            double ang = -Math.PI / 2 + i * Math.PI / 5, rad = i % 2 == 0 ? r : r * 0.42;
            xs[i] = cx + Math.cos(ang) * rad;
            ys[i] = cy + Math.sin(ang) * rad;
        }
        g.setFill(fill);
        g.fillPolygon(xs, ys, 10);
        g.setStroke(stroke);
        g.setLineWidth(4);
        g.strokePolygon(xs, ys, 10);
    }

    /**
     * Persona-style backdrop: black base, big colour shard, white sliver, halftone dots, comic stars.
     *
     * @param color the shard colour
     * @param calm  true for a quieter version
     * @return the backdrop
     */
    public static Pane art(String color, boolean calm) {
        Canvas c = new Canvas(W, H);
        GraphicsContext g = c.getGraphicsContext2D();
        if (calm) {                                    // quieter version for the adult area
            g.setFill(Color.web(PAPER));
            g.fillRect(0, 0, W, H);
            g.setFill(Color.web(BLACK));
            g.fillPolygon(new double[]{0, 150, 105, 0}, new double[]{0, 0, H, H}, 4);
            g.setFill(Color.web(RED));
            g.fillPolygon(new double[]{150, 172, 127, 105}, new double[]{0, 0, H, H}, 4);
            g.setFill(Color.web(BLACK, 0.07));
            for (double y = 10; y < H; y += 22)
                for (double x = 200 + ((int) (y / 22) % 2) * 11; x < W; x += 22) g.fillOval(x, y, 5, 5);
        } else {
            g.setFill(Color.web(BLACK));
            g.fillRect(0, 0, W, H);
            g.setFill(Color.web(color));
            g.fillPolygon(new double[]{0, W * 0.64, W * 0.42, 0}, new double[]{0, 0, H, H}, 4);
            g.setFill(Color.WHITE);
            g.fillPolygon(new double[]{W * 0.64, W * 0.668, W * 0.448, W * 0.42}, new double[]{0, 0, H, H}, 4);
            g.setFill(Color.web(YELLOW));
            g.fillPolygon(new double[]{W * 0.86, W, W, W * 0.92}, new double[]{H, H * 0.62, H * 0.70, H}, 4);
            g.setFill(Color.web(RED));
            g.fillPolygon(new double[]{W * 0.74, W, W, W * 0.80}, new double[]{H, H * 0.40, H * 0.48, H}, 4);
            g.setFill(Color.web(BLACK, 0.22));                       // halftone on the colour shard
            for (double y = 8; y < H; y += 18) {
                double edge = W * (0.64 - 0.22 * y / H);
                for (double x = 8 + ((int) (y / 18) % 2) * 9; x < edge - 12; x += 18) {
                    double r = 1 + 5.5 * Math.max(0, 1 - (x + y * 0.4) / (W * 0.62));
                    g.fillOval(x - r, y - r, r * 2, r * 2);
                }
            }
            g.setFill(Color.web("#FFFFFF", 0.10));                  // halftone on the dark side
            for (double y = 10; y < H; y += 22)
                for (double x = W * 0.70 + ((int) (y / 22) % 2) * 11; x < W; x += 22) g.fillOval(x, y, 4, 4);
            star(g, W * 0.50, H * 0.13, 34, Color.WHITE, Color.web(BLACK));
            star(g, W * 0.10, H * 0.84, 26, Color.web(YELLOW), Color.web(BLACK));
            star(g, W * 0.88, H * 0.26, 42, Color.WHITE, Color.web(BLACK));
            star(g, W * 0.70, H * 0.72, 22, Color.web(YELLOW), Color.web(BLACK));
            star(g, W * 0.95, H * 0.07, 18, Color.WHITE, Color.web(BLACK));
        }
        Pane p = new Pane(c);
        p.setMinSize(W, H);
        p.setPrefSize(W, H);
        return p;
    }

    /**
     * Night sky with a gradient and a field of small stars (gameplay + tutorial animations).
     *
     * @param w the width
     * @param h the height
     * @return the sky
     */
    public static Canvas nightSky(double w, double h) {
        Canvas c = new Canvas(w, h);
        GraphicsContext g = c.getGraphicsContext2D();
        g.setFill(new LinearGradient(0, 0, 0, 1, true, CycleMethod.NO_CYCLE,
                new Stop(0, Color.web("#03040F")), new Stop(0.7, Color.web("#15103A")), new Stop(1, Color.web("#2E1A55"))));
        g.fillRect(0, 0, w, h);
        Random rnd = new Random(7);
        int n = (int) (w * h / 2600);
        for (int i = 0; i < n; i++) {
            double r = 0.6 + rnd.nextDouble() * 1.6;
            Color col = rnd.nextInt(5) == 0 ? Color.web("#FFE9A8") : (rnd.nextInt(5) == 0 ? Color.web("#A8D8FF") : Color.WHITE);
            g.setFill(Color.web(col.toString().substring(2, 8), 0.45 + rnd.nextDouble() * 0.55));
            g.fillOval(rnd.nextDouble() * w, rnd.nextDouble() * h, r * 2, r * 2);
        }
        return c;
    }
}
