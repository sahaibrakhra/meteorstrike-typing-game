package typing;

import javafx.animation.PauseTransition;
import javafx.application.Platform;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Cursor;
import javafx.scene.Node;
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
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.util.Duration;

/** Every non-gameplay screen plus the shared popups. All data here is mock data: wire it to your JSON files. */
final class Screens {
    static int unlockedLevel = 2;   // highest unlocked level (1..3); persist in progress.json later

    private Screens() {}

    // ---------- navigation ----------
    static void toLogin()          { Main.show(login(), null); }
    static void toMenu()           { Main.show(menu(), Screens::toLogin); }
    static void toPlayer()         { Main.show(player(), Screens::toMenu); }
    static void toLevels()         { Main.show(levels(), Screens::toPlayer); }
    static void toTutorial()       { Main.show(tutorial(), Screens::toMenu); }
    static void toScores()         { Main.show(scores(), Screens::toMenu); }
    static void toParentLogin()    { Main.show(parentLogin(), Screens::toMenu); }
    static void toParentControls() { Main.show(parentControls(), Screens::toMenu); }

    static void toGame(int level, boolean hardcore) {
        GameScreen g = new GameScreen(level, hardcore);
        Main.show(g.view(), g::pause);          // Esc pauses during play
        Main.typed = g::onKey;
        Main.onLeave = g::stop;
        g.start();
    }

    // ---------- layout helpers ----------
    private static HBox top(String title, Runnable back, String color) {
        HBox h = new HBox(16, Ui.btn("< BACK", "white", Ui.BLACK, 110, 36, back), Ui.title(title, 32, color));
        h.setAlignment(Pos.CENTER_LEFT);
        return h;
    }

    private static Parent wrap(Node bg, Node top, Node center, String hint) {
        BorderPane bp = new BorderPane();
        bp.setTop(top);
        bp.setCenter(center);
        bp.setBottom(Ui.footer(hint));
        BorderPane.setMargin(top, new Insets(12, 16, 0, 16));
        BorderPane.setAlignment(center, Pos.CENTER);
        return new StackPane(bg, bp);
    }

    // ---------- 1. login ----------
    static Parent login() {
        TextField u = Ui.field("Username");
        PasswordField p = Ui.pass("Password");
        Label err = Ui.lbl("", 13, Ui.RED, true);
        VBox[] cardRef = new VBox[1];
        Runnable submit = () -> {
            if (Main.authenticate(u.getText(), p.getText())) {
                Main.user = u.getText();
                toMenu();
            } else {
                err.setText("Incorrect username or password");
                Ui.shake(cardRef[0]);
            }
        };
        u.setOnAction(e -> p.requestFocus());
        p.setOnAction(e -> submit.run());

        Button create = Ui.btn("Create account", "white", Ui.BLACK, 150, 32, Screens::createAccount);
        VBox card = Ui.panel(Ui.lbl("CREW ID", 22, Ui.BLACK, true), u, p, err,
                Ui.btn("LOG IN", Ui.RED, "white", 270, 44, submit), create);
        card.setRotate(-2);
        cardRef[0] = card;

        VBox left = new VBox(22, Ui.title(Main.TITLE, 46, "white"), card);
        left.setAlignment(Pos.CENTER_LEFT);
        left.setPadding(new Insets(0, 0, 0, 60));
        HBox row = new HBox(70, left, Ui.placeholder("Mascot (astronaut)", 220, 300));
        row.setAlignment(Pos.CENTER_LEFT);
        row.setPadding(new Insets(0, 0, 0, 20));

        BorderPane bp = new BorderPane();
        bp.setCenter(row);
        bp.setBottom(Ui.footer("Tab: next field   Enter: log in   (demo: any username, password of 4+ characters)"));
        return new StackPane(Ui.backdrop(Ui.RED), bp);
    }

    static void createAccount() {
        TextField u = Ui.field("Username");
        PasswordField p = Ui.pass("Password");
        PasswordField p2 = Ui.pass("Confirm password");
        CheckBox cb = new CheckBox("Enable parental controls");
        cb.setStyle("-fx-font-weight:bold;");
        PasswordField pp = Ui.pass("Parent password");
        pp.visibleProperty().bind(cb.selectedProperty());
        pp.managedProperty().bind(cb.selectedProperty());
        Label err = Ui.lbl("", 12, Ui.RED, true);
        err.setWrapText(true);
        err.setMaxWidth(300);
        Button ok = Ui.btn("CREATE", Ui.RED, "white", 140, 42, () -> {
            if (u.getText().isBlank() || p.getText().length() < 4) {
                err.setText("Pick a username and a password (4+ characters)."); return;
            }
            if (!p.getText().equals(p2.getText())) { err.setText("Passwords don't match."); return; }
            if (cb.isSelected() && pp.getText().length() < 4) {
                err.setText("Set a parent password (4+ characters)."); return;
            }
            // TODO: write the account to your JSON file; if a parent account exists, ask for its password first
            Main.closeOverlay();
        });
        Button cancel = Ui.btn("CANCEL", Ui.YELLOW, Ui.BLACK, 140, 42, Main::closeOverlay);
        VBox box = Ui.panel(Ui.title("NEW ACCOUNT", 26, Ui.BLACK), u, p, p2, cb, pp, err, new HBox(14, ok, cancel));
        box.setPrefWidth(340);
        Main.overlay(box, null, true);
    }

    // ---------- 2. main menu ----------
    static Parent menu() {
        VBox left = new VBox(24, Ui.title(Main.TITLE, 46, "white"), Ui.placeholder("Mascot / planet scene", 260, 220));
        left.setAlignment(Pos.CENTER_LEFT);
        left.setPadding(new Insets(0, 0, 0, 40));

        Button[] bs = {
            Ui.btn("PLAY", Ui.RED, "white", 300, 62, Screens::toPlayer),
            Ui.btn("HOW TO PLAY", Ui.YELLOW, Ui.BLACK, 300, 46, Screens::toTutorial),
            Ui.btn("HIGH SCORES", Ui.CYAN, Ui.BLACK, 300, 46, Screens::toScores),
            Ui.btn("PARENT / TEACHER", Ui.GRAY, Ui.BLACK, 300, 40, Screens::toParentLogin),
            Ui.btn("EXIT", "white", Ui.BLACK, 300, 40, Screens::exitDialog),
            Ui.btn("BACK TO LOGIN", "white", Ui.BLACK, 300, 40, Screens::toLogin)
        };
        VBox btns = new VBox(11);
        btns.setAlignment(Pos.CENTER_LEFT);
        for (int i = 0; i < bs.length; i++) {      // staggered diagonal
            bs[i].setTranslateX(i * 12);
            btns.getChildren().add(bs[i]);
        }
        Region sp = new Region();
        HBox.setHgrow(sp, Priority.ALWAYS);
        HBox row = new HBox(left, sp, btns);
        row.setAlignment(Pos.CENTER_LEFT);
        row.setPadding(new Insets(0, 60, 0, 0));

        Label credits = Ui.lbl("Group 1 · Fall 2026\nSahaib · Mayar · Rayan · Ettore · Lance\n"
                + "Made for CS2212 at Western University", 12, Ui.BLACK, true);
        credits.setPadding(new Insets(6, 14, 6, 14));
        credits.setMaxWidth(Double.MAX_VALUE);
        credits.setStyle(credits.getStyle() + "-fx-background-color:" + Ui.PAPER + ";-fx-border-color:" + Ui.BLACK + ";-fx-border-width:3 0 0 0;");

        BorderPane bp = new BorderPane();
        bp.setCenter(row);
        bp.setBottom(new VBox(credits, Ui.footer("Tab: move   Enter: select   Esc: back to login")));
        return new StackPane(Ui.backdrop(Ui.RED), bp);
    }

    static void exitDialog() {
        VBox box = Ui.panel(Ui.title("LEAVE THE GAME?", 26, Ui.BLACK),
                Ui.lbl("Save your progress before exiting?", 14, Ui.BLACK, false),
                Ui.btn("SAVE & EXIT", Ui.RED, "white", 260, 40, () -> { /* TODO save */ Platform.exit(); }),
                Ui.btn("EXIT WITHOUT SAVING", Ui.YELLOW, Ui.BLACK, 260, 40, Platform::exit),
                Ui.btn("CANCEL", "white", Ui.BLACK, 260, 36, Main::closeOverlay));
        Main.overlay(box, null, true);
    }

    /** Reusable Yes / No popup. */
    static void confirm(String text, Runnable yes) {
        Label l = Ui.lbl(text, 16, Ui.BLACK, true);
        l.setWrapText(true);
        l.setMaxWidth(320);
        HBox row = new HBox(14,
                Ui.btn("YES", Ui.RED, "white", 120, 42, () -> { Main.closeOverlay(); yes.run(); }),
                Ui.btn("NO", Ui.YELLOW, Ui.BLACK, 120, 42, Main::closeOverlay));
        Main.overlay(Ui.panel(l, row), null, true);
    }

    // ---------- 3. player screen (stats + start / select level / logout) ----------
    static Parent player() {
        String[] names = {"Total points", "Best WPM", "Average WPM", "Accuracy", "Errors", "Words typed",
                "Time played", "Bosses defeated", "Boosters used"};
        String[][] vals = {
            {"1,240", "24", "19", "92%", "11", "58", "0h 08m", "0", "1"},         // this session (mock)
            {"12,480", "31", "19", "91%", "143", "612", "2h 14m", "1", "7"}};     // lifetime (mock)
        Label[] v = new Label[names.length];
        javafx.scene.layout.GridPane g = new javafx.scene.layout.GridPane();
        g.setHgap(14);
        g.setVgap(12);
        for (int i = 0; i < names.length; i++) {
            v[i] = Ui.lbl("", 22, Ui.BLACK, true);
            VBox cell = Ui.panel(Ui.lbl(names[i], 12, "#555555", false), v[i]);
            cell.setMinWidth(150);
            g.add(cell, i % 3, i / 3);
        }
        ToggleGroup tg = new ToggleGroup();
        ToggleButton s = Ui.toggle("Session", tg), l = Ui.toggle("Lifetime", tg);
        Runnable fill = () -> {
            int k = l.isSelected() ? 1 : 0;
            for (int i = 0; i < v.length; i++) v[i].setText(vals[k][i]);
        };
        tg.selectedToggleProperty().addListener((o, a, b) -> fill.run());
        s.setSelected(true);
        fill.run();

        VBox stats = new VBox(14, new HBox(8, s, l), g);
        VBox actions = new VBox(14,
                Ui.btn("START NEW GAME", Ui.RED, "white", 260, 56, () -> toGame(1, false)),
                Ui.btn("SELECT LEVEL", Ui.YELLOW, Ui.BLACK, 260, 46, Screens::toLevels),
                Ui.btn("LOGOUT", "white", Ui.BLACK, 260, 40, Screens::toLogin));
        actions.setAlignment(Pos.CENTER);
        HBox center = new HBox(40, stats, actions);
        center.setAlignment(Pos.CENTER);
        return wrap(Ui.backdrop(Ui.YELLOW), top("PLAYER · " + Main.user.toUpperCase(), Screens::toMenu, "white"),
                center, "Tab: move   Enter: select   Esc: back");
    }

    // ---------- 4. level select ----------
    static Parent levels() {
        String[] names = {"Moon", "Mars", "Saturn"};
        String[] bosses = {"Moon Golem", "Mars Titan", "Ring Warden"};
        int[] goals = {20, 25, 30};
        int[] sel = {Math.min(unlockedLevel, 3)};
        Circle[] c = new Circle[3];
        Label[] st = new Label[3];
        Label iTitle = Ui.lbl("", 22, Ui.BLACK, true);
        Label iGoal = Ui.lbl("", 14, Ui.BLACK, false);
        Label iBoss = Ui.lbl("", 14, Ui.BLACK, false);

        Runnable refresh = () -> {
            for (int i = 0; i < 3; i++) {
                int lv = i + 1;
                String fill = lv < unlockedLevel ? Ui.CYAN : (lv == unlockedLevel ? Ui.YELLOW : Ui.GRAY);
                c[i].setFill(Color.web(fill));
                c[i].setStroke(Color.web(lv == sel[0] ? Ui.RED : Ui.BLACK));
                c[i].setStrokeWidth(lv == sel[0] ? 8 : 3);
                st[i].setText(lv < unlockedLevel ? "CLEARED" : (lv == unlockedLevel ? "UNLOCKED" : "LOCKED"));
            }
            int k = sel[0] - 1;
            iTitle.setText("Level " + sel[0] + " · " + names[k]);
            iGoal.setText("Goal: destroy " + goals[k] + " asteroids");
            iBoss.setText("Boss: " + bosses[k]);
        };

        HBox planets = new HBox(36);
        planets.setAlignment(Pos.CENTER);
        for (int i = 0; i < 3; i++) {
            final int lv = i + 1;
            c[i] = new Circle(50);
            st[i] = Ui.lbl("", 12, Ui.BLACK, true);
            StackPane sp = new StackPane(c[i], Ui.title("" + lv, 34, Ui.BLACK));
            sp.setCursor(Cursor.HAND);
            sp.setOnMouseClicked(e -> {
                if (lv <= unlockedLevel) { sel[0] = lv; refresh.run(); } else Ui.shake(sp);
            });
            VBox col = new VBox(6, sp, Ui.lbl(names[i], 16, Ui.BLACK, true), st[i]);
            col.setAlignment(Pos.CENTER);
            col.setTranslateY(i == 1 ? -30 : 0);
            planets.getChildren().add(col);
        }

        ToggleGroup tg = new ToggleGroup();
        ToggleButton normal = Ui.toggle("Normal", tg), hard = Ui.toggle("Hardcore", tg);
        normal.setSelected(true);
        VBox info = Ui.panel(iTitle, iGoal, iBoss, new HBox(6, normal, hard),
                Ui.btn("START LEVEL", Ui.RED, "white", 220, 50, () -> toGame(sel[0], hard.isSelected())));
        info.setMinWidth(260);
        refresh.run();

        HBox center = new HBox(50, planets, info);
        center.setAlignment(Pos.CENTER);
        return wrap(Ui.backdrop(Ui.CYAN), top("CHOOSE A PLANET", Screens::toPlayer, "white"), center,
                "Click a planet   Tab / Enter: start   Esc: back");
    }

    // ---------- 5. tutorial ----------
    static Parent tutorial() {
        String[] heads = {"1 · ASTEROID INCOMING", "2 · TYPE IT", "3 · PROTECT THE PLANET", "4 · POWER UP"};
        String[] caps = {
            "An asteroid falls toward the planet with a word on it.",
            "Type the word. Each letter lights up as you go, and the asteroid explodes when you finish it.",
            "Miss one and the planet loses a shield bar. Lose them all and the level is over.",
            "Press 1 to slow time or 2 to blow up every asteroid. Clear enough asteroids and beat the boss to unlock the next planet."};
        int[] step = {0};
        Label head = Ui.title(heads[0], 30, Ui.BLACK);
        Label cap = Ui.lbl(caps[0], 17, Ui.BLACK, true);
        cap.setWrapText(true);
        cap.setMaxWidth(520);
        Label count = Ui.lbl("Step 1 of 4", 13, "#555555", false);
        Runnable upd = () -> {
            head.setText(heads[step[0]]);
            cap.setText(caps[step[0]]);
            count.setText("Step " + (step[0] + 1) + " of 4");
        };
        Button prev = Ui.btn("< PREV", "white", Ui.BLACK, 110, 38, () -> { if (step[0] > 0) { step[0]--; upd.run(); } });
        Button next = Ui.btn("NEXT >", "white", Ui.BLACK, 110, 38, () -> { if (step[0] < 3) { step[0]++; upd.run(); } });
        Button tryIt = Ui.btn("TRY IT!", Ui.RED, "white", 200, 52, () -> toGame(1, false));
        HBox nav = new HBox(20, prev, tryIt, next);
        nav.setAlignment(Pos.CENTER);
        VBox center = new VBox(16, head, Ui.placeholder("Mini animation for the current step", 520, 200), cap, count, nav);
        center.setAlignment(Pos.CENTER);
        return wrap(Ui.backdrop(Ui.YELLOW), top("HOW TO PLAY", Screens::toMenu, "white"), center,
                "Tab: move   Enter: select   Esc: back");
    }

    // ---------- 6. high scores (username + score) ----------
    static Parent scores() {
        String[][] rows = {{"Riko", "12480"}, {"Sam", "11900"}, {"Jax", "10310"}, {"Noa", "9870"}, {"Lee", "9120"},
                {Main.user, "7640"}};
        String[] badge = {Ui.YELLOW, "#D0D0D0", "#E09A5B"};
        VBox list = new VBox(8);
        list.setMaxWidth(560);
        for (int i = 0; i < rows.length; i++) {
            boolean me = i == rows.length - 1;
            Circle cc = new Circle(16, Color.web(i < 3 ? badge[i] : "white"));
            cc.setStroke(Color.web(Ui.BLACK));
            cc.setStrokeWidth(2.5);
            StackPane rk = new StackPane(cc, Ui.lbl("" + (i + 1), 15, Ui.BLACK, true));
            Label nm = Ui.lbl(rows[i][0] + (me ? " (you)" : ""), 18, Ui.BLACK, true);
            nm.setMaxWidth(Double.MAX_VALUE);
            HBox.setHgrow(nm, Priority.ALWAYS);
            Label sc = Ui.lbl(String.format("%,d", Integer.parseInt(rows[i][1])), 18, Ui.BLACK, true);
            HBox row = new HBox(14, rk, nm, sc);
            row.setAlignment(Pos.CENTER_LEFT);
            row.setPadding(new Insets(6, 14, 6, 14));
            row.setStyle("-fx-background-color:" + (me ? Ui.YELLOW : "white") + ";-fx-border-color:" + Ui.BLACK + ";-fx-border-width:3;");
            list.getChildren().add(row);
        }
        return wrap(Ui.backdrop(Ui.RED), top("HIGH SCORES", Screens::toMenu, "white"), list, "Esc: back");
    }

    // ---------- 7. parent / teacher ----------
    static Parent parentLogin() {
        PasswordField pw = Ui.pass("Parent / teacher password");
        Label err = Ui.lbl("", 13, Ui.RED, true);
        Runnable go = () -> {
            if (Main.checkParent(pw.getText())) toParentControls();
            else { err.setText("Wrong password. Try again."); Ui.shake(pw); pw.clear(); }
        };
        pw.setOnAction(e -> go.run());
        VBox card = Ui.panel(Ui.lbl("Parent / teacher area", 22, Ui.BLACK, true),
                Ui.lbl("Enter the parent password to continue.", 13, "#555555", false), pw, err,
                Ui.btn("ENTER", Ui.BLACK, Ui.YELLOW, 260, 42, go));
        card.setMinWidth(320);
        Pane0 bg = new Pane0();
        return wrap(bg, top("PARENT / TEACHER", Screens::toMenu, Ui.BLACK), card,
                "Enter: confirm   Esc: back   (demo password: parent)");
    }

    /** Calm plain background for the adult area. */
    private static final class Pane0 extends javafx.scene.layout.Pane {
        Pane0() { setStyle("-fx-background-color:white;"); }
    }

    static Parent parentControls() {
        TableView<String[]> t = new TableView<>(FXCollections.observableArrayList(
                new String[]{"mika", "Level 2 of 3", "5,200"},
                new String[]{"jax", "Level 1 of 3", "2,300"},
                new String[]{"riko", "Level 1 of 3", "900"}));
        String[] cols = {"Username", "Progress", "Score"};
        for (int i = 0; i < cols.length; i++) {
            final int k = i;
            TableColumn<String[], String> col = new TableColumn<>(cols[i]);
            col.setCellValueFactory(d -> new ReadOnlyStringWrapper(d.getValue()[k]));
            col.setPrefWidth(150);
            t.getColumns().add(col);
        }
        t.setPrefWidth(470);
        Label msg = Ui.lbl("", 13, Ui.RED, true);

        // runs an action on the selected account after a Yes / No confirmation
        java.util.function.BiConsumer<String, String> onSelected = (what, done) -> {
            String[] row = t.getSelectionModel().getSelectedItem();
            if (row == null) { msg.setText("Select a player in the table first."); return; }
            msg.setText("");
            confirm(what + " for " + row[0] + "?", () -> msg.setText(done + " (" + row[0] + ")  TODO: write to JSON"));
        };
        VBox side = new VBox(12,
                Ui.btn("CREATE ACCOUNT", Ui.YELLOW, Ui.BLACK, 240, 42, Screens::createAccount),
                Ui.btn("RESET PASSWORD", "white", Ui.BLACK, 240, 42, () -> onSelected.accept("Reset the password", "Password reset")),
                Ui.btn("RESET TYPING STATS", "white", Ui.BLACK, 240, 42, () -> onSelected.accept("Reset typing statistics", "Statistics reset")),
                msg);
        Button resetScores = Ui.btn("RESET HIGH SCORES", Ui.RED, "white", 200, 36,
                () -> confirm("Reset the high scores to their defaults?", () -> msg.setText("High scores reset.  TODO: write to JSON")));
        Region sp = new Region();
        HBox.setHgrow(sp, Priority.ALWAYS);
        HBox topRow = new HBox(16, Ui.btn("< BACK", "white", Ui.BLACK, 110, 36, Screens::toMenu),
                Ui.title("PARENT / TEACHER", 32, Ui.BLACK), sp, resetScores);
        topRow.setAlignment(Pos.CENTER_LEFT);
        HBox center = new HBox(24, t, side);
        center.setAlignment(Pos.CENTER);
        center.setPadding(new Insets(10, 20, 10, 20));
        return wrap(new Pane0(), topRow, center, "Tab: move   Enter: select   Esc: back");
    }

    // used by GameScreen's level-complete popup
    static void clearedLevel(int level) { unlockedLevel = Math.max(unlockedLevel, Math.min(3, level + 1)); }

    static void delay(double seconds, Runnable r) {
        PauseTransition p = new PauseTransition(Duration.seconds(seconds));
        p.setOnFinished(e -> r.run());
        p.play();
    }
}
