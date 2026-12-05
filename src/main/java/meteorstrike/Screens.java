package meteorstrike;

import javafx.animation.PauseTransition;
import javafx.application.Platform;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Cursor;
import javafx.scene.Group;
import javafx.scene.Node;
import javafx.scene.effect.ColorAdjust;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.util.Duration;
import meteorstrike.logic.Account;
import meteorstrike.logic.AccountManager;
import meteorstrike.logic.Boss;
import meteorstrike.logic.Credentials;
import meteorstrike.logic.Difficulty;
import meteorstrike.logic.HighScoreEntry;
import meteorstrike.logic.Level;
import meteorstrike.logic.PlayWindow;
import meteorstrike.logic.Progress;
import meteorstrike.logic.Statistics;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Every non-gameplay screen plus shared popups. Accounts, progress, statistics and high scores come from the
 * back end through {@link GameData} (AccountManager and the JSON repository).
 * 
 * @author Sahaib Rakhra
 * @author Lance Zou
 */
final class Screens {
    /** The level shown on the menu planet and preselected on level select. */
    static int selectedLevel = 1;                 // level shown on the menu planet and preselected on level select
    /** The tutorial animation now playing, so it can be stopped when the screen changes. */
    private static TutorialAnims.Anim tutCur;
    /** Typed-key handler for the level select screen built last: the number keys pick a planet. */
    private static Consumer<String> levelKeys;

    /** Shown wherever a new password is typed, matching AccountManager.isValidPassword. */
    private static final String PASSWORD_RULE = "Passwords need 6+ characters, at least 1 number and 2 symbols (like !@).";

    /** Keeps white text readable on the white stripe of the backdrop. */
    private static final String LABEL_SHADOW = "-fx-effect:dropshadow(three-pass-box,black,0,1,2,2);";

    /** Holds static screens only, so it is never created. */
    private Screens() {}

    // ---------- navigation ----------
    /** Logs any player out and shows the main menu (the first screen, requirement 3.1.3). */
    static void toMainMenu() {
        GameData.logout();
        Main.user = "";
        Main.show(mainMenu(), null);
    }
    /** Shows the login screen; Esc goes back to the main menu. */
    static void toLogin()          { Main.show(login(), Screens::toMainMenu); }
    /** The player screen (requirement 3.1.5), shown after logging in. */
    static void toMenu()           { Main.show(menu(), Screens::toMainMenu); }
    /** Shows level select; the number keys pick a planet, Enter starts it and Esc goes back. */
    static void toLevels() {
        Main.show(levels(), Screens::home);
        Main.typed = levelKeys;               // set after show(), which clears the previous screen's handler
    }
    /** Shows the stats and settings screen. */
    static void toStats()          { Main.show(stats(), Screens::home); }
    /** Shows the high score tables. */
    static void toScores()         { Main.show(scores(), Screens::home); }
    /** Shows the parent / teacher password screen. */
    static void toParentLogin()    { Main.show(parentLogin(), Screens::home); }
    /** Shows the parent / teacher controls; leaving them locks parent mode again. */
    static void toParentControls() { Main.show(parentControls(), Screens::leaveParent); }

    /** Goes "back home": the player screen when someone is logged in, otherwise the main menu. */
    static void home() {
        if (GameData.account() != null) toMenu();
        else Main.show(mainMenu(), null);
    }

    /** Leaves parent / teacher mode (the player stays logged in) and returns home. */
    static void leaveParent() {
        GameData.accounts().logoutParent();
        home();
    }

    /** Shows the tutorial and stops its animation when the player leaves. */
    static void toTutorial() {
        Main.show(tutorial(), Screens::home);
        Main.onLeave = () -> { if (tutCur != null) tutCur.stop(); };
    }

    /**
     * Starts a level, unless the player has used up their play time limit or
     * it is outside the hours a parent allows. Like the time limit, the hours
     * are checked when a level starts, so a level already being played is
     * finished and the next one is refused. The hours also cover the playable
     * tutorial; the time limit does not.
     *
     * @param level the level to play, 0 for the tutorial
     * @param diff  the difficulty index (0 Easy, 1 Normal, 2 Hardcore)
     */
    static void toGame(int level, int diff) {
        if (level != Level.TUTORIAL_LEVEL && GameData.accounts().isOverPlayTimeLimit()) {
            home();
            Main.overlay(Ui.dialog("TIME'S UP",
                    Ui.lbl("You have reached your play time limit. Ask a parent or teacher for more time.", 16, Ui.BLACK, true),
                    Ui.btn("OK", Ui.RED, "white", 200, 44, Main::closeOverlay)), null, true);
            return;
        }
        if (GameData.accounts().isOutsidePlayWindow()) {
            Account acc = GameData.accounts().getCurrentAccount();
            PlayWindow w = acc == null ? null : acc.getCredentials().getPlayWindow();
            home();
            Main.overlay(Ui.dialog("NOT PLAY TIME",
                    Ui.lbl("You can play from " + w + ". Come back then!", 16, Ui.BLACK, true),
                    Ui.btn("OK", Ui.RED, "white", 200, 44, Main::closeOverlay)), null, true);
            return;
        }
        if (level >= 1) selectedLevel = level;
        GameScreen g = new GameScreen(level, diff);
        Main.show(g.view(), g::pause);            // Esc pauses during play
        Main.typed = g::onKey;
        Main.onLeave = g::stop;
        g.start();
    }

    /**
     * Starts the playable tutorial from the How to Play screen. A player who
     * is not logged in gets a popup asking them to log in first instead; Enter
     * or Esc closes it.
     */
    static void tryTutorial() {
        if (GameData.accounts().getCurrentAccount() == null) {
            Button ok = Ui.btn("OK", Ui.RED, "white", 200, 44, Main::closeOverlay);
            Main.overlay(Ui.dialog("PLEASE LOGIN FIRST!",
                    Ui.lbl("Log in to your account to try the tutorial.", 16, Ui.BLACK, true), ok), null, true);
            Platform.runLater(ok::requestFocus);
            return;
        }
        toGame(Level.TUTORIAL_LEVEL, 0);
    }

    // ---------- helpers ----------
    /**
     * Builds a screen header: a back button and the screen title.
     *
     * @param title the screen title
     * @param back  what the back button does
     * @return the header row
     */
    private static HBox top(String title, Runnable back) {
        HBox h = new HBox(20, Ui.btn("< BACK", "white", Ui.BLACK, 130, 42, back), Ui.title(title, 36));
        h.setAlignment(Pos.CENTER_LEFT);
        return h;
    }

    /**
     * Lays out a screen: background, header, centred content and a footer of key hints.
     *
     * @param bg     the background
     * @param top    the header
     * @param center the main content
     * @param hint   the key hints for the footer
     * @return the finished screen
     */
    private static Parent wrap(Node bg, Node top, Node center, String hint) {
        BorderPane bp = new BorderPane();
        bp.setTop(top);
        bp.setCenter(center);
        bp.setBottom(Ui.footer(hint));
        BorderPane.setMargin(top, new Insets(16, 20, 0, 20));
        BorderPane.setAlignment(center, Pos.CENTER);
        return new StackPane(bg, bp);
    }

    /**
     * Builds one row of the stats table: the name on the left and the value on the right.
     *
     * @param name  the statistic's name
     * @param value the value to show
     * @return the row
     */
    private static HBox statRow(String name, String value) {
        Label n = Ui.lbl(name, 15, "#555555", true);
        Region sp = new Region();
        HBox.setHgrow(sp, Priority.ALWAYS);
        HBox r = new HBox(n, sp, Ui.lbl(value, 20, Ui.BLACK, true));
        r.setAlignment(Pos.CENTER_LEFT);
        return r;
    }

    /**
     * Three difficulty toggles bound to Main.difficulty; the choice is saved to the player's progress.
     *
     * @return the row of toggles
     */
    static HBox difficultyRow() {
        ToggleGroup tg = new ToggleGroup();
        HBox r = new HBox(6);
        for (int i = 0; i < Main.DIFFS.length; i++) {
            final int k = i;
            ToggleButton t = Ui.toggle(Main.DIFFS[i].toUpperCase(), tg);
            if (i == Main.difficulty) t.setSelected(true);
            t.selectedProperty().addListener((o, a, b) -> {
                if (b && Main.difficulty != k) { Main.difficulty = k; GameData.saveSettings(); }
            });
            r.getChildren().add(t);
        }
        return r;
    }

    /**
     * A planet picture for a level: the sprite team's art, tinted for levels that reuse it.
     *
     * @param level the level number
     * @param scale how much to scale the picture
     * @return the picture
     */
    private static Node planetIcon(int level, double scale) {
        Node icon = GameData.tinted(Sprites.planetIcon(GameData.art(level)), level);
        icon.setScaleX(scale);
        icon.setScaleY(scale);
        return new Group(icon);
    }

    // ---------- login ----------
    /**
     * Builds the login screen.
     *
     * @return the login screen
     */
    static Parent login() {
        TextField u = Ui.field("Username");
        PasswordField p = Ui.pass("Password");
        TextField shown = Ui.field("Password");             // plain-text copy of the password, for SHOW
        shown.textProperty().bindBidirectional(p.textProperty());
        shown.setVisible(false);
        shown.setManaged(false);
        Button eye = Ui.btn("SHOW", "white", Ui.BLACK, 84, 40, () -> { });
        eye.setOnAction(e -> {
            boolean show = !shown.isVisible();
            shown.setVisible(show);
            shown.setManaged(show);
            p.setVisible(!show);
            p.setManaged(!show);
            eye.setText(show ? "HIDE" : "SHOW");
            (show ? shown : p).requestFocus();
            (show ? shown : p).end();
        });
        for (TextField f : new TextField[]{p, shown}) { f.setPrefWidth(248); f.setMaxWidth(248); }
        HBox passRow = new HBox(8, new StackPane(p, shown), eye);
        passRow.setAlignment(Pos.CENTER_LEFT);
        Label err = Ui.lbl("", 14, Ui.RED, true);
        VBox[] ref = new VBox[1];
        Runnable submit = () -> {
            if (Main.authenticate(u.getText(), p.getText())) {
                toMenu();
            } else {
                err.setText("Incorrect username or password");
                Ui.shake(ref[0]);
            }
        };
        u.setOnAction(e -> p.requestFocus());
        p.setOnAction(e -> submit.run());
        shown.setOnAction(e -> submit.run());
        VBox card = Ui.dialog("LOG IN",
                Ui.lbl("Username", 13, "#555555", true), u,
                Ui.lbl("Password", 13, "#555555", true), passRow, err,
                Ui.btn("LOG IN", Ui.RED, "white", 340, 48, submit),
                Ui.btn("CREATE ACCOUNT", Ui.BLACK, "white", 340, 42, () -> createAccount(name -> {
                    u.setText(name);
                    p.clear();
                    err.setText("Account created. Log in to play!");
                    p.requestFocus();
                })));
        card.setPrefWidth(400);
        ref[0] = card;

        VBox left = new VBox(28, Ui.logo(Main.TITLE, 56), card);
        left.setAlignment(Pos.CENTER_LEFT);
        HBox row = new HBox(90, left, Sprites.astronaut());
        row.setAlignment(Pos.CENTER_LEFT);
        row.setPadding(new Insets(0, 0, 0, 80));
        HBox topBar = new HBox(Ui.btn("< MAIN MENU", "white", Ui.BLACK, 170, 42, Screens::toMainMenu));
        BorderPane bp = new BorderPane();
        bp.setTop(topBar);
        BorderPane.setMargin(topBar, new Insets(16, 20, 0, 20));
        bp.setCenter(row);
        bp.setBottom(Ui.footer("Tab: next field   Enter: log in   Esc: main menu   New player? Create an account first"));
        Platform.runLater(u::requestFocus);
        return new StackPane(Ui.art(Ui.RED, false), bp);
    }

    // ---------- main menu (requirement 3.1.3): the first screen, before anyone logs in ----------
    /**
     * Builds the main menu, the first screen before anyone logs in (requirement 3.1.3).
     *
     * @return the main menu screen
     */
    static Parent mainMenu() {
        Label tag = Ui.lbl("Type fast. Save your planet.", 22, "white", true);
        tag.setStyle(tag.getStyle() + LABEL_SHADOW);
        VBox left = new VBox(18, Ui.logo(Main.TITLE, 64), tag, menuArt(), credits());
        left.setAlignment(Pos.CENTER_LEFT);
        left.setPadding(new Insets(0, 0, 0, 70));

        Button[] bs = {
            Ui.btn("LOG IN", Ui.RED, "white", 380, 62, Screens::toLogin),
            Ui.btn("HIGH SCORES", Ui.BLACK, "white", 380, 52, Screens::toScores),
            Ui.btn("HOW TO PLAY", Ui.BLACK, "white", 380, 52, Screens::toTutorial),
            Ui.btn("PARENT / TEACHER", Ui.YELLOW, Ui.BLACK, 380, 52, Screens::toParentLogin),
            Ui.btn("EXIT", Ui.BLACK, "white", 380, 48,
                    () -> confirm("Exit Meteor Strike?", Platform::exit))};
        VBox btns = new VBox(14);
        btns.setAlignment(Pos.CENTER_LEFT);
        for (int i = 0; i < bs.length; i++) {
            bs[i].setTranslateX(i * 10);
            btns.getChildren().add(bs[i]);
        }
        Region gap = new Region();
        HBox.setHgrow(gap, Priority.ALWAYS);
        HBox row = new HBox(left, gap, btns);
        row.setAlignment(Pos.CENTER_LEFT);
        row.setPadding(new Insets(0, 90, 0, 0));
        BorderPane bp = new BorderPane();
        bp.setCenter(row);
        bp.setBottom(Ui.footer("Tab: move   Enter: select   F11: full screen"));
        Platform.runLater(bs[0]::requestFocus);
        return new StackPane(Ui.art(Ui.RED, false), bp);
    }

    /**
     * The main menu's game picture: word asteroids raining down on the first planet.
     *
     * @return the picture
     */
    private static Node menuArt() {
        Node planet = planetIcon(1, 1.25);
        planet.setTranslateX(150);
        planet.setTranslateY(50);
        String[] words = {"TYPE", "FAST", "STRIKE"};
        double[][] at = {{-160, -60}, {30, -95}, {-70, 45}};
        StackPane art = new StackPane(planet);
        for (int i = 0; i < words.length; i++) {
            AsteroidSprite a = new AsteroidSprite(words[i], i == 2 ? 30 : 22, i);
            a.setTyped(words[i], i == 0 ? 2 : 0);
            a.setGlow(i == 0, null);
            a.node.setTranslateX(at[i][0]);
            a.node.setTranslateY(at[i][1]);
            a.node.setRotate(-8 + i * 7);
            art.getChildren().add(a.node);
        }
        art.setMinSize(460, 230);
        art.setPrefSize(460, 230);
        art.setMaxSize(460, 230);
        art.setMouseTransparent(true);
        return art;
    }

    /**
     * Developers, team number, term and the CS2212 line (requirement 3.1.3).
     *
     * @return the credits card
     */
    private static Node credits() {
        Label names = Ui.lbl("Developed by " + Credits.developersLine(), 15, Ui.BLACK, true);
        names.setWrapText(true);
        names.setMaxWidth(480);
        VBox card = Ui.dialog("CREDITS",
                Ui.lbl(Credits.teamLine(), 18, Ui.RED, true),
                names,
                Ui.lbl(Credits.COURSE, 14, "#555555", true));
        card.setPrefWidth(520);
        return card;
    }

    /**
     * Create-account popup. If a parent password already exists, it must be typed to create an account.
     * Ticking "parental controls" on the very first account sets the parent password.
     *
     * @param onCreated gets the new username after the account is saved
     */
    static void createAccount(Consumer<String> onCreated) {
        AccountManager am = GameData.accounts();
        boolean parentSet = GameData.repo().loadSettings().isParentalPasswordSet();
        TextField u = Ui.field("Username");
        PasswordField p = Ui.pass("Password");
        PasswordField p2 = Ui.pass("Confirm password");
        CheckBox cb = new CheckBox("Enable parental controls");
        cb.setStyle("-fx-font-weight:bold;-fx-font-size:14px;");
        Ui.glowOnFocus(cb);
        PasswordField pp = Ui.pass(parentSet ? "Parent password (required)" : "New parent password");
        boolean needParent = parentSet && !am.isParent();
        if (parentSet && !needParent) {                     // a parent is already logged in: no need to ask
            pp.setVisible(false);
            pp.setManaged(false);
        } else if (!parentSet) {                            // first parent: only ask when the box is ticked
            pp.visibleProperty().bind(cb.selectedProperty());
            pp.managedProperty().bind(cb.selectedProperty());
        }
        Label rule = Ui.lbl(PASSWORD_RULE, 12, "#555555", false);
        rule.setWrapText(true);
        rule.setMaxWidth(340);
        Label err = Ui.lbl("", 13, Ui.RED, true);
        err.setWrapText(true);
        err.setMaxWidth(340);
        Button ok = Ui.btn("CREATE", Ui.RED, "white", 160, 44, () -> {
            String name = u.getText().trim();
            if (name.isBlank()) { err.setText("Pick a username."); return; }
            if (!AccountManager.isValidPassword(p.getText())) { err.setText(PASSWORD_RULE); return; }
            if (!p.getText().equals(p2.getText())) { err.setText("Passwords don't match."); return; }

            boolean wasParent = am.isParent();
            if (needParent && !am.loginParent(pp.getText())) {
                err.setText("Wrong parent password."); Ui.shake(pp); return;
            }
            if (cb.isSelected() && !parentSet) {             // first parent: set their password
                if (pp.getText().length() < 4) { err.setText("Set a parent password (4+ characters)."); return; }
                am.setupParentalPassword(pp.getText());
                am.loginParent(pp.getText());
            }
            boolean created;
            try {
                created = am.createAccount(name, p.getText(), cb.isSelected());
            } catch (RuntimeException e) {
                created = false;
            }
            if (!wasParent) am.logoutParent();
            if (!created) { err.setText("That username is taken or not allowed."); return; }
            Main.closeOverlay();
            if (onCreated != null) onCreated.accept(name);
        });
        Button cancel = Ui.btn("CANCEL", Ui.BLACK, "white", 160, 44, Main::closeOverlay);
        VBox box = Ui.dialog("CREATE ACCOUNT", u, p, p2, rule, cb, pp, err, new HBox(16, ok, cancel));
        box.setPrefWidth(400);
        Main.overlay(box, null, true);
    }

    // ---------- main menu = player screen (stats, start new game, select level, logout) ----------
    /**
     * Builds the player screen shown after logging in.
     *
     * @return the player screen
     */
    static Parent menu() {
        Statistics st = GameData.stats();
        VBox card = Ui.dialog("PLAYER · " + Main.user.toUpperCase(),
                statRow("Total points", String.format("%,d", GameData.totalBestPoints())),
                statRow("Best WPM", st == null ? "0" : String.valueOf(Math.round(st.getPeakWpm()))),
                statRow("Levels cleared", GameData.clearedCount() + " of " + Level.MAX_LEVEL));
        card.setPrefWidth(380);
        int shown = Math.max(1, Math.min(selectedLevel, GameData.unlockedLevel()));
        VBox left = new VBox(26, Ui.logo(Main.TITLE, 54), card,
                GameData.tinted(Sprites.planetScene(GameData.art(shown)), shown));
        left.setAlignment(Pos.CENTER_LEFT);
        left.setPadding(new Insets(0, 0, 0, 60));

        Button[] bs = {
            Ui.btn("START NEW GAME", Ui.RED, "white", 400, 62, () -> toGame(1, Main.difficulty)),
            Ui.btn("SELECT LEVEL", Ui.BLACK, "white", 400, 48, Screens::toLevels),
            Ui.btn("HOW TO PLAY", Ui.BLACK, "white", 400, 48, Screens::toTutorial),
            Ui.btn("HIGH SCORES", Ui.BLACK, "white", 400, 48, Screens::toScores),
            Ui.btn("STATS & SETTINGS", Ui.BLACK, "white", 400, 48, Screens::toStats),
            Ui.btn("PARENT / TEACHER", Ui.YELLOW, Ui.BLACK, 400, 44, Screens::toParentLogin),
            Ui.btn("LOG OUT", Ui.BLACK, "white", 400, 44, Screens::toMainMenu),
            Ui.btn("EXIT", Ui.BLACK, "white", 400, 44, Screens::exitDialog)};
        VBox btns = new VBox(10);
        btns.setAlignment(Pos.CENTER_LEFT);
        for (int i = 0; i < bs.length; i++) {
            bs[i].setTranslateX(i * 10);
            btns.getChildren().add(bs[i]);
        }
        Sprites.Astro astro = Sprites.astro(0.62, true, -10);        // floating astronaut between the card and the buttons
        StackPane sp = new StackPane(astro.root);
        sp.setAlignment(Pos.CENTER);
        HBox.setHgrow(sp, Priority.ALWAYS);
        HBox row = new HBox(left, sp, btns);
        row.setAlignment(Pos.CENTER_LEFT);
        row.setPadding(new Insets(0, 70, 0, 0));

        Label credits = Ui.lbl("Group 1 · Fall 2026 — Sahaib · Mayar · Rayan · Ettore · Lance\n"
                + "Made for CS2212 at Western University", 13, Ui.BLACK, true);
        credits.setPadding(new Insets(6, 16, 6, 16));
        credits.setMaxWidth(Double.MAX_VALUE);
        credits.setStyle(credits.getStyle() + "-fx-background-color:" + Ui.PAPER + ";-fx-border-color:" + Ui.BLACK + ";-fx-border-width:3 0 0 0;");
        BorderPane bp = new BorderPane();
        bp.setCenter(row);
        bp.setBottom(new VBox(credits, Ui.footer("Tab: move   Enter: select   Esc: log out   F11: full screen")));
        return new StackPane(Ui.art(Ui.RED, false), bp);
    }

    /** Asks whether to save before leaving the game. */
    static void exitDialog() {
        VBox box = Ui.dialog("LEAVE THE GAME?",
                Ui.lbl("Save your progress before exiting?", 15, Ui.BLACK, false),
                Ui.btn("SAVE & EXIT", Ui.RED, "white", 340, 46, () -> { GameData.save(); Platform.exit(); }),
                Ui.btn("EXIT WITHOUT SAVING", Ui.BLACK, "white", 340, 44, Platform::exit),
                Ui.btn("CANCEL", Ui.YELLOW, Ui.BLACK, 340, 40, Main::closeOverlay));
        Main.overlay(box, null, true);
    }

    /**
     * Reusable Yes / No popup.
     *
     * @param text the question
     * @param yes  what runs if the player picks Yes
     */
    static void confirm(String text, Runnable yes) {
        Label l = Ui.lbl(text, 17, Ui.BLACK, true);
        l.setWrapText(true);
        l.setMaxWidth(380);
        HBox row = new HBox(16,
                Ui.btn("YES", Ui.RED, "white", 150, 44, () -> { Main.closeOverlay(); yes.run(); }),
                Ui.btn("NO", Ui.BLACK, "white", 150, 44, Main::closeOverlay));
        Main.overlay(Ui.dialog("ARE YOU SURE?", l, row), null, true);
    }

    // ---------- stats & settings (links to parent/teacher menu) ----------
    /**
     * Builds the stats and settings screen.
     *
     * @return the stats screen
     */
    static Parent stats() {
        GameData.Session s = GameData.session();
        Statistics st = GameData.stats() == null ? new Statistics() : GameData.stats();
        String[][] vals = {
            {String.format("%,d", s.points), fmt(s.bestWpm), fmt(s.averageWpm()), pct(s.accuracy(), s.seconds > 0),
                String.valueOf(s.errors), String.valueOf(s.words), GameData.time(s.seconds),
                String.valueOf(s.bosses), String.valueOf(s.boosters)},
            lifetimeValues(st, GameData.totalBestPoints())};
        Label[] v = new Label[STAT_NAMES.length];
        GridPane g = statGrid(v);
        ToggleGroup tg = new ToggleGroup();
        ToggleButton sb = Ui.toggle("SESSION", tg), l = Ui.toggle("LIFETIME", tg);
        Runnable fill = () -> {
            int k = l.isSelected() ? 1 : 0;
            for (int i = 0; i < v.length; i++) v[i].setText(vals[k][i]);
        };
        tg.selectedToggleProperty().addListener((o, a, b) -> fill.run());
        sb.setSelected(true);
        fill.run();
        VBox left = new VBox(16, new HBox(8, sb, l), g);

        ToggleGroup sg = new ToggleGroup();
        ToggleButton on = Ui.toggle("ON", sg), off = Ui.toggle("OFF", sg);
        (Main.soundOn ? on : off).setSelected(true);
        on.selectedProperty().addListener((o, a, b) -> { if (b) { Main.soundOn = true; GameData.saveSettings(); } });
        off.selectedProperty().addListener((o, a, b) -> { if (b) { Main.soundOn = false; GameData.saveSettings(); } });
        List<Node> rows = new ArrayList<>(List.of(
                Ui.lbl("Sound", 16, Ui.BLACK, true), new HBox(6, on, off),
                Ui.lbl("Default difficulty", 16, Ui.BLACK, true), difficultyRow()));
        if (GameData.accounts().getCurrentAccount() != null) {      // only a logged-in player has a password to change
            rows.add(Ui.btn("CHANGE PASSWORD", Ui.YELLOW, Ui.BLACK, 380, 48, Screens::changePassword));
        }
        rows.add(Ui.btn("PARENT / TEACHER MENU", Ui.BLACK, "white", 380, 48, Screens::toParentLogin));
        VBox settings = Ui.dialog("SETTINGS", rows.toArray(new Node[0]));
        HBox center = new HBox(40, left, settings);
        center.setAlignment(Pos.CENTER);
        return wrap(Ui.art(Ui.RED, false), top("STATS & SETTINGS", Screens::home), center,
                "Tab: move   Enter: select   Esc: back");
    }

    /**
     * Opens the popup where the logged-in player changes their own password. The current password is
     * always needed; an account with parental controls also needs the parent password (see
     * {@link AccountManager#changeOwnPassword}). Tab moves between the fields and buttons, and Enter in
     * any field saves.
     */
    static void changePassword() {
        AccountManager am = GameData.accounts();
        boolean needParent = am.isParentNeededForOwnChanges();
        PasswordField cur = Ui.pass("Current password");
        PasswordField np = Ui.pass("New password");
        PasswordField np2 = Ui.pass("Confirm new password");
        PasswordField pp = Ui.pass("Parent password (required)");
        pp.setVisible(needParent);
        pp.setManaged(needParent);
        Label rule = Ui.lbl(PASSWORD_RULE, 12, "#555555", false);
        rule.setWrapText(true);
        rule.setMaxWidth(340);
        Label err = Ui.lbl("", 13, Ui.RED, true);
        err.setWrapText(true);
        err.setMaxWidth(340);
        Runnable ok = () -> {
            if (!AccountManager.isValidPassword(np.getText())) { err.setText(PASSWORD_RULE); Ui.shake(np); return; }
            if (!np.getText().equals(np2.getText())) { err.setText("New passwords don't match."); Ui.shake(np2); return; }
            switch (am.changeOwnPassword(cur.getText(), np.getText(), needParent ? pp.getText() : null)) {
                case CHANGED:
                    Main.closeOverlay();
                    Button done = Ui.btn("OK", Ui.RED, "white", 200, 44, Main::closeOverlay);
                    Main.overlay(Ui.dialog("PASSWORD CHANGED",
                            Ui.lbl("Use your new password next time you log in.", 16, Ui.BLACK, true), done), null, true);
                    Platform.runLater(done::requestFocus);
                    break;
                case WRONG_PASSWORD:
                    err.setText("Your current password is wrong."); Ui.shake(cur);
                    break;
                case WRONG_PARENT_PASSWORD:
                    err.setText("Wrong parent password. Your account has parental controls, so a parent must agree.");
                    Ui.shake(pp);
                    break;
                case INVALID_NEW_PASSWORD:
                    err.setText(PASSWORD_RULE);
                    break;
                default:
                    err.setText("Log in first.");
            }
        };
        for (PasswordField f : new PasswordField[]{cur, np, np2, pp}) f.setOnAction(e -> ok.run());
        VBox box = Ui.dialog("CHANGE PASSWORD", cur, np, np2, pp, rule, err, saveCancelRow(ok));
        box.setPrefWidth(400);
        Main.overlay(box, null, true);
        Platform.runLater(cur::requestFocus);
    }

    /** The statistics shown in every stats grid, in the order they are laid out. */
    private static final String[] STAT_NAMES = {"Total points", "Best WPM", "Average WPM", "Accuracy", "Errors",
            "Words typed", "Time played", "Bosses defeated", "Boosters used"};

    /**
     * Builds the three-column grid of stat cells used by the stats screen and the parent's player stats popup.
     *
     * @param values gets one empty label per entry in {@link #STAT_NAMES}, for the caller to fill in
     * @return the grid
     */
    private static GridPane statGrid(Label[] values) {
        GridPane g = new GridPane();
        g.setHgap(14);
        g.setVgap(14);
        for (int i = 0; i < STAT_NAMES.length; i++) {
            values[i] = Ui.lbl("", 26, Ui.BLACK, true);
            VBox cell = Ui.panel(Ui.lbl(STAT_NAMES[i], 13, "#555555", true), values[i]);
            cell.setMinWidth(165);
            g.add(cell, i % 3, i / 3);
        }
        return g;
    }

    /**
     * Formats a player's lifetime statistics in the order of {@link #STAT_NAMES}.
     *
     * @param st          the player's statistics
     * @param totalPoints the sum of the player's best score on each level
     * @return one display value per stat
     */
    private static String[] lifetimeValues(Statistics st, int totalPoints) {
        return new String[]{String.format("%,d", totalPoints), fmt(st.getPeakWpm()), fmt(st.getAverageWpm()),
                pct(st.getAccuracy(), st.getTimePlayed() > 0), String.valueOf(st.getErrorCount()),
                String.valueOf(st.getWordsTyped()), GameData.time(st.getTimePlayed()),
                String.valueOf(st.getBossesDefeated()), String.valueOf(st.getBoostersUsed())};
    }

    /**
     * Formats a typing speed as a whole number.
     *
     * @param wpm the words per minute
     * @return the rounded speed
     */
    private static String fmt(double wpm) { return String.valueOf(Math.round(wpm)); }

    /**
     * Formats an accuracy as a percentage.
     *
     * @param accuracy the accuracy, 0 to 100
     * @param any      false if nothing has been typed yet
     * @return the percentage, or "-" when there is nothing to show
     */
    private static String pct(double accuracy, boolean any) { return any ? Math.round(accuracy) + "%" : "-"; }

    // ---------- level select ----------
    /**
     * Builds level select. Planets are picked by clicking or with the number keys (see {@link #levelKeys}).
     *
     * @return the level select screen
     */
    static Parent levels() {
        int n = Level.MAX_LEVEL;
        int unlocked = GameData.unlockedLevel();
        Progress prog = GameData.progress();
        int[] sel = {Math.max(1, Math.min(selectedLevel, unlocked))};
        Circle[] ring = new Circle[n];
        Node[] icon = new Node[n];
        Label[] st = new Label[n];
        StackPane[] pick = new StackPane[n];
        Label iTitle = Ui.lbl("", 24, Ui.BLACK, true);
        Label iGoal = Ui.lbl("", 15, Ui.BLACK, false);
        Label iBoss = Ui.lbl("", 15, Ui.BLACK, false);
        Label iWpm = Ui.lbl("", 15, Ui.BLACK, false);
        Label iBest = Ui.lbl("", 15, Ui.BLACK, false);
        Runnable refresh = () -> {
            for (int i = 0; i < n; i++) {
                int lv = i + 1;
                ring[i].setVisible(lv == sel[0]);                                   // yellow selection ring
                icon[i].setEffect(lv > unlocked ? new ColorAdjust(0, -1, -0.45, 0) : null);   // locked = greyed out
                st[i].setText(GameData.isCleared(lv) ? "CLEARED" : (lv <= unlocked ? "UNLOCKED" : "LOCKED"));
            }
            Level lvl = new Level(sel[0]);
            iTitle.setText("Level " + sel[0] + " · " + GameData.name(sel[0]));
            iGoal.setText("Goal: destroy " + lvl.getRequiredAsteroids() + " asteroids");
            iBoss.setText(lvl.isBossLevel() ? "Boss: " + Boss.nameFor(sel[0]) + " (after the goal)" : "Boss: none");
            // WPM the level expects, then its titan's (Boss.BOSS_WPM_BONUS more), on Easy, Normal and Hardcore
            StringBuilder wpm = new StringBuilder("WPM, level → titan:");
            for (Difficulty d : Difficulty.values()) {
                wpm.append(d == Difficulty.NORMAL ? " " : " · ").append(Main.DIFFS[d.ordinal()]).append(' ')
                        .append(lvl.getExpectedWpm(d)).append(" → ").append(Boss.getRequiredWpm(sel[0], d));
            }
            iWpm.setText(lvl.isBossLevel() ? wpm.toString() : "");
            iBest.setText("Your best: " + String.format("%,d", prog == null ? 0 : prog.getHighScore(sel[0])));
        };
        HBox planets = new HBox(14);
        planets.setAlignment(Pos.CENTER);
        for (int i = 0; i < n; i++) {
            final int lv = i + 1;
            ring[i] = new Circle(GameData.art(lv) == 3 ? 40 : 48);
            ring[i].setFill(Color.TRANSPARENT);
            ring[i].setStroke(Color.web(Ui.YELLOW));                // yellow stands out on the red background
            ring[i].setStrokeWidth(6);
            icon[i] = planetIcon(lv, 0.68);
            st[i] = Ui.lbl("", 13, "white", true);
            st[i].setStyle(st[i].getStyle() + LABEL_SHADOW);
            Label num = Ui.title("" + lv, 22);
            StackPane.setAlignment(num, Pos.TOP_LEFT);
            StackPane sp = new StackPane(ring[i], icon[i], num);
            sp.setMinSize(124, 110);
            sp.setCursor(Cursor.HAND);
            pick[i] = sp;
            sp.setOnMouseClicked(e -> {
                if (lv <= unlocked) { sel[0] = lv; selectedLevel = lv; refresh.run(); } else Ui.shake(sp);
            });
            Label nm = Ui.lbl(GameData.name(lv).toUpperCase(), 17, "white", true);
            nm.setStyle(nm.getStyle() + LABEL_SHADOW);
            VBox col = new VBox(6, sp, nm, st[i]);
            col.setAlignment(Pos.CENTER);
            col.setTranslateY(i % 2 == 1 ? -36 : 0);
            planets.getChildren().add(col);
        }
        Button start = Ui.btn("START LEVEL", Ui.RED, "white", 340, 54, () -> toGame(sel[0], Main.difficulty));
        VBox info = Ui.dialog("LEVEL INFO", iTitle, iGoal, iBoss, iWpm, iBest, Ui.lbl("Difficulty", 15, Ui.BLACK, true), difficultyRow(),
                start);
        Platform.runLater(start::requestFocus);   // so Enter starts the level rather than pressing BACK
        refresh.run();
        // A number key picks that planet like a click does (a locked one shakes). Typed characters are used,
        // so both the top row and the number pad work. Enter is left to the focused START LEVEL button: the
        // Enter that opened this screen still sends its typed character, which must not start a level.
        levelKeys = ch -> {
            if (ch.length() != 1 || ch.charAt(0) < '1' || ch.charAt(0) > '0' + n) return;
            int lv = ch.charAt(0) - '0';
            if (lv <= unlocked) { sel[0] = lv; selectedLevel = lv; refresh.run(); } else Ui.shake(pick[lv - 1]);
        };
        HBox center = new HBox(36, planets, info);
        center.setAlignment(Pos.CENTER);
        return wrap(Ui.art(Ui.RED, false), top("CHOOSE A PLANET", Screens::home), center,
                "Click a planet or press 1-" + n + "   Enter: start   Esc: back");
    }

    // ---------- tutorial (mini animations) ----------
    /**
     * Builds the tutorial screen with its mini animations.
     *
     * @return the tutorial screen
     */
    static Parent tutorial() {
        String[] heads = {"1 · TYPE TO DESTROY", "2 · POINTS & HIGH SCORES", "3 · SHIELDS", "4 · LEVELS & DIFFICULTY",
                "5 · LOGGING IN", "6 · POWER-UPS"};
        String[] caps = {
            "An asteroid falls toward your planet with a word on it. Type the word letter by letter: every correct letter lights up, and the asteroid explodes when you finish. Esc or 0 pauses the game.",
            "Longer words come on bigger asteroids: up to 5 letters is small (10 points), 6 to 8 letters is medium (50) and 9 or more is big (100). Easy gives 0.75x points and Hardcore 1.5x. A wrong key loses 5 points. When a round ends your score is saved, and the best scores appear on the High Scores screen.",
            "If an asteroid reaches the planet, the shield takes damage. The bar at the bottom of the screen turns from green to yellow to red as the shield drops. Lose it all and the level is over.",
            "Destroy enough asteroids to clear a level and unlock the next planet. There are " + Level.MAX_LEVEL + " planets with harder words and faster asteroids, and each one ends with a titan: type fast enough to beat it before it breaks your shield. Titans get tougher on every planet. Pick Easy, Normal or Hardcore before you start.",
            "New here? Press Create Account on the login screen, then log in with your username and password. Your progress and statistics are saved to your account.",
            "Type a coloured asteroid to earn its power-up. Press 1 for Slow Time (in a titan fight it slows the asteroids falling at you, not the ones you throw), 2 to arm Grapeshot (the next word you finish also blows up every asteroid near it), or 3 for Mega Blast (destroys every asteroid on screen)."};
        int[] step = {0};
        StackPane animBox = new StackPane();
        animBox.setMinSize(TutorialAnims.W, TutorialAnims.H);
        animBox.setMaxSize(TutorialAnims.W, TutorialAnims.H);
        Label head = Ui.title(heads[0], 28);
        Label cap = Ui.lbl(caps[0], 18, Ui.BLACK, true);
        cap.setWrapText(true);
        cap.setPrefWidth(420);
        Label count = Ui.lbl("Step 1 of " + TutorialAnims.COUNT, 14, "#555555", true);
        Runnable upd = () -> {
            if (tutCur != null) tutCur.stop();
            tutCur = TutorialAnims.create(step[0]);
            animBox.getChildren().setAll(tutCur.pane);
            tutCur.play();
            head.setText(heads[step[0]]);
            cap.setText(caps[step[0]]);
            count.setText("Step " + (step[0] + 1) + " of " + TutorialAnims.COUNT);
        };
        Button prev = Ui.btn("< PREV", Ui.BLACK, "white", 140, 44, () -> { if (step[0] > 0) { step[0]--; upd.run(); } });
        Button next = Ui.btn("NEXT >", Ui.BLACK, "white", 140, 44, () -> { if (step[0] < TutorialAnims.COUNT - 1) { step[0]++; upd.run(); } });
        Button tryIt = Ui.btn("TRY IT!", Ui.RED, "white", 220, 56, Screens::tryTutorial);
        HBox nav = new HBox(24, prev, tryIt, next);
        nav.setAlignment(Pos.CENTER);
        VBox side = Ui.panel(head, cap, count);
        side.setPrefWidth(450);
        HBox mid = new HBox(30, animBox, side);
        mid.setAlignment(Pos.CENTER);
        VBox center = new VBox(18, mid, nav);
        center.setAlignment(Pos.CENTER);
        upd.run();
        return wrap(Ui.art(Ui.RED, false), top("HOW TO PLAY", Screens::home), center,
                "Tab: move   Enter: select   Esc: back");
    }

    // ---------- high scores (top ten per level, from highscores.json) ----------
    /**
     * Builds the high score tables, the top ten for each level.
     *
     * @return the high scores screen
     */
    static Parent scores() {
        String[] badge = {Ui.YELLOW, "#D0D0D0", "#E09A5B"};
        VBox list = new VBox(8);
        list.setMaxWidth(700);
        list.setMinWidth(700);
        Consumer<Integer> show = lv -> {
            list.getChildren().clear();
            List<HighScoreEntry> rows = GameData.highScores().getTopTen(String.valueOf(lv));
            if (rows.isEmpty()) {
                Label none = Ui.lbl("No scores on " + GameData.name(lv) + " yet. Be the first!", 20, Ui.BLACK, true);
                none.setPadding(new Insets(14, 18, 14, 18));
                none.setMaxWidth(Double.MAX_VALUE);
                none.setStyle(none.getStyle() + "-fx-background-color:white;-fx-border-color:" + Ui.BLACK + ";-fx-border-width:3;");
                list.getChildren().add(none);
                return;
            }
            for (int i = 0; i < rows.size(); i++) {
                HighScoreEntry e = rows.get(i);
                boolean me = e.getUsername().equalsIgnoreCase(Main.user);
                Circle cc = new Circle(16, Color.web(i < 3 ? badge[i] : "white"));
                cc.setStroke(Color.web(Ui.BLACK));
                cc.setStrokeWidth(3);
                StackPane rk = new StackPane(cc, Ui.lbl("" + (i + 1), 16, Ui.BLACK, true));
                Label nm = Ui.lbl(e.getUsername() + (me ? " (you)" : ""), 19, Ui.BLACK, true);
                nm.setMaxWidth(Double.MAX_VALUE);
                HBox.setHgrow(nm, Priority.ALWAYS);
                Label sc = Ui.lbl(String.format("%,d", e.getScore()), 19, Ui.BLACK, true);
                HBox row = new HBox(18, rk, nm, sc);
                row.setAlignment(Pos.CENTER_LEFT);
                row.setPadding(new Insets(4, 18, 4, 18));
                row.setStyle("-fx-background-color:" + (me ? Ui.YELLOW : "white") + ";-fx-border-color:" + Ui.BLACK + ";-fx-border-width:3;");
                list.getChildren().add(row);
            }
        };
        ToggleGroup tg = new ToggleGroup();
        HBox tabs = new HBox(6);
        tabs.setAlignment(Pos.CENTER);
        ToggleButton first = null;
        for (int lv = 1; lv <= Level.MAX_LEVEL; lv++) {
            final int k = lv;
            ToggleButton t = Ui.toggle(lv + " · " + GameData.name(lv).toUpperCase(), tg);
            t.selectedProperty().addListener((o, a, b) -> { if (b) show.accept(k); });
            tabs.getChildren().add(t);
            if (lv == Math.max(1, Math.min(selectedLevel, Level.MAX_LEVEL))) first = t;
        }
        VBox center = new VBox(14, tabs, list);
        center.setAlignment(Pos.TOP_CENTER);
        center.setPadding(new Insets(10, 0, 0, 0));
        if (first != null) first.setSelected(true);
        return wrap(Ui.art(Ui.RED, false), top("HIGH SCORES", Screens::home), center, "Click a planet tab   Esc: back");
    }

    // ---------- parent / teacher ----------
    /**
     * Builds the parent / teacher password screen. The first visit sets the password.
     *
     * @return the parent login screen
     */
    static Parent parentLogin() {
        AccountManager am = GameData.accounts();
        boolean set = GameData.repo().loadSettings().isParentalPasswordSet();
        PasswordField pw = Ui.pass(set ? "Parent / teacher password" : "Choose a parent / teacher password");
        PasswordField pw2 = Ui.pass("Confirm password");
        pw2.setVisible(!set);
        pw2.setManaged(!set);
        Label err = Ui.lbl("", 14, Ui.RED, true);
        Runnable go = () -> {
            if (!set) {                                   // first time: create the parent password
                if (pw.getText().length() < 4) { err.setText("Use 4 or more characters."); return; }
                if (!pw.getText().equals(pw2.getText())) { err.setText("Passwords don't match."); return; }
                am.setupParentalPassword(pw.getText());
            }
            if (Main.checkParent(pw.getText())) toParentControls();
            else { err.setText("Wrong password. Try again."); Ui.shake(pw); pw.clear(); }
        };
        pw.setOnAction(e -> { if (set) go.run(); else pw2.requestFocus(); });
        pw2.setOnAction(e -> go.run());
        VBox card = Ui.dialog("PARENT / TEACHER ACCESS",
                Ui.lbl(set ? "Enter the parent password to continue." : "No parent password yet. Choose one to set it up.",
                        15, "#555555", false), pw, pw2, err,
                Ui.btn("ENTER", Ui.RED, "white", 360, 48, go));
        card.setPrefWidth(430);
        return wrap(Ui.art(Ui.RED, true), top("PARENT / TEACHER", Screens::home), card,
                "Enter: confirm   Esc: back");
    }

    /**
     * Builds the parent / teacher controls: every account with buttons to manage it.
     *
     * @return the parent controls screen
     */
    static Parent parentControls() {
        AccountManager am = GameData.accounts();
        TableView<String[]> t = new TableView<>();
        Runnable load = () -> {
            List<String[]> rows = new ArrayList<>();
            for (Account a : am.getAllAccounts()) {
                Progress p = a.getProgress();
                int total = GameData.totalBestPoints(p);
                Credentials c = a.getCredentials();
                String limit = c.isPlayTimeLimited()
                        ? c.getPlayTimeLimit() + " min " + c.getPlayTimeLimitPeriod().name().toLowerCase() : "none";
                rows.add(new String[]{c.getUsername(),
                        "Level " + Math.min(p.getCurrentLevel(), Level.MAX_LEVEL) + " of " + Level.MAX_LEVEL,
                        String.format("%,d", total), limit,
                        c.getPlayWindow() == null ? "any time" : c.getPlayWindow().toString()});
            }
            t.setItems(FXCollections.observableArrayList(rows));
        };
        String[] cols = {"Username", "Progress", "Score", "Time limit", "Play hours"};
        double[] widths = {140, 140, 140, 150, 170};
        for (int i = 0; i < cols.length; i++) {
            final int k = i;
            TableColumn<String[], String> col = new TableColumn<>(cols[i]);
            col.setCellValueFactory(d -> new ReadOnlyStringWrapper(d.getValue()[k]));
            col.setPrefWidth(widths[i]);
            t.getColumns().add(col);
        }
        t.setPlaceholder(Ui.lbl("No accounts yet", 14, "#555555", true));
        t.setPrefWidth(750);
        t.setMaxHeight(420);
        Ui.glowOnFocus(t);
        load.run();
        Label msg = Ui.lbl("", 14, Ui.RED, true);
        msg.setWrapText(true);
        msg.setMaxWidth(300);
        Consumer<Consumer<String>> withSelected = action -> {
            String[] row = t.getSelectionModel().getSelectedItem();
            if (row == null) { msg.setText("Select a player in the table first."); return; }
            msg.setText("");
            action.accept(row[0]);
        };
        t.setRowFactory(tv -> {                          // double-click a player to see their stats
            TableRow<String[]> r = new TableRow<>();
            r.setOnMouseClicked(e -> {
                if (e.getClickCount() == 2 && !r.isEmpty()) playerStats(r.getItem()[0], msg);
            });
            return r;
        });
        VBox side = new VBox(14,
                Ui.btn("CREATE ACCOUNT", Ui.YELLOW, Ui.BLACK, 300, 46,
                        () -> createAccount(name -> { load.run(); msg.setText("Created " + name + "."); })),
                Ui.btn("VIEW STATS & PROGRESS", Ui.BLACK, "white", 300, 46, () -> withSelected.accept(user -> playerStats(user, msg))),
                Ui.btn("RESET PASSWORD", Ui.BLACK, "white", 300, 46, () -> withSelected.accept(user -> resetPassword(user, msg))),
                Ui.btn("RESET TYPING STATS", Ui.BLACK, "white", 300, 46, () -> withSelected.accept(user ->
                        confirm("Reset typing statistics for " + user + "?", () -> {
                            try { am.resetStatistics(user); msg.setText("Statistics reset (" + user + ")."); }
                            catch (RuntimeException e) { msg.setText(e.getMessage()); }
                        }))),
                Ui.btn("SET PLAY TIME LIMIT", Ui.BLACK, "white", 300, 46, () -> withSelected.accept(user -> playLimit(user, msg, load))),
                Ui.btn("SET PLAY HOURS", Ui.BLACK, "white", 300, 46, () -> withSelected.accept(user -> playHours(user, msg, load))),
                msg);
        Button resetScores = Ui.btn("RESET HIGH SCORES", Ui.RED, "white", 240, 42,
                () -> confirm("Reset the high scores to their defaults?", () -> {
                    try { am.resetGlobalHighScores(); msg.setText("High scores reset."); }
                    catch (RuntimeException e) { msg.setText(e.getMessage()); }
                }));
        Region sp = new Region();
        HBox.setHgrow(sp, Priority.ALWAYS);
        HBox topRow = new HBox(20, Ui.btn("< BACK", "white", Ui.BLACK, 130, 42, Screens::leaveParent),
                Ui.title("PARENT / TEACHER", 36), sp, resetScores);
        topRow.setAlignment(Pos.CENTER_LEFT);
        HBox center = new HBox(30, t, side);
        center.setAlignment(Pos.CENTER);
        center.setPadding(new Insets(10, 30, 10, 100));
        return wrap(Ui.art(Ui.RED, true), topRow, center, "Tab: move   Enter: select   Esc: back");
    }

    /**
     * Opens a read-only popup over the parent controls with one player's lifetime typing statistics and
     * level progress (requirement 3.1.12). The player's own settings are not shown, so nothing here can
     * change their account, and closing it returns to the parent controls.
     *
     * @param user the player's username
     * @param msg  the label that reports a problem, such as the account no longer existing
     */
    private static void playerStats(String user, Label msg) {
        Account acc;
        try {
            acc = findAccount(user);
        } catch (RuntimeException e) {
            msg.setText(e.getMessage());
            return;
        }
        if (acc == null) { msg.setText("Couldn't find " + user + "."); return; }
        Progress p = acc.getProgress();
        Statistics st = acc.getStatistics() == null ? new Statistics() : acc.getStatistics();

        Label[] v = new Label[STAT_NAMES.length];
        GridPane g = statGrid(v);
        String[] vals = lifetimeValues(st, GameData.totalBestPoints(p));
        for (int i = 0; i < v.length; i++) v[i].setText(vals[i]);

        int cleared = 0;
        StringBuilder best = new StringBuilder();
        for (int lv = 1; lv <= Level.MAX_LEVEL; lv++) {
            if (p != null && p.getCompletedLevels().contains(lv)) cleared++;
            if (lv > 1) best.append("   ");
            best.append(GameData.name(lv)).append(' ').append(String.format("%,d", p == null ? 0 : p.getHighScore(lv)));
        }
        int level = p == null ? 1 : Math.max(1, Math.min(p.getCurrentLevel(), Level.MAX_LEVEL));
        String diff = p == null || p.getDifficulty() == null ? Main.DIFFS[0]
                : Main.DIFFS[Math.min(p.getDifficulty().ordinal(), Main.DIFFS.length - 1)];
        Label bestLine = Ui.lbl("Best scores: " + best, 14, "#555555", true);
        bestLine.setWrapText(true);
        bestLine.setMaxWidth(530);
        VBox progress = new VBox(8,
                statRow("Current level", "Level " + level + " · " + GameData.name(level)),
                statRow("Levels cleared", cleared + " of " + Level.MAX_LEVEL),
                statRow("Difficulty", diff),
                bestLine);
        progress.setMaxWidth(530);

        Button close = Ui.btn("CLOSE", Ui.RED, "white", 200, 44, Main::closeOverlay);
        Main.overlay(Ui.dialog("STATS · " + user.toUpperCase(),
                Ui.lbl("Lifetime typing stats", 16, Ui.BLACK, true), g,
                Ui.lbl("Progress", 16, Ui.BLACK, true), progress, close), null, true);
        Platform.runLater(close::requestFocus);
    }

    /**
     * Finds a player's account by username, ignoring case. Parent only.
     *
     * @param user the username to look for
     * @return the account, or null if there is none with that name
     * @throws IllegalStateException if a parent is not logged in
     */
    private static Account findAccount(String user) {
        for (Account a : GameData.accounts().getAllAccounts()) {
            if (a.getCredentials().getUsername().equalsIgnoreCase(user)) return a;
        }
        return null;
    }

    /**
     * Opens the popup where a parent sets a new password for a player.
     *
     * @param user the player's username
     * @param msg  the label that reports the result
     */
    private static void resetPassword(String user, Label msg) {
        PasswordField np = Ui.pass("New password");
        Label rule = Ui.lbl(PASSWORD_RULE, 12, "#555555", false);
        rule.setWrapText(true);
        rule.setMaxWidth(340);
        Label err = Ui.lbl("", 13, Ui.RED, true);
        Runnable ok = () -> {
            try {
                if (GameData.accounts().resetPassword(user, np.getText())) {
                    Main.closeOverlay();
                    msg.setText("Password reset (" + user + ").");
                } else {
                    err.setText("That password doesn't follow the rule.");
                }
            } catch (RuntimeException e) {
                err.setText(e.getMessage());
            }
        };
        np.setOnAction(e -> ok.run());
        Main.overlay(Ui.dialog("RESET PASSWORD · " + user.toUpperCase(), np, rule, err,
                saveCancelRow(ok)), null, true);
    }

    /**
     * Opens the popup where a parent sets a daily or weekly play time limit.
     *
     * @param user   the player's username
     * @param msg    the label that reports the result
     * @param reload refreshes the accounts table afterwards
     */
    private static void playLimit(String user, Label msg, Runnable reload) {
        TextField minutes = Ui.field("Minutes (0 = no limit)");
        ToggleGroup tg = new ToggleGroup();
        ToggleButton daily = Ui.toggle("DAILY", tg), weekly = Ui.toggle("WEEKLY", tg);
        daily.setSelected(true);
        Label err = Ui.lbl("", 13, Ui.RED, true);
        Runnable ok = () -> {
            int m;
            try { m = Integer.parseInt(minutes.getText().trim()); } catch (NumberFormatException e) { m = -1; }
            if (m < 0) { err.setText("Type a whole number of minutes."); return; }
            try {
                GameData.accounts().setPlayTimeLimit(user, m,
                        weekly.isSelected() ? Credentials.LimitPeriod.WEEKLY : Credentials.LimitPeriod.DAILY);
                Main.closeOverlay();
                reload.run();
                msg.setText(m == 0 ? "Time limit removed (" + user + ")." : "Time limit set (" + user + ").");
            } catch (RuntimeException e) {
                err.setText(e.getMessage());
            }
        };
        minutes.setOnAction(e -> ok.run());
        Main.overlay(Ui.dialog("PLAY TIME LIMIT · " + user.toUpperCase(), minutes, new HBox(6, daily, weekly), err,
                saveCancelRow(ok)), null, true);
    }

    /**
     * Opens the popup where a parent sets the hours of the day a player may
     * play, by this computer's clock. An end time earlier than the start
     * crosses midnight. Tab moves between the fields and buttons, and Enter
     * in either field saves.
     *
     * @param user   the player's username
     * @param msg    the label that reports the result
     * @param reload refreshes the accounts table afterwards
     */
    private static void playHours(String user, Label msg, Runnable reload) {
        PlayWindow current;
        try {
            Account acc = findAccount(user);
            current = acc == null ? null : acc.getCredentials().getPlayWindow();
        } catch (RuntimeException e) {
            msg.setText(e.getMessage());
            return;
        }
        TextField from = Ui.field("From, e.g. 4 PM or 16:00");
        TextField to = Ui.field("To, e.g. 8 PM or 20:00");
        if (current != null) {
            from.setText(PlayWindow.format(current.getStart()));
            to.setText(PlayWindow.format(current.getEnd()));
        }
        Label help = Ui.lbl("Uses this computer's clock. A level already started can be finished.\n"
                + "For overnight hours, end before you start (e.g. 8 PM to 7 AM).", 12, "#555555", false);
        Label err = Ui.lbl("", 13, Ui.RED, true);
        Runnable ok = () -> {
            PlayWindow w;
            try {
                w = new PlayWindow(PlayWindow.parse(from.getText()), PlayWindow.parse(to.getText()));
            } catch (IllegalArgumentException e) {
                err.setText(e.getMessage());
                return;
            }
            try {
                GameData.accounts().setPlayWindow(user, w);
                Main.closeOverlay();
                reload.run();
                msg.setText("Play hours set to " + w + " (" + user + ").");
            } catch (RuntimeException e) {
                err.setText(e.getMessage());
            }
        };
        Runnable anyTime = () -> {
            try {
                GameData.accounts().setPlayWindow(user, null);
                Main.closeOverlay();
                reload.run();
                msg.setText("Play hours removed (" + user + ").");
            } catch (RuntimeException e) {
                err.setText(e.getMessage());
            }
        };
        from.setOnAction(e -> ok.run());
        to.setOnAction(e -> ok.run());
        Main.overlay(Ui.dialog("PLAY HOURS · " + user.toUpperCase(), from, to, help, err,
                saveCancelRow(ok), Ui.btn("ALLOW ANY TIME", Ui.YELLOW, Ui.BLACK, 336, 44, anyTime)), null, true);
        Platform.runLater(from::requestFocus);
    }

    /**
     * Builds the Save and Cancel buttons used at the bottom of popups.
     *
     * @param save what the Save button does
     * @return the row of buttons
     */
    private static HBox saveCancelRow(Runnable save) {
        return new HBox(16, Ui.btn("SAVE", Ui.RED, "white", 160, 44, save),
                Ui.btn("CANCEL", Ui.BLACK, "white", 160, 44, Main::closeOverlay));
    }

    // ---------- used by GameScreen ----------
    /**
     * Runs something after a short delay without blocking the screen.
     *
     * @param seconds how long to wait
     * @param r       what to run
     */
    static void delay(double seconds, Runnable r) {
        PauseTransition p = new PauseTransition(Duration.seconds(seconds));
        p.setOnFinished(e -> r.run());
        p.play();
    }
}
