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
import meteorstrike.logic.HighScoreEntry;
import meteorstrike.logic.Level;
import meteorstrike.logic.Progress;
import meteorstrike.logic.Statistics;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Every non-gameplay screen plus shared popups. Accounts, progress, statistics and high scores come from the
 * back end through {@link GameData} (AccountManager and the JSON repository).
 *
 * <p>Parts of this file were generated with Claude (Anthropic).</p>
 */
final class Screens {
    static int selectedLevel = 1;                 // level shown on the menu planet and preselected on level select
    private static TutorialAnims.Anim tutCur;

    /** Shown wherever a new password is typed, matching AccountManager.isValidPassword. */
    private static final String PASSWORD_RULE = "Passwords need 6+ characters, at least 1 number and 2 symbols (like !@).";

    /** Keeps white text readable on the white stripe of the backdrop. */
    private static final String LABEL_SHADOW = "-fx-effect:dropshadow(three-pass-box,black,0,1,2,2);";

    private Screens() {}

    // ---------- navigation ----------
    static void toLogin()          { GameData.logout(); Main.show(login(), null); }
    static void toMenu()           { Main.show(menu(), Screens::toLogin); }
    static void toLevels()         { Main.show(levels(), Screens::toMenu); }
    static void toStats()          { Main.show(stats(), Screens::toMenu); }
    static void toScores()         { Main.show(scores(), Screens::toMenu); }
    static void toParentLogin()    { Main.show(parentLogin(), Screens::toMenu); }
    static void toParentControls() { Main.show(parentControls(), Screens::leaveParent); }

    /** Leaves parent / teacher mode (the player stays logged in) and returns to the menu. */
    static void leaveParent() {
        GameData.accounts().logoutParent();
        toMenu();
    }

    static void toTutorial() {
        Main.show(tutorial(), Screens::toMenu);
        Main.onLeave = () -> { if (tutCur != null) tutCur.stop(); };
    }

    static void toGame(int level, int diff) {
        if (level != Level.TUTORIAL_LEVEL && GameData.accounts().isOverPlayTimeLimit()) {
            toMenu();
            Main.overlay(Ui.dialog("TIME'S UP",
                    Ui.lbl("You have reached your play time limit. Ask a parent or teacher for more time.", 16, Ui.BLACK, true),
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

    // ---------- helpers ----------
    private static HBox top(String title, Runnable back) {
        HBox h = new HBox(20, Ui.btn("< BACK", "white", Ui.BLACK, 130, 42, back), Ui.title(title, 36));
        h.setAlignment(Pos.CENTER_LEFT);
        return h;
    }

    private static Parent wrap(Node bg, Node top, Node center, String hint) {
        BorderPane bp = new BorderPane();
        bp.setTop(top);
        bp.setCenter(center);
        bp.setBottom(Ui.footer(hint));
        BorderPane.setMargin(top, new Insets(16, 20, 0, 20));
        BorderPane.setAlignment(center, Pos.CENTER);
        return new StackPane(bg, bp);
    }

    private static HBox statRow(String name, String value) {
        Label n = Ui.lbl(name, 15, "#555555", true);
        Region sp = new Region();
        HBox.setHgrow(sp, Priority.ALWAYS);
        HBox r = new HBox(n, sp, Ui.lbl(value, 20, Ui.BLACK, true));
        r.setAlignment(Pos.CENTER_LEFT);
        return r;
    }

    /** Three difficulty toggles bound to Main.difficulty; the choice is saved to the player's progress. */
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

    /** A planet picture for a level: the sprite team's art, tinted for levels that reuse it. */
    private static Node planetIcon(int level, double scale) {
        Node icon = GameData.tinted(Sprites.planetIcon(GameData.art(level)), level);
        icon.setScaleX(scale);
        icon.setScaleY(scale);
        return new Group(icon);
    }

    // ---------- login ----------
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
        BorderPane bp = new BorderPane();
        bp.setCenter(row);
        bp.setBottom(Ui.footer("Tab: next field   Enter: log in   New player? Create an account first"));
        return new StackPane(Ui.art(Ui.RED, false), bp);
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
            Ui.btn("LOG OUT", Ui.BLACK, "white", 400, 44, Screens::toLogin),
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

    static void exitDialog() {
        VBox box = Ui.dialog("LEAVE THE GAME?",
                Ui.lbl("Save your progress before exiting?", 15, Ui.BLACK, false),
                Ui.btn("SAVE & EXIT", Ui.RED, "white", 340, 46, () -> { GameData.save(); Platform.exit(); }),
                Ui.btn("EXIT WITHOUT SAVING", Ui.BLACK, "white", 340, 44, Platform::exit),
                Ui.btn("CANCEL", Ui.YELLOW, Ui.BLACK, 340, 40, Main::closeOverlay));
        Main.overlay(box, null, true);
    }

    /** Reusable Yes / No popup. */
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
    static Parent stats() {
        String[] names = {"Total points", "Best WPM", "Average WPM", "Accuracy", "Errors", "Words typed",
                "Time played", "Bosses defeated", "Boosters used"};
        GameData.Session s = GameData.session();
        Statistics st = GameData.stats() == null ? new Statistics() : GameData.stats();
        String[][] vals = {
            {String.format("%,d", s.points), fmt(s.bestWpm), fmt(s.averageWpm()), pct(s.accuracy(), s.seconds > 0),
                String.valueOf(s.errors), String.valueOf(s.words), GameData.time(s.seconds),
                String.valueOf(s.bosses), String.valueOf(s.boosters)},
            {String.format("%,d", GameData.totalBestPoints()), fmt(st.getPeakWpm()), fmt(st.getAverageWpm()),
                pct(st.getAccuracy(), st.getTimePlayed() > 0), String.valueOf(st.getErrorCount()),
                String.valueOf(st.getWordsTyped()), GameData.time(st.getTimePlayed()),
                String.valueOf(st.getBossesDefeated()), String.valueOf(st.getBoostersUsed())}};
        Label[] v = new Label[names.length];
        GridPane g = new GridPane();
        g.setHgap(14);
        g.setVgap(14);
        for (int i = 0; i < names.length; i++) {
            v[i] = Ui.lbl("", 26, Ui.BLACK, true);
            VBox cell = Ui.panel(Ui.lbl(names[i], 13, "#555555", true), v[i]);
            cell.setMinWidth(165);
            g.add(cell, i % 3, i / 3);
        }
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
        VBox settings = Ui.dialog("SETTINGS",
                Ui.lbl("Sound", 16, Ui.BLACK, true), new HBox(6, on, off),
                Ui.lbl("Default difficulty", 16, Ui.BLACK, true), difficultyRow(),
                Ui.btn("PARENT / TEACHER MENU", Ui.BLACK, "white", 380, 48, Screens::toParentLogin));
        HBox center = new HBox(40, left, settings);
        center.setAlignment(Pos.CENTER);
        return wrap(Ui.art(Ui.RED, false), top("STATS & SETTINGS", Screens::toMenu), center,
                "Tab: move   Enter: select   Esc: back");
    }

    private static String fmt(double wpm) { return String.valueOf(Math.round(wpm)); }

    private static String pct(double accuracy, boolean any) { return any ? Math.round(accuracy) + "%" : "-"; }

    // ---------- level select ----------
    static Parent levels() {
        int n = Level.MAX_LEVEL;
        int unlocked = GameData.unlockedLevel();
        Progress prog = GameData.progress();
        int[] sel = {Math.max(1, Math.min(selectedLevel, unlocked))};
        Circle[] ring = new Circle[n];
        Node[] icon = new Node[n];
        Label[] st = new Label[n];
        Label iTitle = Ui.lbl("", 24, Ui.BLACK, true);
        Label iGoal = Ui.lbl("", 15, Ui.BLACK, false);
        Label iBoss = Ui.lbl("", 15, Ui.BLACK, false);
        Label iBest = Ui.lbl("", 15, Ui.BLACK, false);
        Runnable refresh = () -> {
            for (int i = 0; i < n; i++) {
                int lv = i + 1;
                ring[i].setVisible(lv == sel[0]);                                   // red selection ring
                icon[i].setEffect(lv > unlocked ? new ColorAdjust(0, -1, -0.45, 0) : null);   // locked = greyed out
                st[i].setText(GameData.isCleared(lv) ? "CLEARED" : (lv <= unlocked ? "UNLOCKED" : "LOCKED"));
            }
            Level lvl = new Level(sel[0]);
            iTitle.setText("Level " + sel[0] + " · " + GameData.name(sel[0]));
            iGoal.setText("Goal: destroy " + lvl.getRequiredAsteroids() + " asteroids");
            iBoss.setText(lvl.isBossLevel() ? "Boss: " + Boss.DEFAULT_NAME + " (after the goal)" : "Boss: none");
            iBest.setText("Your best: " + String.format("%,d", prog == null ? 0 : prog.getHighScore(sel[0])));
        };
        HBox planets = new HBox(14);
        planets.setAlignment(Pos.CENTER);
        for (int i = 0; i < n; i++) {
            final int lv = i + 1;
            ring[i] = new Circle(GameData.art(lv) == 3 ? 40 : 48);
            ring[i].setFill(Color.TRANSPARENT);
            ring[i].setStroke(Color.web(Ui.RED));
            ring[i].setStrokeWidth(6);
            icon[i] = planetIcon(lv, 0.68);
            st[i] = Ui.lbl("", 13, "white", true);
            st[i].setStyle(st[i].getStyle() + LABEL_SHADOW);
            Label num = Ui.title("" + lv, 22);
            StackPane.setAlignment(num, Pos.TOP_LEFT);
            StackPane sp = new StackPane(ring[i], icon[i], num);
            sp.setMinSize(124, 110);
            sp.setCursor(Cursor.HAND);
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
        VBox info = Ui.dialog("LEVEL INFO", iTitle, iGoal, iBoss, iBest, Ui.lbl("Difficulty", 15, Ui.BLACK, true), difficultyRow(),
                Ui.btn("START LEVEL", Ui.RED, "white", 340, 54, () -> toGame(sel[0], Main.difficulty)));
        refresh.run();
        HBox center = new HBox(36, planets, info);
        center.setAlignment(Pos.CENTER);
        return wrap(Ui.art(Ui.RED, false), top("CHOOSE A PLANET", Screens::toMenu), center,
                "Click a planet   Tab / Enter: start   Esc: back");
    }

    // ---------- tutorial (mini animations) ----------
    static Parent tutorial() {
        String[] heads = {"1 · TYPE TO DESTROY", "2 · POINTS & HIGH SCORES", "3 · SHIELDS", "4 · LEVELS & DIFFICULTY",
                "5 · LOGGING IN", "6 · POWER-UPS"};
        String[] caps = {
            "An asteroid falls toward your planet with a word on it. Type the word letter by letter: every correct letter lights up, and the asteroid explodes when you finish. Esc or 0 pauses the game.",
            "Small asteroids are worth 10 points, medium 50 and big 100. A wrong key loses 5 points. When a round ends your score is saved, and the best scores appear on the High Scores screen.",
            "If an asteroid reaches the planet, the shield takes damage. The bar at the bottom of the screen turns from green to yellow to red as the shield drops. Lose it all and the level is over.",
            "Destroy enough asteroids to clear a level and unlock the next planet. There are " + Level.MAX_LEVEL + " planets with harder words and faster asteroids, and a boss waits on the last one. Pick Easy, Normal or Hardcore before you start.",
            "New here? Press Create Account on the login screen, then log in with your username and password. Your progress and statistics are saved to your account.",
            "Type a coloured asteroid to earn its power-up. Press 1 for Slow Time, 3 for Mega Blast (destroys every asteroid on screen), and on the boss planet 2 for Grapeshot, which throws nearby asteroids back at the boss."};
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
        Button tryIt = Ui.btn("TRY IT!", Ui.RED, "white", 220, 56, () -> toGame(Level.TUTORIAL_LEVEL, 0));
        HBox nav = new HBox(24, prev, tryIt, next);
        nav.setAlignment(Pos.CENTER);
        VBox side = Ui.panel(head, cap, count);
        side.setPrefWidth(450);
        HBox mid = new HBox(30, animBox, side);
        mid.setAlignment(Pos.CENTER);
        VBox center = new VBox(18, mid, nav);
        center.setAlignment(Pos.CENTER);
        upd.run();
        return wrap(Ui.art(Ui.RED, false), top("HOW TO PLAY", Screens::toMenu), center,
                "Tab: move   Enter: select   Esc: back");
    }

    // ---------- high scores (top ten per level, from highscores.json) ----------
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
        return wrap(Ui.art(Ui.RED, false), top("HIGH SCORES", Screens::toMenu), center, "Click a planet tab   Esc: back");
    }

    // ---------- parent / teacher ----------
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
        return wrap(Ui.art(Ui.RED, true), top("PARENT / TEACHER", Screens::toMenu), card,
                "Enter: confirm   Esc: back");
    }

    static Parent parentControls() {
        AccountManager am = GameData.accounts();
        TableView<String[]> t = new TableView<>();
        Runnable load = () -> {
            List<String[]> rows = new ArrayList<>();
            for (Account a : am.getAllAccounts()) {
                Progress p = a.getProgress();
                int total = 0;
                for (int lv = 1; lv <= Level.MAX_LEVEL; lv++) total += p.getHighScore(lv);
                Credentials c = a.getCredentials();
                String limit = c.isPlayTimeLimited()
                        ? c.getPlayTimeLimit() + " min " + c.getPlayTimeLimitPeriod().name().toLowerCase() : "none";
                rows.add(new String[]{c.getUsername(),
                        "Level " + Math.min(p.getCurrentLevel(), Level.MAX_LEVEL) + " of " + Level.MAX_LEVEL,
                        String.format("%,d", total), limit});
            }
            t.setItems(FXCollections.observableArrayList(rows));
        };
        String[] cols = {"Username", "Progress", "Score", "Time limit"};
        for (int i = 0; i < cols.length; i++) {
            final int k = i;
            TableColumn<String[], String> col = new TableColumn<>(cols[i]);
            col.setCellValueFactory(d -> new ReadOnlyStringWrapper(d.getValue()[k]));
            col.setPrefWidth(i == 3 ? 150 : 140);
            t.getColumns().add(col);
        }
        t.setPlaceholder(Ui.lbl("No accounts with parental controls yet", 14, "#555555", true));
        t.setPrefWidth(580);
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
        VBox side = new VBox(14,
                Ui.btn("CREATE ACCOUNT", Ui.YELLOW, Ui.BLACK, 300, 46,
                        () -> createAccount(name -> { load.run(); msg.setText("Created " + name + "."); })),
                Ui.btn("RESET PASSWORD", Ui.BLACK, "white", 300, 46, () -> withSelected.accept(user -> resetPassword(user, msg))),
                Ui.btn("RESET TYPING STATS", Ui.BLACK, "white", 300, 46, () -> withSelected.accept(user ->
                        confirm("Reset typing statistics for " + user + "?", () -> {
                            try { am.resetStatistics(user); msg.setText("Statistics reset (" + user + ")."); }
                            catch (RuntimeException e) { msg.setText(e.getMessage()); }
                        }))),
                Ui.btn("SET PLAY TIME LIMIT", Ui.BLACK, "white", 300, 46, () -> withSelected.accept(user -> playLimit(user, msg, load))),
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
                new HBox(16, Ui.btn("SAVE", Ui.RED, "white", 160, 44, ok),
                        Ui.btn("CANCEL", Ui.BLACK, "white", 160, 44, Main::closeOverlay))), null, true);
    }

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
                new HBox(16, Ui.btn("SAVE", Ui.RED, "white", 160, 44, ok),
                        Ui.btn("CANCEL", Ui.BLACK, "white", 160, 44, Main::closeOverlay))), null, true);
    }

    // ---------- used by GameScreen ----------
    static void delay(double seconds, Runnable r) {
        PauseTransition p = new PauseTransition(Duration.seconds(seconds));
        p.setOnFinished(e -> r.run());
        p.play();
    }
}
