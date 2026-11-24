package typing;

import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.Timeline;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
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
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Line;
import javafx.scene.shape.Polygon;
import javafx.scene.shape.Rectangle;
import javafx.scene.transform.Shear;
import javafx.util.Duration;

/** Shared look-and-feel helpers: punk-anime "zine" style (hard shadows, skewed buttons, bold colour blocks). */
public final class Ui {
    public static final String RED = "#E8203A", YELLOW = "#FFD500", CYAN = "#19C8D8",
            BLACK = "#111111", PAPER = "#F4F1EA", GRAY = "#BBBBBB";
    private static final String DISPLAY_FONT = "-fx-font-family:'Impact','Arial Black',sans-serif;";

    private Ui() {}

    private static DropShadow hardShadow() {
        return new DropShadow(BlurType.THREE_PASS_BOX, Color.web(BLACK), 0, 1, 4, 4);
    }

    private static String btnStyle(String bg, String fg, int fontSize) {
        return "-fx-background-color:" + bg + ";-fx-text-fill:" + fg + ";" + DISPLAY_FONT
                + "-fx-font-size:" + fontSize + "px;-fx-border-color:" + BLACK
                + ";-fx-border-width:3;-fx-background-radius:0;-fx-border-radius:0;-fx-cursor:hand;";
    }

    /** Skewed comic button: pops and turns yellow on hover, flashes cyan on press. */
    public static Button btn(String text, String bg, String fg, double w, double h, Runnable action) {
        Button b = new Button(text);
        b.setPrefSize(w, h);
        b.setMinSize(w, h);
        b.setMaxSize(w, h);
        int fs = (int) Math.max(12, Math.min(22, h * 0.42));
        String base = btnStyle(bg, fg, fs);
        String hover = btnStyle(bg.equals(YELLOW) ? CYAN : YELLOW, BLACK, fs);
        String press = btnStyle(CYAN, BLACK, fs);
        b.setStyle(base);
        b.setEffect(hardShadow());
        b.getTransforms().add(new Shear(-0.18, 0, w / 2, h / 2));
        b.setOnMouseEntered(e -> { b.setScaleX(1.05); b.setScaleY(1.05); b.setStyle(hover); });
        b.setOnMouseExited(e -> { b.setScaleX(1); b.setScaleY(1); b.setStyle(base); });
        b.setOnMousePressed(e -> b.setStyle(press));
        b.setOnMouseReleased(e -> b.setStyle(b.isHover() ? hover : base));
        b.setOnAction(e -> action.run());
        return b;
    }

    /** Segmented toggle (e.g. Normal / Hardcore). Selected = black fill, yellow text. */
    public static ToggleButton toggle(String text, ToggleGroup g) {
        ToggleButton t = new ToggleButton(text);
        t.setToggleGroup(g);
        t.setPrefSize(120, 34);
        Runnable paint = () -> t.setStyle("-fx-background-color:" + (t.isSelected() ? BLACK : "white")
                + ";-fx-text-fill:" + (t.isSelected() ? YELLOW : BLACK) + ";" + DISPLAY_FONT
                + "-fx-font-size:14px;-fx-border-color:" + BLACK
                + ";-fx-border-width:3;-fx-background-radius:0;-fx-border-radius:0;-fx-cursor:hand;");
        t.selectedProperty().addListener((o, a, b) -> paint.run());
        t.addEventFilter(MouseEvent.MOUSE_PRESSED, e -> { if (t.isSelected()) e.consume(); });
        paint.run();
        return t;
    }

    public static Label lbl(String text, int size, String color, boolean bold) {
        Label l = new Label(text);
        l.setStyle("-fx-font-size:" + size + "px;-fx-text-fill:" + color + ";" + (bold ? "-fx-font-weight:bold;" : ""));
        return l;
    }

    /** Big slanted headline with a hard offset shadow. */
    public static Label title(String text, int size, String color) {
        Label l = new Label(text);
        l.setStyle(DISPLAY_FONT + "-fx-font-size:" + size + "px;-fx-text-fill:" + color
                + ";-fx-effect:dropshadow(three-pass-box,#111111,0,1,4,4);");
        l.setRotate(-3);
        return l;
    }

    public static VBox panel(Node... kids) {
        VBox p = new VBox(10, kids);
        p.setPadding(new Insets(16));
        p.setStyle("-fx-background-color:white;-fx-border-color:" + BLACK + ";-fx-border-width:3;");
        p.setEffect(hardShadow());
        p.setMaxSize(Region.USE_PREF_SIZE, Region.USE_PREF_SIZE);
        return p;
    }

    private static final String FIELD = "-fx-background-color:white;-fx-border-color:" + BLACK
            + ";-fx-border-width:3;-fx-background-radius:0;-fx-border-radius:0;-fx-font-size:15px;-fx-padding:8;";

    public static TextField field(String prompt) {
        TextField f = new TextField();
        f.setPromptText(prompt);
        f.setStyle(FIELD);
        return f;
    }

    public static PasswordField pass(String prompt) {
        PasswordField f = new PasswordField();
        f.setPromptText(prompt);
        f.setStyle(FIELD);
        return f;
    }

    /** Crossed grey box = image / mascot placeholder (swap for real art later). */
    public static StackPane placeholder(String text, double w, double h) {
        Rectangle r = new Rectangle(w, h);
        r.setFill(Color.web("#E4E4E4"));
        r.setStroke(Color.web(BLACK));
        r.setStrokeWidth(2);
        r.getStrokeDashArray().addAll(8.0, 6.0);
        Line a = new Line(0, 0, w, h);
        Line b = new Line(0, h, w, 0);
        a.setStroke(Color.web("#999999"));
        b.setStroke(Color.web("#999999"));
        Label l = lbl(text, 12, BLACK, true);
        l.setStyle(l.getStyle() + "-fx-background-color:#E4E4E4;-fx-padding:2 6;");
        StackPane s = new StackPane(r, a, b, l);
        s.setMaxSize(w, h);
        s.setMinSize(w, h);
        return s;
    }

    /** Off-white page with one diagonal colour slash across the left side. */
    public static Pane backdrop(String color) {
        Pane p = new Pane();
        p.setStyle("-fx-background-color:" + PAPER + ";");
        Polygon slash = new Polygon();
        slash.setFill(Color.web(color));
        slash.setStroke(Color.web(BLACK));
        slash.setStrokeWidth(4);
        Runnable fit = () -> {
            double w = p.getWidth(), h = p.getHeight();
            slash.getPoints().setAll(0.0, 0.0, w * 0.58, 0.0, w * 0.36, h, 0.0, h);
        };
        p.widthProperty().addListener((o, a, b) -> fit.run());
        p.heightProperty().addListener((o, a, b) -> fit.run());
        p.getChildren().add(slash);
        return p;
    }

    /** Black strip with yellow keyboard-shortcut hints. */
    public static HBox footer(String hints) {
        Label l = lbl(hints, 12, YELLOW, true);
        HBox f = new HBox(l);
        f.setAlignment(Pos.CENTER_LEFT);
        f.setPadding(new Insets(4, 12, 4, 12));
        f.setStyle("-fx-background-color:" + BLACK + ";");
        return f;
    }

    /** Error feedback: quick horizontal shake. */
    public static void shake(Node n) {
        Timeline t = new Timeline(
                new KeyFrame(Duration.ZERO, new KeyValue(n.translateXProperty(), 0)),
                new KeyFrame(Duration.millis(50), new KeyValue(n.translateXProperty(), -8)),
                new KeyFrame(Duration.millis(100), new KeyValue(n.translateXProperty(), 8)),
                new KeyFrame(Duration.millis(150), new KeyValue(n.translateXProperty(), -6)),
                new KeyFrame(Duration.millis(200), new KeyValue(n.translateXProperty(), 6)),
                new KeyFrame(Duration.millis(250), new KeyValue(n.translateXProperty(), 0)));
        t.play();
    }
}
