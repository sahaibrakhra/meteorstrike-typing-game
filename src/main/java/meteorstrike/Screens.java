package meteorstrike;

import javafx.animation.PauseTransition;
import javafx.application.Platform;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Cursor;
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

import java.util.function.BiConsumer;

/** Every non-gameplay screen plus shared popups. Data is mock data: wire it to your JSON files (see TODOs). */
final class Screens {
    static int selectedLevel = 2;                 // level shown on the menu planet and preselected on level select
    static int unlockedLevel = 2;                 // highest unlocked level (1..3); persist in progress.json
    private static TutorialAnims.Anim tutCur;

    private Screens() {}

    // ---------- navigation ----------
    static void toLogin()          { Main.show(login(), null); }
    static void toMenu()           { Main.show(menu(), Screens::toLogin); }
    static void toLevels()         { Main.show(levels(), Screens::toMenu); }
    static void toStats()          { Main.show(stats(), Screens::toMenu); }
    static void toScores()         { Main.show(scores(), Screens::toMenu); }
    static void toParentLogin()    { Main.show(parentLogin(), Screens::toMenu); }
    static void toParentControls() { Main.show(parentControls(), Screens::toMenu); }

    static void toTutorial() {
        Main.show(tutorial(), Screens::toMenu);
        Main.onLeave = () -> { if (tutCur != null) tutCur.stop(); };
    }

    static void toGame(int level, int diff) {
        selectedLevel = level;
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

    /** Three difficulty toggles bound to Main.difficulty. */
    static HBox difficultyRow() {
        ToggleGroup tg = new ToggleGroup();
        HBox r = new HBox(6);
        for (int i = 0; i < Main.DIFFS.length; i++) {
            final int k = i;
            ToggleButton t = Ui.toggle(Main.DIFFS[i].toUpperCase(), tg);
            t.selectedProperty().addListener((o, a, b) -> { if (b) Main.difficulty = k; });
            if (i == Main.difficulty) t.setSelected(true);
            r.getChildren().add(t);
        }
        return r;
    }

    // ---------- login ----------
    static Parent login() {
        TextField u = Ui.field("Username");
        PasswordField p = Ui.pass("Password");
        Label err = Ui.lbl("", 14, Ui.RED, true);
        VBox[] ref = new VBox[1];
        Runnable submit = () -> {
            if (Main.authenticate(u.getText(), p.getText())) {
                Main.user = u.getText();
                toMenu();
            } else {
                err.setText("Incorrect username or password");
                Ui.shake(ref[0]);
            }
        };
        u.setOnAction(e -> p.requestFocus());
        p.setOnAction(e -> submit.run());
        VBox card = Ui.dialog("LOG IN",
                Ui.lbl("Username", 13, "#555555", true), u,
                Ui.lbl("Password", 13, "#555555", true), p, err,
                Ui.btn("LOG IN", Ui.RED, "white", 340, 48, submit),
                Ui.btn("CREATE ACCOUNT", Ui.BLACK, "white", 340, 42, Screens::createAccount));
        card.setPrefWidth(400);
        ref[0] = card;

        VBox left = new VBox(28, Ui.logo(Main.TITLE, 56), card);
        left.setAlignment(Pos.CENTER_LEFT);
        HBox row = new HBox(90, left, Sprites.astronaut());
        row.setAlignment(Pos.CENTER_LEFT);
        row.setPadding(new Insets(0, 0, 0, 80));
        BorderPane bp = new BorderPane();
        bp.setCenter(row);
        bp.setBottom(Ui.footer("Tab: next field   Enter: log in   (demo: any username + a password of 4+ characters)"));
        return new StackPane(Ui.art(Ui.RED, false), bp);
    }

    static void createAccount() {
        TextField u = Ui.field("Username");
        PasswordField p = Ui.pass("Password");
        PasswordField p2 = Ui.pass("Confirm password");
        CheckBox cb = new CheckBox("Enable parental controls");
        cb.setStyle("-fx-font-weight:bold;-fx-font-size:14px;");
        Ui.glowOnFocus(cb);
        PasswordField pp = Ui.pass("Parent password");
        pp.visibleProperty().bind(cb.selectedProperty());
        pp.managedProperty().bind(cb.selectedProperty());
        Label err = Ui.lbl("", 13, Ui.RED, true);
        err.setWrapText(true);
        err.setMaxWidth(340);
        Button ok = Ui.btn("CREATE", Ui.RED, "white", 160, 44, () -> {
            if (u.getText().isBlank() || p.getText().length() < 4) {
                err.setText("Pick a username and a password (4+ characters)."); return;
            }
            if (!p.getText().equals(p2.getText())) { err.setText("Passwords don't match."); return; }
            if (cb.isSelected() && pp.getText().length() < 4) {
                err.setText("Set a parent password (4+ characters)."); return;
            }
            // TODO: save the account to your JSON file; if a parent account already exists, ask for its password first
            Main.closeOverlay();
        });
        Button cancel = Ui.btn("CANCEL", Ui.BLACK, "white", 160, 44, Main::closeOverlay);
        VBox box = Ui.dialog("CREATE ACCOUNT", u, p, p2, cb, pp, err, new HBox(16, ok, cancel));
        box.setPrefWidth(400);
        Main.overlay(box, null, true);
    }

    // ---------- main menu = player screen (stats, start new game, select level, logout) ----------
    static Parent menu() {
        VBox card = Ui.dialog("PLAYER · " + Main.user.toUpperCase(),
                statRow("Total points", "12,480"), statRow("Best WPM", "31"),
                statRow("Levels cleared", (Math.min(unlockedLevel, 3) - 1) + " of 3"));
        card.setPrefWidth(380);
        VBox left = new VBox(26, Ui.logo(Main.TITLE, 54), card, Sprites.planetScene(Math.max(1, Math.min(3, selectedLevel))));
        left.setAlignment(Pos.CENTER_LEFT);
        left.setPadding(new Insets(0, 0, 0, 60));

        Button[] bs = {
            Ui.btn("START NEW GAME", Ui.RED, "white", 400, 62, () -> toGame(1, Main.difficulty)),
            Ui.btn("SELECT LEVEL", Ui.BLACK, "white", 400, 48, Screens::toLevels),
            Ui.btn("HOW TO PLAY", Ui.BLACK, "white", 400, 48, Screens::toTutorial),
            Ui.btn("HIGH SCORES", Ui.BLACK, "white", 400, 48, Screens::toScores),
            Ui.btn("STATS & SETTINGS", Ui.BLACK, "white", 400, 48, Screens::toStats),
            Ui.btn("PARENT / TEACHER", Ui.YELLOW, Ui.BLACK, 400, 44, Screens::toParentLogin),
            Ui.btn("BACK TO LOGIN", Ui.BLACK, "white", 400, 44, Screens::toLogin),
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
        bp.setBottom(new VBox(credits, Ui.footer("Tab: move   Enter: select   Esc: back to login   F11: full screen")));
        return new StackPane(Ui.art(Ui.RED, false), bp);
    }

    static void exitDialog() {
        VBox box = Ui.dialog("LEAVE THE GAME?",
                Ui.lbl("Save your progress before exiting?", 15, Ui.BLACK, false),
                Ui.btn("SAVE & EXIT", Ui.RED, "white", 340, 46, () -> { /* TODO save */ Platform.exit(); }),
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
        String[][] vals = {
            {"1,240", "24", "19", "92%", "11", "58", "0h 08m", "0", "1"},       // this session (mock)
            {"12,480", "31", "19", "91%", "143", "612", "2h 14m", "1", "7"}};   // lifetime (mock)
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
        ToggleButton s = Ui.toggle("SESSION", tg), l = Ui.toggle("LIFETIME", tg);
        Runnable fill = () -> {
            int k = l.isSelected() ? 1 : 0;
            for (int i = 0; i < v.length; i++) v[i].setText(vals[k][i]);
        };
        tg.selectedToggleProperty().addListener((o, a, b) -> fill.run());
        s.setSelected(true);
        fill.run();
        VBox left = new VBox(16, new HBox(8, s, l), g);

        ToggleGroup sg = new ToggleGroup();
        ToggleButton on = Ui.toggle("ON", sg), off = Ui.toggle("OFF", sg);
        (Main.soundOn ? on : off).setSelected(true);
        on.selectedProperty().addListener((o, a, b) -> { if (b) Main.soundOn = true; });
        off.selectedProperty().addListener((o, a, b) -> { if (b) Main.soundOn = false; });
        VBox settings = Ui.dialog("SETTINGS",
                Ui.lbl("Sound", 16, Ui.BLACK, true), new HBox(6, on, off),
                Ui.lbl("Default difficulty", 16, Ui.BLACK, true), difficultyRow(),
                Ui.btn("PARENT / TEACHER MENU", Ui.BLACK, "white", 380, 48, Screens::toParentLogin));
        HBox center = new HBox(40, left, settings);
        center.setAlignment(Pos.CENTER);
        return wrap(Ui.art(Ui.RED, false), top("STATS & SETTINGS", Screens::toMenu), center,
                "Tab: move   Enter: select   Esc: back");
    }

    // ---------- level select ----------
    static Parent levels() {
        String[] names = {"Moon", "Mars", "Saturn"};
        String[] bosses = {"Moon Golem", "Mars Titan", "Ring Warden"};
        int[] goals = {20, 25, 30};
        int[] sel = {Math.max(1, Math.min(Math.min(selectedLevel, unlockedLevel), 3))};
        Circle[] ring = new Circle[3];
        Node[] icon = new Node[3];
        Label[] st = new Label[3];
        Label iTitle = Ui.lbl("", 24, Ui.BLACK, true);
        Label iGoal = Ui.lbl("", 15, Ui.BLACK, false);
        Label iBoss = Ui.lbl("", 15, Ui.BLACK, false);
        Runnable refresh = () -> {
            for (int i = 0; i < 3; i++) {
                int lv = i + 1;
                ring[i].setVisible(lv == sel[0]);                                   // red selection ring
                icon[i].setEffect(lv > unlockedLevel ? new ColorAdjust(0, -1, -0.45, 0) : null);   // locked = greyed out
                st[i].setText(lv < unlockedLevel ? "CLEARED" : (lv == unlockedLevel ? "UNLOCKED" : "LOCKED"));
            }
            int k = sel[0] - 1;
            iTitle.setText("Level " + sel[0] + " · " + names[k]);
            iGoal.setText("Goal: destroy " + goals[k] + " asteroids");
            iBoss.setText("Boss: " + bosses[k]);
        };
        HBox planets = new HBox(40);
        planets.setAlignment(Pos.CENTER);
        for (int i = 0; i < 3; i++) {
            final int lv = i + 1;
            ring[i] = new Circle(lv == 3 ? 58 : 72);
            ring[i].setFill(Color.TRANSPARENT);
            ring[i].setStroke(Color.web(Ui.RED));
            ring[i].setStrokeWidth(7);
            icon[i] = Sprites.planetIcon(lv);
            st[i] = Ui.lbl("", 14, "white", true);
            Label num = Ui.title("" + lv, 26);
            StackPane.setAlignment(num, Pos.TOP_LEFT);
            StackPane sp = new StackPane(ring[i], icon[i], num);
            sp.setCursor(Cursor.HAND);
            sp.setOnMouseClicked(e -> {
                if (lv <= unlockedLevel) { sel[0] = lv; selectedLevel = lv; refresh.run(); } else Ui.shake(sp);
            });
            VBox col = new VBox(8, sp, Ui.lbl(names[i].toUpperCase(), 20, "white", true), st[i]);
            col.setAlignment(Pos.CENTER);
            col.setTranslateY(i == 1 ? -36 : 0);
            planets.getChildren().add(col);
        }
        VBox info = Ui.dialog("LEVEL INFO", iTitle, iGoal, iBoss, Ui.lbl("Difficulty", 15, Ui.BLACK, true), difficultyRow(),
                Ui.btn("START LEVEL", Ui.RED, "white", 340, 54, () -> toGame(sel[0], Main.difficulty)));
        refresh.run();
        HBox center = new HBox(60, planets, info);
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
            "Every finished word earns 10 points per letter, so longer words are worth more. A wrong key loses 5 points. When a round ends your score is saved, and the best scores appear on the High Scores screen.",
            "If an asteroid reaches the planet, the shield takes damage. The bar at the bottom of the screen turns from green to yellow to red as the shield drops. Lose it all and the level is over.",
            "Destroy enough asteroids to clear a level and unlock the next planet. Each level has harder words and faster asteroids, and the speed keeps rising as you play. Pick Normal, Medium or Hardcore before you start.",
            "New here? Press Create Account on the login screen, then log in with your username and password. Your progress and statistics are saved to your account.",
            "Press 1 to slow the asteroids for a few seconds, or 2 to destroy every asteroid on screen. Active power-ups show up in the status bar at the bottom."};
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
        Button tryIt = Ui.btn("TRY IT!", Ui.RED, "white", 220, 56, () -> toGame(1, 0));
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

    // ---------- high scores (username + score) ----------
    static Parent scores() {
        String[][] rows = {{"Sahaib", "12480"}, {"Mayar", "11900"}, {"Rayan", "10310"}, {"Ettore", "9870"}, {"Lance", "9120"},
                {Main.user, "7640"}};
        String[] badge = {Ui.YELLOW, "#D0D0D0", "#E09A5B"};
        VBox list = new VBox(10);
        list.setMaxWidth(700);
        for (int i = 0; i < rows.length; i++) {
            boolean me = i == rows.length - 1;
            Circle cc = new Circle(20, Color.web(i < 3 ? badge[i] : "white"));
            cc.setStroke(Color.web(Ui.BLACK));
            cc.setStrokeWidth(3);
            StackPane rk = new StackPane(cc, Ui.lbl("" + (i + 1), 18, Ui.BLACK, true));
            Label nm = Ui.lbl(rows[i][0] + (me ? " (you)" : ""), 22, Ui.BLACK, true);
            nm.setMaxWidth(Double.MAX_VALUE);
            HBox.setHgrow(nm, Priority.ALWAYS);
            Label sc = Ui.lbl(String.format("%,d", Integer.parseInt(rows[i][1])), 22, Ui.BLACK, true);
            HBox row = new HBox(18, rk, nm, sc);
            row.setAlignment(Pos.CENTER_LEFT);
            row.setPadding(new Insets(8, 18, 8, 18));
            row.setStyle("-fx-background-color:" + (me ? Ui.YELLOW : "white") + ";-fx-border-color:" + Ui.BLACK + ";-fx-border-width:3;");
            list.getChildren().add(row);
        }
        return wrap(Ui.art(Ui.RED, false), top("HIGH SCORES", Screens::toMenu), list, "Esc: back");
    }

    // ---------- parent / teacher ----------
    static Parent parentLogin() {
        PasswordField pw = Ui.pass("Parent / teacher password");
        Label err = Ui.lbl("", 14, Ui.RED, true);
        Runnable go = () -> {
            if (Main.checkParent(pw.getText())) toParentControls();
            else { err.setText("Wrong password. Try again."); Ui.shake(pw); pw.clear(); }
        };
        pw.setOnAction(e -> go.run());
        VBox card = Ui.dialog("PARENT / TEACHER ACCESS",
                Ui.lbl("Enter the parent password to continue.", 15, "#555555", false), pw, err,
                Ui.btn("ENTER", Ui.RED, "white", 360, 48, go));
        card.setPrefWidth(430);
        return wrap(Ui.art(Ui.RED, true), top("PARENT / TEACHER", Screens::toMenu), card,
                "Enter: confirm   Esc: back   (demo password: parent)");
    }

    static Parent parentControls() {
        TableView<String[]> t = new TableView<>(FXCollections.observableArrayList(
                new String[]{"mayar", "Level 2 of 3", "5,200"},
                new String[]{"rayan", "Level 1 of 3", "2,300"},
                new String[]{"ettore", "Level 1 of 3", "900"},
                new String[]{"lance", "Level 1 of 3", "600"}));
        String[] cols = {"Username", "Progress", "Score"};
        for (int i = 0; i < cols.length; i++) {
            final int k = i;
            TableColumn<String[], String> col = new TableColumn<>(cols[i]);
            col.setCellValueFactory(d -> new ReadOnlyStringWrapper(d.getValue()[k]));
            col.setPrefWidth(180);
            t.getColumns().add(col);
        }
        t.setPrefWidth(560);
        t.setMaxHeight(420);
        Ui.glowOnFocus(t);
        Label msg = Ui.lbl("", 14, Ui.RED, true);
        msg.setWrapText(true);
        msg.setMaxWidth(300);
        BiConsumer<String, String> onSelected = (what, done) -> {
            String[] row = t.getSelectionModel().getSelectedItem();
            if (row == null) { msg.setText("Select a player in the table first."); return; }
            msg.setText("");
            confirm(what + " for " + row[0] + "?", () -> msg.setText(done + " (" + row[0] + ").  TODO: write to JSON"));
        };
        VBox side = new VBox(14,
                Ui.btn("CREATE ACCOUNT", Ui.YELLOW, Ui.BLACK, 300, 46, Screens::createAccount),
                Ui.btn("RESET PASSWORD", Ui.BLACK, "white", 300, 46, () -> onSelected.accept("Reset the password", "Password reset")),
                Ui.btn("RESET TYPING STATS", Ui.BLACK, "white", 300, 46, () -> onSelected.accept("Reset typing statistics", "Statistics reset")),
                msg);
        Button resetScores = Ui.btn("RESET HIGH SCORES", Ui.RED, "white", 240, 42,
                () -> confirm("Reset the high scores to their defaults?", () -> msg.setText("High scores reset.  TODO: write to JSON")));
        Region sp = new Region();
        HBox.setHgrow(sp, Priority.ALWAYS);
        HBox topRow = new HBox(20, Ui.btn("< BACK", "white", Ui.BLACK, 130, 42, Screens::toMenu),
                Ui.title("PARENT / TEACHER", 36), sp, resetScores);
        topRow.setAlignment(Pos.CENTER_LEFT);
        HBox center = new HBox(30, t, side);
        center.setAlignment(Pos.CENTER);
        center.setPadding(new Insets(10, 30, 10, 130));
        return wrap(Ui.art(Ui.RED, true), topRow, center, "Tab: move   Enter: select   Esc: back");
    }

    // ---------- used by GameScreen ----------
    static void clearedLevel(int level) { unlockedLevel = Math.max(unlockedLevel, Math.min(3, level + 1)); }

    static void delay(double seconds, Runnable r) {
        PauseTransition p = new PauseTransition(Duration.seconds(seconds));
        p.setOnFinished(e -> r.run());
        p.play();
    }
}
