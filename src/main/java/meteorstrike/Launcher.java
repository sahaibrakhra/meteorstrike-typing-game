package meteorstrike;

import javafx.application.Application;

/**
 * Starts the game from an IDE's Run button. Java refuses to start a class
 * that extends {@link Application} directly when JavaFX is on the classpath
 * ("JavaFX runtime components are missing"). This class does not extend it,
 * so the check is skipped and JavaFX loads normally.
 *
 * @author Ettore Woods
 */
public class Launcher {

    /** Holds the static entry point only, so it is never created. */
    private Launcher() {}

    /**
     * Launches the JavaFX game window.
     *
     * @param args command line arguments, passed to JavaFX
     */
    public static void main(String[] args) {
        Application.launch(Main.class, args);
    }
}
