package typing;

import javafx.application.Application;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.StackPane;
import javafx.stage.Stage;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.function.Consumer;

/** Window, screen switching, overlay (popup) stack and global keyboard handling. */
public class Main extends Application {
    static final String TITLE = "METEOR TYPIST";   // placeholder game name

    static String user = "player";
    static Runnable back;               // what Esc does on the current screen
    static Consumer<String> typed;      // receives typed characters (gameplay only)
    static Runnable onLeave;            // cleanup when the current screen is replaced

    private static StackPane content, overlays;

    private static final class Layer {
        final Node node; final Runnable onClose; final boolean dismissable;
        Layer(Node n, Runnable c, boolean d) { node = n; onClose = c; dismissable = d; }
    }
    private static final Deque<Layer> layers = new ArrayDeque<>();

    @Override
    public void start(Stage stage) {
        content = new StackPane();
        overlays = new StackPane();
        overlays.setPickOnBounds(false);
        overlays.setMouseTransparent(true);
        StackPane root = new StackPane(content, overlays);
        Scene scene = new Scene(root, 960, 600);

        scene.addEventFilter(KeyEvent.KEY_PRESSED, e -> {
            if (e.getCode() == KeyCode.ESCAPE) {
                esc();
                e.consume();
            } else if (e.getCode() == KeyCode.ENTER && scene.getFocusOwner() instanceof Button b) {
                b.fire();               // Enter activates the focused button
                e.consume();
            }
        });
        scene.addEventHandler(KeyEvent.KEY_TYPED, e -> { if (typed != null) typed.accept(e.getCharacter()); });

        stage.setTitle(TITLE);
        stage.setMinWidth(900);
        stage.setMinHeight(600);
        stage.setScene(scene);
        stage.show();
        Screens.toLogin();
    }

    /** Replace the current screen. backAction runs on Esc (null = nothing). */
    static void show(Parent screen, Runnable backAction) {
        if (onLeave != null) { onLeave.run(); onLeave = null; }
        layers.clear();
        overlays.getChildren().clear();
        overlays.setMouseTransparent(true);
        typed = null;
        back = backAction;
        content.getChildren().setAll(screen);
    }

    /** Show a popup over the current screen. Esc closes it (and runs onClose) if dismissable. */
    static void overlay(Node n, Runnable onClose, boolean dismissable) {
        StackPane dim = new StackPane(n);
        dim.setStyle("-fx-background-color:rgba(0,0,0,0.6);");
        layers.push(new Layer(dim, onClose, dismissable));
        overlays.getChildren().add(dim);
        overlays.setMouseTransparent(false);
    }

    static void closeOverlay() {
        if (layers.isEmpty()) return;
        Layer l = layers.pop();
        overlays.getChildren().remove(l.node);
        overlays.setMouseTransparent(layers.isEmpty());
    }

    private static void esc() {
        if (!layers.isEmpty()) {
            Layer l = layers.peek();
            if (l.dismissable) {
                closeOverlay();
                if (l.onClose != null) l.onClose.run();
            }
        } else if (back != null) {
            back.run();
        }
    }

    // ---- DEMO AUTH: replace with your JSON-backed account code ----
    static boolean authenticate(String u, String p) { return !u.isBlank() && p.length() >= 4; }
    static boolean checkParent(String p) { return p.equals("parent"); }

    public static void main(String[] args) { launch(args); }
}
