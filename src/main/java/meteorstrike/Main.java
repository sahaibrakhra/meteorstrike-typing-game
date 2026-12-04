package meteorstrike;

import javafx.application.Application;
import javafx.geometry.Rectangle2D;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.StackPane;
import javafx.scene.shape.Rectangle;
import javafx.stage.Screen;
import javafx.stage.Stage;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.function.Consumer;

/** Window (1920x1080), screen switching, popup stack and global keyboard handling. 
 * 
 * @author Lance Zou
 * @author Sahaib Rakhra
*/
public class Main extends Application {
    /** The one game name. Used for the window title and every screen, so they always match. */
    static final String TITLE = "METEOR STRIKE";

    /** Labels for the three difficulties, in the order of {@link meteorstrike.logic.Difficulty} (NORMAL, MEDIUM, HARDCORE). Speeds come from Level. */
    static final String[] DIFFS = {"Easy", "Normal", "Hardcore"};
    /** The chosen difficulty index (0 Easy, 1 Normal, 2 Hardcore). */
    static int difficulty = 0;
    /** Whether sound is on. */
    static boolean soundOn = true;

    /** The logged-in player's name, shown on screens. */
    static String user = "player";
    /** What Esc does on the current screen. */
    static Runnable back;               // what Esc does on the current screen
    /** Receives typed characters during gameplay. */
    static Consumer<String> typed;      // receives typed characters (gameplay only)
    /** Cleanup to run when the current screen is replaced. */
    static Runnable onLeave;            // cleanup when the current screen is replaced

    /** The game window. */
    private static Stage stage;
    /** The current screen, and the popups shown on top of it. */
    private static StackPane content, overlays;

    /** One popup on the popup stack. */
    private static final class Layer {
        /** The popup node. */
        final Node node;
        /** What runs when Esc closes the popup, or null. */
        final Runnable onClose;
        /** True if Esc may close the popup. */
        final boolean dismissable;
        /**
         * Creates a popup entry.
         *
         * @param n the popup node
         * @param c what runs when Esc closes it, or null
         * @param d true if Esc may close it
         */
        Layer(Node n, Runnable c, boolean d) { node = n; onClose = c; dismissable = d; }
    }
    /** The open popups, newest first. */
    private static final Deque<Layer> layers = new ArrayDeque<>();

    @Override
    public void start(Stage s) {
        stage = s;
        GameData.init();                       // JSON save folder, accounts and the word bank
        content = new StackPane();
        overlays = new StackPane();
        overlays.setPickOnBounds(false);
        overlays.setMouseTransparent(true);

        // Everything is laid out in a 1280x720 design space and scaled to the window (1920x1080 = 1.5x).
        StackPane design = new StackPane(content, overlays);
        design.setMinSize(Ui.W, Ui.H);
        design.setPrefSize(Ui.W, Ui.H);
        design.setMaxSize(Ui.W, Ui.H);
        design.setClip(new Rectangle(Ui.W, Ui.H));
        StackPane shell = new StackPane(design);
        shell.setStyle("-fx-background-color:black;");
        // Open at 1920x1080 at most, shrunk (16:9) to fit this monitor's usable area, then centred.
        Rectangle2D vb = Screen.getPrimary().getVisualBounds();
        double k0 = Math.min(1.0, Math.min(vb.getWidth() * 0.96 / 1920, vb.getHeight() * 0.90 / 1080));
        Scene scene = new Scene(shell, 1920 * k0, 1080 * k0);
        Runnable fit = () -> {
            double k = Math.min(scene.getWidth() / Ui.W, scene.getHeight() / Ui.H);
            design.setScaleX(k);
            design.setScaleY(k);
        };
        scene.widthProperty().addListener((o, a, b) -> fit.run());
        scene.heightProperty().addListener((o, a, b) -> fit.run());
        fit.run();

        scene.addEventFilter(KeyEvent.KEY_PRESSED, e -> {
            if (e.getCode() == KeyCode.ESCAPE) {
                esc();
                e.consume();
            } else if (e.getCode() == KeyCode.F11) {
                stage.setFullScreen(!stage.isFullScreen());
                e.consume();
            } else if (e.getCode() == KeyCode.ENTER && scene.getFocusOwner() instanceof Button b) {
                b.fire();
                e.consume();
            }
        });
        scene.addEventHandler(KeyEvent.KEY_TYPED, e -> { if (typed != null) typed.accept(e.getCharacter()); });

        stage.setTitle(TITLE);
        stage.setMinWidth(640);
        stage.setMinHeight(360);
        stage.setScene(scene);
        stage.setOnCloseRequest(e -> GameData.save());   // closing the window keeps the player's progress
        stage.centerOnScreen();
        stage.show();
        Screens.toMainMenu();
    }

    /**
     * Replaces the current screen and closes any popups.
     *
     * @param screen     the new screen
     * @param backAction what Esc does on it, or null
     */
    static void show(Parent screen, Runnable backAction) {
        if (onLeave != null) { onLeave.run(); onLeave = null; }
        layers.clear();
        overlays.getChildren().clear();
        overlays.setMouseTransparent(true);
        typed = null;
        back = backAction;
        content.getChildren().setAll(screen);
    }

    /**
     * Shows a popup over the current screen.
     *
     * @param n           the popup
     * @param onClose     what runs when Esc closes it, or null
     * @param dismissable true if Esc may close it
     */
    static void overlay(Node n, Runnable onClose, boolean dismissable) {
        StackPane dim = new StackPane(n);
        dim.setStyle("-fx-background-color:rgba(0,0,0,0.65);");
        layers.push(new Layer(dim, onClose, dismissable));
        overlays.getChildren().add(dim);
        overlays.setMouseTransparent(false);
    }

    /** Closes the newest popup. */
    static void closeOverlay() {
        if (layers.isEmpty()) return;
        Layer l = layers.pop();
        overlays.getChildren().remove(l.node);
        overlays.setMouseTransparent(layers.isEmpty());
    }

    /** Handles Esc: closes the newest popup if allowed, otherwise goes back. */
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

    // ---- accounts: backed by AccountManager and the JSON files in GameData.DATA_FOLDER ----
    /**
     * Logs a player in.
     *
     * @param u the username
     * @param p the password
     * @return true if the login worked
     */
    static boolean authenticate(String u, String p) { return GameData.login(u.trim(), p); }
    /**
     * Unlocks parent / teacher mode.
     *
     * @param p the parent password
     * @return true if the password was right
     */
    static boolean checkParent(String p) { return GameData.accounts().loginParent(p); }

    /**
     * Starts the game.
     *
     * @param args command line arguments, passed to JavaFX
     */
    public static void main(String[] args) { launch(args); }
}
