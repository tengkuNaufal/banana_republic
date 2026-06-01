package org.banana_republic.gui.controller;

import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Cursor;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Rectangle;
import javafx.stage.FileChooser;
import javafx.stage.FileChooser;
import javafx.util.Duration;

import org.banana_republic.gui.board.BoardCanvas;
import org.banana_republic.gui.board.BuildMode;
import org.banana_republic.gui.bridge.GUIBridge;
import org.banana_republic.gui.dto.*;
import org.banana_republic.gui.scene.SceneManager;

import java.io.File;
import java.io.File;
import java.util.*;

public class GameController {

    private static final int W = 1100;
    private static final int H = 700;
    private static final double SNAP_PATH         = 18.0;
    private static final double SNAP_INTERSECTION = 16.0;
    private static final int    TIMER_WARN_SEC    = 20;

    private final GUIBridge  bridge;
    private final BorderPane root;

    // ── Board ────────────────────────────────────────────────────────────
    private BoardCanvas boardCanvas;
    private StackPane   boardArea;

    // ── Interaction state ────────────────────────────────────────────────
    private BuildMode    currentMode  = BuildMode.NONE;
    private Set<Integer> validIndices = Collections.emptySet();
    private Integer      hoveredIndex = null;

    // ── Live-updatable field references ──────────────────────────────────
    // Right panel
    private VBox              playerCardsBox;
    private VBox              logEntryBox;

    // Bottom bar — resource counts (keyed by resource type string)
    private final Map<String, Label> resourceCountLabels = new LinkedHashMap<>();

    // Bottom bar — action area
    private Label  timerValLabel;
    private HBox   rollDiceArea;   // shown during ROLL_DICE phase
    private HBox   tradeBuildArea; // shown during TRADE_BUILD phase
    private Label  btnPipe;
    private Label  btnPost;
    private Label  btnLab;

    // ── Timer Timeline — berjalan di JavaFX thread, polling bridge ───────
    private Timeline timerTimeline;

    // ── Dice stepper values (1–6 each) ────────────────────────────────────
    // Dipakai manual roll — disimpan sebagai field agar bisa dibaca saat ROLL ditekan
    private int dieVal1 = 1;
    private int dieVal2 = 1;
    private Label dieDisplay1;
    private Label dieDisplay2;

    // ── Asset cache ──────────────────────────────────────────────────────
    private final Map<String, Image> cardImages = new HashMap<>();

    // ── State cache ──────────────────────────────────────────────────────
    private GameStateDTO cachedState;

    public GameController(GUIBridge bridge) {
        this.bridge = bridge;
        root = new BorderPane();
        root.setPrefSize(W, H);
        root.getStyleClass().add("gm-root");
        root.getStylesheets().addAll(
            getClass().getResource("/css/theme.css").toExternalForm(),
            getClass().getResource("/css/game.css").toExternalForm()
        );
        loadCardImages();
        build();
        startTimerTimeline();
    }

    public BorderPane getRoot() { return root; }

    // ── Initial build ────────────────────────────────────────────────────

    private void build() {
        cachedState = bridge.getGameState();
        root.setCenter(buildBoardArea(cachedState));
        root.setRight(buildRightPanel(cachedState));
        root.setBottom(buildBottomBar(cachedState));
    }

    // ── State refresh — called after any action that changes game state ──

    // Updates all dynamic parts of the UI without rebuilding the whole layout.
    private void refreshUI() {
        cachedState = bridge.getGameState();
        refreshPlayerCards(cachedState);
        refreshLogbook(cachedState);
        refreshResourceBar(cachedState.activePlayer());
        refreshPhaseArea(bridge.getTurnPhase());
        boardCanvas.redraw(cachedState, currentMode, validIndices, hoveredIndex);
    }

    private void refreshAfterDialogAction() {
        exitBuildMode();
        refreshUI();
        showPhaseDialogIfNeeded();
    }

    private void showPhaseDialogIfNeeded() {
        String phase = bridge.getTurnPhase();
        if ("DISCARD".equals(phase)) {
            SceneManager.getInstance().showDiscardCardDialog(this::refreshAfterDialogAction);
        } else if ("ROBBER_MOVE".equals(phase)) {
            SceneManager.getInstance().showStealCardDialog(this::refreshAfterDialogAction);
        }
    }

    // ── Board area ────────────────────────────────────────────────────────

    private StackPane buildBoardArea(GameStateDTO state) {
        boardCanvas = new BoardCanvas();
        boardCanvas.redraw(state, BuildMode.NONE, Collections.emptySet(), null);

        boardArea = new StackPane(boardCanvas);
        boardArea.setAlignment(Pos.CENTER);
        boardArea.getStyleClass().add("gm-board-area");
        boardArea.setPrefSize(W - 270, H - 90);

        boardArea.setOnMouseMoved(this::handleMouseMove);
        boardArea.setOnMouseClicked(this::handleMouseClick);
        boardArea.setOnMouseExited(e -> {
            if (currentMode != BuildMode.NONE) {
                hoveredIndex = null;
                boardCanvas.redraw(cachedState, currentMode, validIndices, hoveredIndex);
            }
            boardArea.setCursor(Cursor.DEFAULT);
        });

        return boardArea;
    }

    // ── Mouse handling ────────────────────────────────────────────────────

    private void handleMouseMove(MouseEvent e) {
        if (currentMode == BuildMode.NONE || cachedState == null) return;

        // Canvas is centered inside boardArea — compute offset to get canvas-local coords
        double offsetX = (boardArea.getWidth()  - BoardCanvas.canvasWidth())  / 2.0;
        double offsetY = (boardArea.getHeight() - BoardCanvas.canvasHeight()) / 2.0;
        double mx = e.getX() - offsetX;
        double my = e.getY() - offsetY;

        Integer newHovered = currentMode == BuildMode.PIPE
            ? findNearestPath(mx, my)
            : findNearestIntersection(mx, my);

        if (!Objects.equals(newHovered, hoveredIndex)) {
            hoveredIndex = newHovered;
            boardArea.setCursor(hoveredIndex != null ? Cursor.HAND : Cursor.DEFAULT);
            boardCanvas.redraw(cachedState, currentMode, validIndices, hoveredIndex);
        }
    }

    private void handleMouseClick(MouseEvent e) {
        if (currentMode == BuildMode.NONE || hoveredIndex == null) return;
        int idx = hoveredIndex;
        switch (currentMode) {
            case PIPE      -> bridge.buildPipe(idx);
            case WATCHPOST -> bridge.buildWatchPost(idx);
            case LAB       -> bridge.buildLab(idx);
            default        -> { return; }
        }
        exitBuildMode();
        refreshUI();
    }

    private Integer findNearestPath(double mx, double my) {
        double bestDist = SNAP_PATH;
        Integer bestIdx = null;
        for (PathRenderDTO p : cachedState.paths()) {
            if (!validIndices.contains(p.index())) continue;
            double dist = Math.hypot(mx - (p.x1()+p.x2())/2.0, my - (p.y1()+p.y2())/2.0);
            if (dist < bestDist) { bestDist = dist; bestIdx = p.index(); }
        }
        return bestIdx;
    }

    private Integer findNearestIntersection(double mx, double my) {
        double bestDist = SNAP_INTERSECTION;
        Integer bestIdx = null;
        for (IntersectionRenderDTO i : cachedState.intersections()) {
            if (!validIndices.contains(i.index())) continue;
            double dist = Math.hypot(mx - i.px(), my - i.py());
            if (dist < bestDist) { bestDist = dist; bestIdx = i.index(); }
        }
        return bestIdx;
    }

    // ── Build mode ────────────────────────────────────────────────────────

    private void enterOrToggleBuildMode(BuildMode mode) {
        if (currentMode == mode) { exitBuildMode(); return; }
        currentMode  = mode;
        validIndices = switch (mode) {
            case PIPE      -> bridge.getValidPipePaths();
            case WATCHPOST -> bridge.getValidWatchPostIntersections();
            case LAB       -> bridge.getValidLabIntersections();
            default        -> Collections.emptySet();
        };
        hoveredIndex = null;
        updateBuildButtonStyles();
        boardCanvas.redraw(cachedState, currentMode, validIndices, hoveredIndex);
    }

    private void exitBuildMode() {
        currentMode  = BuildMode.NONE;
        validIndices = Collections.emptySet();
        hoveredIndex = null;
        boardArea.setCursor(Cursor.DEFAULT);
        updateBuildButtonStyles();
        boardCanvas.redraw(cachedState, currentMode, validIndices, hoveredIndex);
    }

    // ── Right panel ───────────────────────────────────────────────────────

    private VBox buildRightPanel(GameStateDTO state) {
        VBox panel = new VBox(0);
        panel.setPrefWidth(270);
        panel.setMinWidth(270);
        panel.getStyleClass().add("gm-right-panel");

        Label teamLabel = new Label("NIMON TEAM");
        teamLabel.getStyleClass().add("gm-section-title");

        // Container whose children are replaced on refreshPlayerCards()
        playerCardsBox = new VBox(0);
        populatePlayerCards(state);

        panel.getChildren().addAll(teamLabel, playerCardsBox, buildLogbook(state));
        return panel;
    }

    private void refreshPlayerCards(GameStateDTO state) {
        populatePlayerCards(state);
    }

    private void populatePlayerCards(GameStateDTO state) {
        playerCardsBox.getChildren().clear();
        for (PlayerSummaryDTO player : state.players()) {
            playerCardsBox.getChildren().add(buildPlayerCard(player));
        }
    }

    private VBox buildPlayerCard(PlayerSummaryDTO player) {
        VBox card = new VBox(5);
        card.setPadding(new Insets(10, 14, 10, 14));
        card.getStyleClass().add(player.isActive() ? "gm-player-card-active" : "gm-player-card");
        // Active border uses player color — must stay inline (dynamic value)
        if (player.isActive()) {
            card.setStyle("-fx-border-color: " + player.color() + "; -fx-border-width: 0 0 0 3;");
        }

        HBox nameRow = new HBox(6);
        nameRow.setAlignment(Pos.CENTER_LEFT);
        Circle dot = new Circle(5);
        dot.setFill(Color.web(player.color()));
        Label name = new Label(player.name() + (player.isActive() ? " (You)" : ""));
        name.getStyleClass().add("gm-player-name");
        HBox.setHgrow(name, Priority.ALWAYS);
        Label vp = new Label(player.publicVictoryPoints() + " VP");
        vp.getStyleClass().add("gm-vp-badge");
        nameRow.getChildren().addAll(dot, name, vp);

        HBox stats = new HBox(12);
        stats.setAlignment(Pos.CENTER_LEFT);
        stats.getChildren().addAll(
            miniLabel("PIPE: " + player.pipeCount()),
            miniLabel("POST: " + player.watchPostCount()),
            miniLabel("LAB: "  + player.labCount())
        );

        HBox res = new HBox(10);
        res.setAlignment(Pos.CENTER_LEFT);
        res.getChildren().addAll(
            miniLabel("Res: " + player.resourceTotal()),
            miniLabel("Dev: " + player.devCardCount())
        );

        card.getChildren().addAll(nameRow, stats, res);
        return card;
    }

    private Label miniLabel(String text) {
        Label l = new Label(text);
        l.getStyleClass().add("gm-stat-label");
        return l;
    }

    // ── Logbook ───────────────────────────────────────────────────────────

    private VBox buildLogbook(GameStateDTO state) {
        VBox box = new VBox(0);
        VBox.setVgrow(box, Priority.ALWAYS);

        Label title = new Label("LOGBOOK");
        title.getStyleClass().add("gm-logbook-title");

        Rectangle sep = new Rectangle(270, 1);
        sep.setFill(Color.rgb(26, 41, 64));

        logEntryBox = new VBox(4);
        logEntryBox.setPadding(new Insets(8, 14, 8, 14));
        populateLogbook(state.logbook());

        ScrollPane scroll = new ScrollPane(logEntryBox);
        scroll.setFitToWidth(true);
        scroll.setStyle("-fx-background: transparent; -fx-background-color: transparent; -fx-border-color: transparent;");
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        VBox.setVgrow(scroll, Priority.ALWAYS);

        box.getChildren().addAll(title, sep, scroll);
        return box;
    }

    private void populateLogbook(List<String> entries) {
        logEntryBox.getChildren().clear();
        for (String entry : entries) {
            Label l = new Label("• " + entry);
            l.getStyleClass().add("gm-log-entry");
            l.setMaxWidth(242);
            logEntryBox.getChildren().add(l);
        }
    }

    private void refreshLogbook(GameStateDTO state) {
        populateLogbook(state.logbook());
    }

    // ── Bottom bar ────────────────────────────────────────────────────────

    private HBox buildBottomBar(GameStateDTO state) {
        HBox bar = new HBox(0);
        bar.setPrefHeight(90);
        bar.setMinHeight(90);
        bar.getStyleClass().add("gm-bottom-bar");
        bar.setAlignment(Pos.CENTER_LEFT);

        HBox resourceBar = buildResourceBar(state.activePlayer());
        HBox.setHgrow(resourceBar, Priority.ALWAYS);

        HBox actionArea = buildActionArea(state.activePlayer());
        bar.getChildren().addAll(resourceBar, actionArea);
        return bar;
    }

    // ── Resource bar ──────────────────────────────────────────────────────

    private HBox buildResourceBar(ActivePlayerDTO active) {
        HBox bar = new HBox(6);
        bar.setAlignment(Pos.CENTER_LEFT);
        bar.setPadding(new Insets(0, 0, 0, 16));

        String[] types  = {"WOOD", "BRICK", "WHEAT", "IRON", "BANANA"};
        String[] labels = {"WOOD", "BRICK", "WHEAT", "ORE",  "BANANA"};
        resourceCountLabels.clear();

        for (int i = 0; i < types.length; i++) {
            int count = active.resources().getOrDefault(types[i], 0);
            Label countLabel = new Label(String.valueOf(count));
            resourceCountLabels.put(types[i], countLabel);
            bar.getChildren().add(buildResourceCard(types[i], labels[i], count, countLabel));
        }
        return bar;
    }

    private StackPane buildResourceCard(String key, String displayLabel, int count, Label countLabel) {
        double cardW = 60, cardH = 80;
        StackPane stack = new StackPane();
        stack.setPrefSize(cardW, cardH);
        stack.setMaxSize(cardW, cardH);
        stack.getStyleClass().add("gm-resource-card");

        Image img = cardImages.get(key);
        if (img != null) {
            ImageView iv = new ImageView(img);
            iv.setFitWidth(cardW);
            iv.setFitHeight(cardH);
            iv.setPreserveRatio(false);
            Rectangle clip = new Rectangle(cardW, cardH);
            clip.setArcWidth(6); clip.setArcHeight(6);
            iv.setClip(clip);
            stack.getChildren().add(iv);
        }

        VBox overlay = new VBox(1);
        overlay.setAlignment(Pos.BOTTOM_CENTER);
        overlay.setPadding(new Insets(0, 0, 6, 0));
        overlay.getStyleClass().add("gm-resource-overlay");
        overlay.setMaxHeight(36);
        overlay.setMinHeight(36);
        StackPane.setAlignment(overlay, Pos.BOTTOM_CENTER);

        countLabel.getStyleClass().add("gm-resource-count");
        countLabel.setMaxWidth(cardW);
        countLabel.setAlignment(Pos.CENTER);

        Label nameL = new Label(displayLabel);
        nameL.getStyleClass().add("gm-resource-name");
        nameL.setMaxWidth(cardW);
        nameL.setAlignment(Pos.CENTER);

        overlay.getChildren().addAll(countLabel, nameL);
        stack.getChildren().add(overlay);
        return stack;
    }

    private void refreshResourceBar(ActivePlayerDTO active) {
        String[] types = {"WOOD", "BRICK", "WHEAT", "IRON", "BANANA"};
        for (String type : types) {
            Label lbl = resourceCountLabels.get(type);
            if (lbl != null) {
                lbl.setText(String.valueOf(active.resources().getOrDefault(type, 0)));
            }
        }
    }

    // ── Action area ───────────────────────────────────────────────────────

    private HBox buildActionArea(ActivePlayerDTO active) {
        HBox area = new HBox(10);
        area.setAlignment(Pos.CENTER_RIGHT);
        area.setPadding(new Insets(0, 20, 0, 0));

        // Timer
        VBox timerBox = buildTimerBox(active.timerSeconds());

        Rectangle sep = new Rectangle(1, 40);
        sep.setFill(Color.rgb(26, 41, 64));

        // Roll dice area — visible during ROLL_DICE phase
        rollDiceArea = buildRollDiceArea();

        // Trade/build area — visible during TRADE_BUILD phase
        tradeBuildArea = buildTradeBuildArea();

        // End Turn button
        Label btnEndTurn = new Label("END TURN");
        btnEndTurn.getStyleClass().add("gm-btn-end-turn");
        btnEndTurn.setOnMouseClicked(e -> {
            exitBuildMode();
            bridge.endTurn();
            // Fade out then switch to turn transition screen
            javafx.animation.FadeTransition ft =
                new javafx.animation.FadeTransition(javafx.util.Duration.millis(280), root);
            ft.setFromValue(1.0);
            ft.setToValue(0.0);
            ft.setOnFinished(ev -> SceneManager.getInstance().showTurnTransition());
            ft.play();
        });

        area.getChildren().addAll(rollDiceArea, tradeBuildArea, sep, timerBox, btnEndTurn);

        // Apply initial phase visibility
        refreshPhaseArea(bridge.getTurnPhase());
        return area;
    }

    // ── Roll dice area ────────────────────────────────────────────────────

    private HBox buildRollDiceArea() {
        // Layout:
        // [ROLL DICE label]
        // [stepper die1] [+] [stepper die2]   |   [ROLL btn]
        //                                          [RANDOM btn]
        HBox box = new HBox(16);
        box.setAlignment(Pos.CENTER);

        // ── Left: section label + steppers ──
        Label sectionLabel = new Label("ROLL DICE");
        sectionLabel.getStyleClass().add("gm-section-hint");

        dieVal1 = 1 + (int)(Math.random() * 6);
        dieVal2 = 1 + (int)(Math.random() * 6);

        HBox stepperRow = new HBox(10);
        stepperRow.setAlignment(Pos.CENTER);

        dieDisplay1 = new Label(String.valueOf(dieVal1));
        dieDisplay1.getStyleClass().add("gm-dice-value");
        dieDisplay2 = new Label(String.valueOf(dieVal2));
        dieDisplay2.getStyleClass().add("gm-dice-value");

        stepperRow.getChildren().addAll(
            buildStepper(1),
            dieDisplay1,
            buildStepperRight(1),
            dicePlusLabel(),
            buildStepper(2),
            dieDisplay2,
            buildStepperRight(2)
        );

        VBox leftGroup = new VBox(5);
        leftGroup.setAlignment(Pos.CENTER);
        leftGroup.getChildren().addAll(sectionLabel, stepperRow);

        // ── Thin separator ──
        javafx.scene.shape.Rectangle div = new javafx.scene.shape.Rectangle(1, 44);
        div.setFill(javafx.scene.paint.Color.rgb(26, 41, 64));

        // ── Right: ROLL + RANDOM stacked ──
        Label btnRoll = new Label("▶  ROLL");
        btnRoll.getStyleClass().add("gm-btn-roll");
        btnRoll.setOnMouseClicked(e -> {
            showDicePopup(dieVal1, dieVal2);
            int result = bridge.rollDice(dieVal1, dieVal2);
            System.out.println("[GameController] Rolled: " + dieVal1 + "+" + dieVal2 + " = " + result);
            refreshUI();
            refreshPhaseArea(bridge.getTurnPhase());
            showPhaseDialogIfNeeded();
        });

        Label btnRollRandom = new Label("⟳  RANDOM");
        btnRollRandom.getStyleClass().add("gm-btn-roll-random");
        btnRollRandom.setOnMouseClicked(e -> {
            int d1 = 1 + (int)(Math.random() * 6);
            int d2 = 1 + (int)(Math.random() * 6);
            dieVal1 = d1; dieVal2 = d2;
            dieDisplay1.setText(String.valueOf(d1));
            dieDisplay2.setText(String.valueOf(d2));
            showDicePopup(d1, d2);
            int result = bridge.rollDice(d1, d2);
            System.out.println("[GameController] Random roll: " + d1 + "+" + d2 + " = " + result);
            refreshUI();
            refreshPhaseArea(bridge.getTurnPhase());
            showPhaseDialogIfNeeded();
        });

        VBox rightGroup = new VBox(6);
        rightGroup.setAlignment(Pos.CENTER);
        rightGroup.getChildren().addAll(btnRoll, btnRollRandom);

        box.getChildren().addAll(leftGroup, div, rightGroup);
        return box;
    }

    // Builds the ◀ decrement stepper for die index (1 or 2)
    private Label buildStepper(int dieIndex) {
        Label btn = new Label("◀");
        btn.getStyleClass().add("gm-dice-stepper");
        btn.setOnMouseClicked(e -> {
            if (dieIndex == 1) {
                dieVal1 = dieVal1 > 1 ? dieVal1 - 1 : 6;
                dieDisplay1.setText(String.valueOf(dieVal1));
            } else {
                dieVal2 = dieVal2 > 1 ? dieVal2 - 1 : 6;
                dieDisplay2.setText(String.valueOf(dieVal2));
            }
        });
        return btn;
    }

    // Builds the ▶ increment stepper for die index (1 or 2)
    private Label buildStepperRight(int dieIndex) {
        Label btn = new Label("▶");
        btn.getStyleClass().add("gm-dice-stepper");
        btn.setOnMouseClicked(e -> {
            if (dieIndex == 1) {
                dieVal1 = (dieVal1 % 6) + 1;
                dieDisplay1.setText(String.valueOf(dieVal1));
            } else {
                dieVal2 = (dieVal2 % 6) + 1;
                dieDisplay2.setText(String.valueOf(dieVal2));
            }
        });
        return btn;
    }

    private Label dicePlusLabel() {
        Label l = new Label("+");
        l.getStyleClass().add("gm-dice-plus");
        return l;
    }

    // ── Trade/Build area ──────────────────────────────────────────────────

    private HBox buildTradeBuildArea() {
        HBox box = new HBox(14);
        box.setAlignment(Pos.CENTER);

        // Build buttons group
        Label buildLabel = new Label("BUILD");
        buildLabel.getStyleClass().add("gm-section-hint");

        btnPipe = makeBuildBtn("🪵 Pipe", BuildMode.PIPE);
        btnPost = makeBuildBtn("🏠 Post", BuildMode.WATCHPOST);
        btnLab  = makeBuildBtn("⚗ Lab",  BuildMode.LAB);
        applyBuildBtnStyle(btnPipe, false);
        applyBuildBtnStyle(btnPost, false);
        applyBuildBtnStyle(btnLab,  false);

        HBox buildBtns = new HBox(6, btnPipe, btnPost, btnLab);
        buildBtns.setAlignment(Pos.CENTER);

        VBox buildGroup = new VBox(4, buildLabel, buildBtns);
        buildGroup.setAlignment(Pos.CENTER);

        Rectangle divider = new Rectangle(1, 40);
        divider.setFill(Color.rgb(26, 41, 64));

        // Icon action buttons
        HBox iconBtns = new HBox(8);
        iconBtns.setAlignment(Pos.CENTER);
        VBox declareBtn = iconButton("🏆", "Declare");
        declareBtn.setOnMouseClicked(e -> SceneManager.getInstance().showVictoryDeclaration());
        iconBtns.getChildren().addAll(
            iconButton("⇄",  "Trade", null),
            iconButton("🃏", "Cards", () -> SceneManager.getInstance().showExperimentCardsDialog(this::refreshAfterDialogAction)),
            iconButton("💾", "Save", this::saveGameShortcut),
            iconButton("⚙",  "Settings", this::showSettingsPluginsDialog),
            iconButton("🏆", "Declare", () -> SceneManager.getInstance().showVictoryDeclaration())
        );

        box.getChildren().addAll(buildGroup, divider, iconBtns);
        return box;
    }

    private Label makeBuildBtn(String text, BuildMode mode) {
        Label btn = new Label(text);
        btn.setOnMouseClicked(e -> {
            if (!"TRADE_BUILD".equals(bridge.getTurnPhase())) return;
            enterOrToggleBuildMode(mode);
        });
        return btn;
    }

    // action boleh null untuk tombol yang belum punya aksi.
    private VBox iconButton(String icon, String tooltip, Runnable action) {
        VBox btn = new VBox(2);
        btn.setAlignment(Pos.CENTER);
        btn.getStyleClass().add("gm-icon-btn");
        if (action != null) {
            btn.setOnMouseClicked(e -> action.run());
        }
        if (action != null) {
            btn.setOnMouseClicked(e -> action.run());
        }
        Label iconL = new Label(icon);
        iconL.getStyleClass().add("gm-icon-label");
        Label tipL = new Label(tooltip);
        tipL.getStyleClass().add("gm-icon-tip");
        btn.getChildren().addAll(iconL, tipL);
        return btn;
    }

    private void showSettingsPluginsDialog() {
        new SettingsPluginsDialogController(bridge).show(SceneManager.getInstance().getStage());
    }

    private void saveGameShortcut() {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Save Current Game");
        chooser.getExtensionFilters().add(
            new FileChooser.ExtensionFilter("Banana Republic Save", "*.json")
        );
        chooser.setInitialFileName("banana-republic-save.json");

        File selectedFile = chooser.showSaveDialog(SceneManager.getInstance().getStage());
        if (selectedFile == null) {
            return;
        }

        File saveFile = withJsonExtension(selectedFile);
        try {
            String savedPath = bridge.saveCurrentGame(saveFile.getAbsolutePath());
            showBoardToast("Game saved\n" + savedPath, false);
        } catch (RuntimeException ex) {
            showBoardToast("Save failed\n" + ex.getMessage(), true);
        }
    }

    private File withJsonExtension(File file) {
        if (file.getName().toLowerCase(Locale.ROOT).endsWith(".json")) {
            return file;
        }

        File parent = file.getParentFile();
        return parent == null
            ? new File(file.getName() + ".json")
            : new File(parent, file.getName() + ".json");
    }

    private void showBoardToast(String message, boolean error) {
        Label toast = new Label(message);
        toast.setWrapText(true);
        toast.setMaxWidth(420);
        toast.setStyle(
            "-fx-background-color: " + (error ? "rgba(70,18,22,0.94)" : "rgba(6,13,26,0.94)") + "; " +
            "-fx-background-radius: 10; " +
            "-fx-border-color: " + (error ? "rgba(232,76,42,0.85)" : "rgba(232,196,42,0.85)") + "; " +
            "-fx-border-radius: 10; -fx-border-width: 1; " +
            "-fx-padding: 12 16 12 16; " +
            "-fx-font-family: 'Exo2'; -fx-font-size: 12px; " +
            "-fx-text-fill: #F2E8C9; " +
            "-fx-effect: dropshadow(gaussian,rgba(0,0,0,0.65),20,0.35,0,5);"
        );
        toast.setMouseTransparent(true);
        StackPane.setAlignment(toast, Pos.TOP_CENTER);
        StackPane.setMargin(toast, new Insets(24, 0, 0, 0));
        boardArea.getChildren().add(toast);

        javafx.animation.PauseTransition pause =
            new javafx.animation.PauseTransition(javafx.util.Duration.millis(1800));
        pause.setOnFinished(ev -> {
            javafx.animation.FadeTransition fade =
                new javafx.animation.FadeTransition(javafx.util.Duration.millis(450), toast);
            fade.setFromValue(1.0);
            fade.setToValue(0.0);
            fade.setOnFinished(done -> boardArea.getChildren().remove(toast));
            fade.play();
        });
        pause.play();
    }

    private void showSettingsPluginsDialog() {
        new SettingsPluginsDialogController(bridge).show(SceneManager.getInstance().getStage());
    }

    private void saveGameShortcut() {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Save Current Game");
        chooser.getExtensionFilters().add(
            new FileChooser.ExtensionFilter("Banana Republic Save", "*.json")
        );
        chooser.setInitialFileName("banana-republic-save.json");

        File selectedFile = chooser.showSaveDialog(SceneManager.getInstance().getStage());
        if (selectedFile == null) {
            return;
        }

        File saveFile = withJsonExtension(selectedFile);
        try {
            String savedPath = bridge.saveCurrentGame(saveFile.getAbsolutePath());
            showBoardToast("Game saved\n" + savedPath, false);
        } catch (RuntimeException ex) {
            showBoardToast("Save failed\n" + ex.getMessage(), true);
        }
    }

    private File withJsonExtension(File file) {
        if (file.getName().toLowerCase(Locale.ROOT).endsWith(".json")) {
            return file;
        }

        File parent = file.getParentFile();
        return parent == null
            ? new File(file.getName() + ".json")
            : new File(parent, file.getName() + ".json");
    }

    private void showBoardToast(String message, boolean error) {
        Label toast = new Label(message);
        toast.setWrapText(true);
        toast.setMaxWidth(420);
        toast.setStyle(
            "-fx-background-color: " + (error ? "rgba(70,18,22,0.94)" : "rgba(6,13,26,0.94)") + "; " +
            "-fx-background-radius: 10; " +
            "-fx-border-color: " + (error ? "rgba(232,76,42,0.85)" : "rgba(232,196,42,0.85)") + "; " +
            "-fx-border-radius: 10; -fx-border-width: 1; " +
            "-fx-padding: 12 16 12 16; " +
            "-fx-font-family: 'Exo2'; -fx-font-size: 12px; " +
            "-fx-text-fill: #F2E8C9; " +
            "-fx-effect: dropshadow(gaussian,rgba(0,0,0,0.65),20,0.35,0,5);"
        );
        toast.setMouseTransparent(true);
        StackPane.setAlignment(toast, Pos.TOP_CENTER);
        StackPane.setMargin(toast, new Insets(24, 0, 0, 0));
        boardArea.getChildren().add(toast);

        javafx.animation.PauseTransition pause =
            new javafx.animation.PauseTransition(javafx.util.Duration.millis(1800));
        pause.setOnFinished(ev -> {
            javafx.animation.FadeTransition fade =
                new javafx.animation.FadeTransition(javafx.util.Duration.millis(450), toast);
            fade.setFromValue(1.0);
            fade.setToValue(0.0);
            fade.setOnFinished(done -> boardArea.getChildren().remove(toast));
            fade.play();
        });
        pause.play();
    }

    // ── Phase visibility switch ───────────────────────────────────────────

    // Shows rollDiceArea or tradeBuildArea depending on current phase.
    private void refreshPhaseArea(String phase) {
        boolean isRollPhase = "ROLL_DICE".equals(phase);
        boolean isTradeBuildPhase = "TRADE_BUILD".equals(phase);
        rollDiceArea.setVisible(isRollPhase);
        rollDiceArea.setManaged(isRollPhase);
        tradeBuildArea.setVisible(isTradeBuildPhase);
        tradeBuildArea.setManaged(isTradeBuildPhase);
    }

    // ── Build button styles ───────────────────────────────────────────────

    private void updateBuildButtonStyles() {
        applyBuildBtnStyle(btnPipe, currentMode == BuildMode.PIPE);
        applyBuildBtnStyle(btnPost, currentMode == BuildMode.WATCHPOST);
        applyBuildBtnStyle(btnLab,  currentMode == BuildMode.LAB);
    }

    private void applyBuildBtnStyle(Label btn, boolean active) {
        if (btn == null) return;
        btn.getStyleClass().setAll(active ? "gm-btn-build-active" : "gm-btn-build");
    }

    // ── Timer ─────────────────────────────────────────────────────────────

    private VBox buildTimerBox(int initialSeconds) {
        timerValLabel = new Label(formatTimer(initialSeconds));
        timerValLabel.getStyleClass().add("gm-timer-value");

        Label timerLbl = new Label("TIME REMAINING");
        timerLbl.getStyleClass().add("gm-timer-label");

        VBox box = new VBox(2, timerValLabel, timerLbl);
        box.setAlignment(Pos.CENTER);
        return box;
    }

    // Timeline polls bridge every second and updates timer label on JavaFX thread.
    // Turns red when ≤ TIMER_WARN_SEC to signal urgency.
    private void startTimerTimeline() {
        timerTimeline = new Timeline(new KeyFrame(Duration.seconds(1), e -> {
            int remaining = bridge.getRemainingTimerSeconds();
            timerValLabel.setText(formatTimer(remaining));
            boolean warn = remaining <= TIMER_WARN_SEC && remaining > 0;
            timerValLabel.getStyleClass().setAll(warn ? "gm-timer-value-warn" : "gm-timer-value");
        }));
        timerTimeline.setCycleCount(Timeline.INDEFINITE);
        timerTimeline.play();
    }

    // ── Dice popup — shown briefly on board after a roll ────────────────────

    // Draws a single die face (1-6 pips) onto a Canvas and returns it.
    private javafx.scene.canvas.Canvas drawDieFace(int value) {
        double S = 56;
        javafx.scene.canvas.Canvas c = new javafx.scene.canvas.Canvas(S, S);
        var gc = c.getGraphicsContext2D();

        // Background
        gc.setFill(javafx.scene.paint.Color.rgb(240, 235, 215));
        gc.fillRoundRect(0, 0, S, S, 10, 10);
        gc.setStroke(javafx.scene.paint.Color.rgb(180, 160, 100, 0.7));
        gc.setLineWidth(1.5);
        gc.strokeRoundRect(0, 0, S, S, 10, 10);

        // Pip positions for each face value
        double[][] pips = switch (value) {
            case 1 -> new double[][]{{S/2, S/2}};
            case 2 -> new double[][]{{S*0.3, S*0.3}, {S*0.7, S*0.7}};
            case 3 -> new double[][]{{S*0.3, S*0.3}, {S/2, S/2}, {S*0.7, S*0.7}};
            case 4 -> new double[][]{{S*0.3,S*0.3},{S*0.7,S*0.3},{S*0.3,S*0.7},{S*0.7,S*0.7}};
            case 5 -> new double[][]{{S*0.3,S*0.3},{S*0.7,S*0.3},{S/2,S/2},{S*0.3,S*0.7},{S*0.7,S*0.7}};
            case 6 -> new double[][]{{S*0.3,S*0.25},{S*0.7,S*0.25},{S*0.3,S/2},{S*0.7,S/2},{S*0.3,S*0.75},{S*0.7,S*0.75}};
            default -> new double[][]{};
        };

        double r = 5;
        boolean isHot = (value == 6 || value == 8);
        gc.setFill(javafx.scene.paint.Color.rgb(50, 30, 10));
        for (double[] p : pips) gc.fillOval(p[0] - r, p[1] - r, r*2, r*2);
        return c;
    }

    // Shows a brief dice popup on top of the board then fades out automatically.
    private void showDicePopup(int d1, int d2) {
        javafx.scene.canvas.Canvas face1 = drawDieFace(d1);
        javafx.scene.canvas.Canvas face2 = drawDieFace(d2);

        Label totalLabel = new Label(String.valueOf(d1 + d2));
        totalLabel.setStyle(
            "-fx-font-family: 'Orbitron'; -fx-font-size: 28px; -fx-font-weight: 700; " +
            "-fx-text-fill: #E8C42A; -fx-effect: dropshadow(gaussian,rgba(232,196,42,0.7),12,0.5,0,0);"
        );

        Label plusLabel = new Label("+");
        plusLabel.setStyle("-fx-font-family: 'Exo2'; -fx-font-size: 18px; -fx-text-fill: #7A93B8;");

        HBox diceRow = new HBox(12, face1, plusLabel, face2);
        diceRow.setAlignment(javafx.geometry.Pos.CENTER);

        VBox popup = new VBox(8, diceRow, totalLabel);
        popup.setAlignment(javafx.geometry.Pos.CENTER);
        popup.setStyle(
            "-fx-background-color: rgba(6,13,26,0.90); " +
            "-fx-background-radius: 12; " +
            "-fx-border-color: rgba(74,158,219,0.4); " +
            "-fx-border-width: 1; -fx-border-radius: 12; " +
            "-fx-padding: 18 28 18 28; " +
            "-fx-effect: dropshadow(gaussian,rgba(0,0,0,0.8),24,0.5,0,6);"
        );
        popup.setMouseTransparent(true);

        boardArea.getChildren().add(popup);

        // Auto-dismiss after 1.8s with fade-out
        javafx.animation.PauseTransition pause =
            new javafx.animation.PauseTransition(javafx.util.Duration.millis(1200));
        pause.setOnFinished(ev -> {
            javafx.animation.FadeTransition ft =
                new javafx.animation.FadeTransition(javafx.util.Duration.millis(500), popup);
            ft.setFromValue(1.0);
            ft.setToValue(0.0);
            ft.setOnFinished(ev2 -> boardArea.getChildren().remove(popup));
            ft.play();
        });
        pause.play();
    }

    private String formatTimer(int seconds) {
        return String.format("%02d:%02d", seconds / 60, seconds % 60);
    }

    // ── Asset loading ─────────────────────────────────────────────────────

    private void loadCardImages() {
        String[] types = {"wood", "brick", "wheat", "iron", "banana"};
        for (String t : types) {
            try {
                var url = getClass().getResource("/assets/images/card_" + t + ".png");
                if (url != null) cardImages.put(t.toUpperCase(), new Image(url.toExternalForm(), false));
            } catch (Exception ignored) {}
        }
    }
}

