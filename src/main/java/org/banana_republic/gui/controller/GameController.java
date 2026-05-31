package org.banana_republic.gui.controller;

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

import org.banana_republic.gui.board.BoardCanvas;
import org.banana_republic.gui.board.BuildMode;
import org.banana_republic.gui.bridge.GUIBridge;
import org.banana_republic.gui.dto.*;

import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class GameController {

    private static final int W = 1100;
    private static final int H = 700;

    // Snap radius dalam piksel — jarak maksimal dari mouse ke midpoint path / intersection
    private static final double SNAP_PATH         = 18.0;
    private static final double SNAP_INTERSECTION = 16.0;

    private final GUIBridge bridge;
    private final BorderPane root;

    private BoardCanvas boardCanvas;
    private StackPane   boardArea;

    // ── Interaction state — dipegang GameController, bukan Canvas ────────
    private BuildMode    currentMode  = BuildMode.NONE;
    private Set<Integer> validIndices = Collections.emptySet();
    private Integer      hoveredIndex = null;

    // References ke build buttons agar bisa di-update style saat mode berubah
    private Label btnPipe;
    private Label btnPost;
    private Label btnLab;

    // Cache state terakhir agar tidak perlu memanggil bridge setiap mouse move
    private GameStateDTO cachedState;

    // Cache gambar kartu sumber daya — dimuat sekali saat konstruksi
    private final Map<String, Image> cardImages = new HashMap<>();

    public GameController(GUIBridge bridge) {
        this.bridge = bridge;
        root = new BorderPane();
        root.setPrefSize(W, H);
        root.setStyle("-fx-background-color: #060D1A;");
        root.getStylesheets().add(
            getClass().getResource("/css/theme.css").toExternalForm()
        );
        loadCardImages();
        build();
    }

    // Memuat gambar kartu sumber daya. Tidak crash jika file tidak ada.
    private void loadCardImages() {
        String[] types = {"wood", "brick", "wheat", "iron", "banana"};
        for (String t : types) {
            try {
                var url = getClass().getResource("/assets/images/card_" + t + ".png");
                if (url != null) cardImages.put(t.toUpperCase(), new Image(url.toExternalForm(), false));
            } catch (Exception ignored) {}
        }
    }

    public BorderPane getRoot() { return root; }

    private void build() {
        cachedState = bridge.getGameState();

        root.setCenter(buildBoardArea(cachedState));
        root.setRight(buildRightPanel(cachedState));
        root.setBottom(buildBottomBar(cachedState));
    }

    // ── Board area (center) ───────────────────────────────────────────────

    private StackPane buildBoardArea(GameStateDTO state) {
        boardCanvas = new BoardCanvas();
        boardCanvas.redraw(state);

        boardArea = new StackPane(boardCanvas);
        boardArea.setAlignment(Pos.CENTER);
        boardArea.setStyle("-fx-background-color: #0B1A2E;");
        boardArea.setPrefSize(W - 270, H - 90);

        // Mouse move — hit-test untuk hover highlight
        boardArea.setOnMouseMoved(this::handleMouseMove);

        // Mouse click — konfirmasi build aksi
        boardArea.setOnMouseClicked(this::handleMouseClick);

        // Cursor kembali normal saat keluar dari area board
        boardArea.setOnMouseExited(e -> {
            if (currentMode != BuildMode.NONE) {
                hoveredIndex = null;
                refreshCanvas();
            }
            boardArea.setCursor(Cursor.DEFAULT);
        });

        return boardArea;
    }

    // ── Mouse handlers ────────────────────────────────────────────────────

    private void handleMouseMove(MouseEvent e) {
        if (currentMode == BuildMode.NONE || cachedState == null) return;

        // Koordinat mouse relatif terhadap boardArea; canvas di-center di dalam area
        // sehingga perlu offset agar koordinat sesuai dengan piksel Canvas.
        double offsetX = (boardArea.getWidth()  - BoardCanvas.canvasWidth())  / 2.0;
        double offsetY = (boardArea.getHeight() - BoardCanvas.canvasHeight()) / 2.0;
        double mx = e.getX() - offsetX;
        double my = e.getY() - offsetY;

        Integer newHovered = findHoveredIndex(mx, my);

        if (!java.util.Objects.equals(newHovered, hoveredIndex)) {
            hoveredIndex = newHovered;
            boardArea.setCursor(hoveredIndex != null ? Cursor.HAND : Cursor.DEFAULT);
            refreshCanvas();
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

        // Setelah aksi: refresh state dari bridge, keluar dari build mode
        cachedState = bridge.getGameState();
        exitBuildMode();
    }

    // Mencari index node (path atau intersection) terdekat dari posisi mouse.
    // Untuk path: snap ke midpoint. Untuk intersection: snap ke titik corner.
    private Integer findHoveredIndex(double mx, double my) {
        if (currentMode == BuildMode.PIPE) {
            return findNearestPath(mx, my);
        } else {
            return findNearestIntersection(mx, my);
        }
    }

    private Integer findNearestPath(double mx, double my) {
        double bestDist = SNAP_PATH;
        Integer bestIdx = null;
        for (PathRenderDTO p : cachedState.paths()) {
            if (!validIndices.contains(p.index())) continue;
            double midX = (p.x1() + p.x2()) / 2.0;
            double midY = (p.y1() + p.y2()) / 2.0;
            double dist = Math.hypot(mx - midX, my - midY);
            if (dist < bestDist) {
                bestDist = dist;
                bestIdx  = p.index();
            }
        }
        return bestIdx;
    }

    private Integer findNearestIntersection(double mx, double my) {
        double bestDist = SNAP_INTERSECTION;
        Integer bestIdx = null;
        for (IntersectionRenderDTO inter : cachedState.intersections()) {
            if (!validIndices.contains(inter.index())) continue;
            double dist = Math.hypot(mx - inter.px(), my - inter.py());
            if (dist < bestDist) {
                bestDist = dist;
                bestIdx  = inter.index();
            }
        }
        return bestIdx;
    }

    // ── Build mode management ─────────────────────────────────────────────

    // Masuk ke mode tertentu atau keluar jika mode yang sama diklik lagi (toggle).
    private void enterOrToggleBuildMode(BuildMode mode) {
        if (currentMode == mode) {
            exitBuildMode();
            return;
        }
        currentMode = mode;
        validIndices = switch (mode) {
            case PIPE      -> bridge.getValidPipePaths();
            case WATCHPOST -> bridge.getValidWatchPostIntersections();
            case LAB       -> bridge.getValidLabIntersections();
            default        -> Collections.emptySet();
        };
        hoveredIndex = null;
        updateBuildButtonStyles();
        refreshCanvas();
    }

    private void exitBuildMode() {
        currentMode  = BuildMode.NONE;
        validIndices = Collections.emptySet();
        hoveredIndex = null;
        boardArea.setCursor(Cursor.DEFAULT);
        updateBuildButtonStyles();
        refreshCanvas();
    }

    private void refreshCanvas() {
        boardCanvas.redraw(cachedState, currentMode, validIndices, hoveredIndex);
    }

    // Memperbarui visual tombol build — tombol aktif mendapat border kuning
    private void updateBuildButtonStyles() {
        applyBuildButtonStyle(btnPipe, currentMode == BuildMode.PIPE);
        applyBuildButtonStyle(btnPost, currentMode == BuildMode.WATCHPOST);
        applyBuildButtonStyle(btnLab,  currentMode == BuildMode.LAB);
    }

    private void applyBuildButtonStyle(Label btn, boolean active) {
        if (btn == null) return;
        String base = "-fx-font-family: 'Exo2'; -fx-font-size: 10px; -fx-font-weight: 700; " +
                      "-fx-text-fill: #C8D8F0; -fx-background-radius: 5; " +
                      "-fx-padding: 7 10 7 10; -fx-cursor: hand; ";
        if (active) {
            btn.setStyle(base +
                "-fx-background-color: #0D2840; " +
                "-fx-border-color: #E8C42A; -fx-border-width: 1.5; -fx-border-radius: 5;");
        } else {
            btn.setStyle(base +
                "-fx-background-color: #0D1E38; " +
                "-fx-border-color: #1A2940; -fx-border-width: 1; -fx-border-radius: 5;");
        }
    }

    // ── Right panel ───────────────────────────────────────────────────────

    private VBox buildRightPanel(GameStateDTO state) {
        VBox panel = new VBox(0);
        panel.setPrefWidth(270);
        panel.setMinWidth(270);
        panel.setStyle("-fx-background-color: #080F1E; -fx-border-color: #1A2940; -fx-border-width: 0 0 0 1;");

        Label teamLabel = new Label("NIMON TEAM");
        teamLabel.setStyle("-fx-font-family: 'Exo2'; -fx-font-size: 10px; -fx-font-weight: 700; " +
            "-fx-text-fill: #4A6080; -fx-padding: 14 16 10 16;");
        panel.getChildren().add(teamLabel);

        for (PlayerSummaryDTO player : state.players())
            panel.getChildren().add(buildPlayerCard(player));

        panel.getChildren().add(buildLogbook(state.logbook()));
        return panel;
    }

    private VBox buildPlayerCard(PlayerSummaryDTO player) {
        VBox card = new VBox(5);
        card.setPadding(new Insets(10, 14, 10, 14));
        String borderStyle = player.isActive()
            ? "-fx-border-color: " + player.color() + "; -fx-border-width: 0 0 0 3;"
            : "-fx-border-color: #1A2940; -fx-border-width: 0 0 0 3;";
        card.setStyle(borderStyle + " -fx-background-color: " +
            (player.isActive() ? "#0D1E38" : "transparent") + ";");

        HBox nameRow = new HBox(6);
        nameRow.setAlignment(Pos.CENTER_LEFT);
        Circle colorDot = new Circle(5);
        colorDot.setFill(Color.web(player.color()));
        Label nameLabel = new Label(player.name() + (player.isActive() ? " (You)" : ""));
        nameLabel.setStyle("-fx-font-family: 'Exo2'; -fx-font-size: 13px; -fx-font-weight: 700; -fx-text-fill: #E8EDF5;");
        HBox.setHgrow(nameLabel, Priority.ALWAYS);
        Label vpBadge = new Label(player.publicVictoryPoints() + " VP");
        vpBadge.setStyle("-fx-font-family: 'Exo2'; -fx-font-size: 11px; -fx-font-weight: 700; " +
            "-fx-text-fill: #E8C42A; -fx-background-color: #1A1500; " +
            "-fx-background-radius: 4; -fx-padding: 2 6 2 6;");
        nameRow.getChildren().addAll(colorDot, nameLabel, vpBadge);

        HBox statsRow = new HBox(12);
        statsRow.setAlignment(Pos.CENTER_LEFT);
        statsRow.getChildren().addAll(
            statLabel("PIPE", player.pipeCount()),
            statLabel("POST", player.watchPostCount()),
            statLabel("LAB",  player.labCount())
        );

        HBox resRow = new HBox(10);
        resRow.setAlignment(Pos.CENTER_LEFT);
        resRow.getChildren().addAll(
            iconLabel("Res: " + player.resourceTotal()),
            iconLabel("Dev: " + player.devCardCount())
        );

        card.getChildren().addAll(nameRow, statsRow, resRow);
        return card;
    }

    private Label statLabel(String key, int val) {
        Label l = new Label(key + ": " + val);
        l.setStyle("-fx-font-family: 'Exo2'; -fx-font-size: 10px; -fx-text-fill: #4A6080;");
        return l;
    }

    private Label iconLabel(String text) {
        Label l = new Label(text);
        l.setStyle("-fx-font-family: 'Exo2'; -fx-font-size: 11px; -fx-text-fill: #7A93B8;");
        return l;
    }

    private VBox buildLogbook(List<String> entries) {
        VBox box = new VBox(0);
        VBox.setVgrow(box, Priority.ALWAYS);

        Label title = new Label("LOGBOOK");
        title.setStyle("-fx-font-family: 'Exo2'; -fx-font-size: 10px; -fx-font-weight: 700; " +
            "-fx-text-fill: #4A6080; -fx-padding: 14 16 8 16;");

        Rectangle sep = new Rectangle(270, 1);
        sep.setFill(Color.rgb(26, 41, 64));

        VBox entryBox = new VBox(4);
        entryBox.setPadding(new Insets(8, 14, 8, 14));
        for (String entry : entries) {
            Label l = new Label("• " + entry);
            l.setStyle("-fx-font-family: 'Exo2'; -fx-font-size: 11px; -fx-text-fill: #5A7090; -fx-wrap-text: true;");
            l.setMaxWidth(242);
            entryBox.getChildren().add(l);
        }

        ScrollPane scroll = new ScrollPane(entryBox);
        scroll.setFitToWidth(true);
        scroll.setStyle("-fx-background: transparent; -fx-background-color: transparent; -fx-border-color: transparent;");
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        VBox.setVgrow(scroll, Priority.ALWAYS);

        box.getChildren().addAll(title, sep, scroll);
        return box;
    }

    // ── Bottom bar ────────────────────────────────────────────────────────

    private HBox buildBottomBar(GameStateDTO state) {
        HBox bar = new HBox(0);
        bar.setPrefHeight(90);
        bar.setMinHeight(90);
        bar.setStyle("-fx-background-color: #070E1C; -fx-border-color: #1A2940; -fx-border-width: 1 0 0 0;");
        bar.setAlignment(Pos.CENTER_LEFT);

        HBox resourceBar = buildResourceBar(state.activePlayer());
        HBox.setHgrow(resourceBar, Priority.ALWAYS);

        HBox actionArea = buildActionArea(state.activePlayer());
        bar.getChildren().addAll(resourceBar, actionArea);
        return bar;
    }

    private HBox buildResourceBar(ActivePlayerDTO active) {
        HBox bar = new HBox(6);
        bar.setAlignment(Pos.CENTER_LEFT);
        bar.setPadding(new Insets(0, 0, 0, 16));

        // Urutan sesuai spesifikasi resource: Wood, Brick, Wheat, Iron/Ore, Banana
        String[] types     = {"WOOD",  "BRICK", "WHEAT", "IRON",  "BANANA"};
        String[] labels    = {"WOOD",  "BRICK", "WHEAT", "ORE",   "BANANA"};
        for (int i = 0; i < types.length; i++) {
            int count = active.resources().getOrDefault(types[i], 0);
            bar.getChildren().add(buildResourceCard(types[i], labels[i], count));
        }
        return bar;
    }

    // Kartu sumber daya berbasis gambar.
    // Jika gambar tidak ada, fallback ke kotak berwarna solid.
    // Teks (jumlah + nama) selalu ditampilkan dengan overlay gelap agar tetap terbaca.
    private StackPane buildResourceCard(String resourceKey, String displayLabel, int count) {
        // Ukuran render kartu di bottom bar
        double cardW = 60, cardH = 80;

        StackPane stack = new StackPane();
        stack.setPrefSize(cardW, cardH);
        stack.setMaxSize(cardW, cardH);
        stack.setStyle("-fx-background-radius: 6; -fx-background-color: #0D1E38;");

        Image img = cardImages.get(resourceKey);
        if (img != null) {
            ImageView iv = new ImageView(img);
            iv.setFitWidth(cardW);
            iv.setFitHeight(cardH);
            iv.setPreserveRatio(false);
            // Clip ImageView ke radius yang sama dengan kartu
            javafx.scene.shape.Rectangle clip = new javafx.scene.shape.Rectangle(cardW, cardH);
            clip.setArcWidth(6);
            clip.setArcHeight(6);
            iv.setClip(clip);
            stack.getChildren().add(iv);
        }

        // Overlay gelap di bagian bawah kartu agar teks tetap terbaca
        VBox overlay = new VBox(1);
        overlay.setAlignment(Pos.BOTTOM_CENTER);
        overlay.setPadding(new Insets(0, 0, 6, 0));
        overlay.setStyle(
            "-fx-background-color: rgba(0,0,0,0.55); " +
            "-fx-background-radius: 0 0 6 6; "
        );
        overlay.setMaxHeight(36);
        overlay.setMinHeight(36);
        StackPane.setAlignment(overlay, Pos.BOTTOM_CENTER);

        Label countL = new Label(String.valueOf(count));
        countL.setStyle("-fx-font-family: 'Exo2'; -fx-font-size: 15px; -fx-font-weight: 700; " +
            "-fx-text-fill: #FFFFFF; -fx-alignment: center;");
        countL.setMaxWidth(cardW);
        countL.setAlignment(Pos.CENTER);

        Label nameL = new Label(displayLabel);
        nameL.setStyle("-fx-font-family: 'Exo2'; -fx-font-size: 8px; -fx-font-weight: 600; " +
            "-fx-text-fill: #C8D8F0; -fx-alignment: center;");
        nameL.setMaxWidth(cardW);
        nameL.setAlignment(Pos.CENTER);

        overlay.getChildren().addAll(countL, nameL);
        stack.getChildren().add(overlay);
        return stack;
    }

    private HBox buildActionArea(ActivePlayerDTO active) {
        HBox area = new HBox(10);
        area.setAlignment(Pos.CENTER_RIGHT);
        area.setPadding(new Insets(0, 20, 0, 0));

        // ── Build buttons ─────────────────────────────────────────────────
        HBox buildBtns = buildBuildButtons();

        // Separator visual
        Rectangle sep = new Rectangle(1, 40);
        sep.setFill(Color.rgb(26, 41, 64));

        // Timer display
        VBox timerBox = new VBox(2);
        timerBox.setAlignment(Pos.CENTER);
        Label timerVal = new Label(formatTimer(active.timerSeconds()));
        timerVal.setStyle("-fx-font-family: 'Exo2'; -fx-font-size: 22px; -fx-font-weight: 700; -fx-text-fill: #E8EDF5;");
        Label timerLbl = new Label("TIME REMAINING");
        timerLbl.setStyle("-fx-font-family: 'Exo2'; -fx-font-size: 9px; -fx-text-fill: #4A6080;");
        timerBox.getChildren().addAll(timerVal, timerLbl);

        // Action icon buttons (Trade, Cards, Save, Settings)
        HBox iconBtns = new HBox(8);
        iconBtns.setAlignment(Pos.CENTER);
        iconBtns.getChildren().addAll(
            iconButton("Trade",    "Trade"),
            iconButton("Cards",    "Cards"),
            iconButton("Save",     "Save"),
            iconButton("Settings", "Settings")
        );

        // End Turn button
        Label endTurnBtn = new Label("END TURN");
        endTurnBtn.setStyle(
            "-fx-font-family: 'Exo2'; -fx-font-size: 13px; -fx-font-weight: 700; " +
            "-fx-text-fill: #0B1A2E; -fx-background-color: #E8C42A; " +
            "-fx-background-radius: 4; -fx-padding: 12 24 12 24; -fx-cursor: hand;"
        );
        endTurnBtn.setOnMouseClicked(e -> exitBuildMode());

        area.getChildren().addAll(buildBtns, sep, timerBox, iconBtns, endTurnBtn);
        return area;
    }

    // ── Build buttons — Pipe, Post, Lab ───────────────────────────────────

    private HBox buildBuildButtons() {
        HBox box = new HBox(6);
        box.setAlignment(Pos.CENTER);

        Label sectionLabel = new Label("BUILD");
        sectionLabel.setStyle("-fx-font-family: 'Exo2'; -fx-font-size: 9px; " +
            "-fx-font-weight: 700; -fx-text-fill: #3A5070;");

        btnPipe = makeBuildButton("🪵 Pipe",  BuildMode.PIPE);
        btnPost = makeBuildButton("🏠 Post",  BuildMode.WATCHPOST);
        btnLab  = makeBuildButton("⚗ Lab",   BuildMode.LAB);

        // Apply initial (inactive) style
        applyBuildButtonStyle(btnPipe, false);
        applyBuildButtonStyle(btnPost, false);
        applyBuildButtonStyle(btnLab,  false);

        VBox stack = new VBox(4);
        stack.setAlignment(Pos.CENTER);
        HBox buttons = new HBox(6, btnPipe, btnPost, btnLab);
        buttons.setAlignment(Pos.CENTER);
        stack.getChildren().addAll(sectionLabel, buttons);

        box.getChildren().add(stack);
        return box;
    }

    private Label makeBuildButton(String text, BuildMode mode) {
        Label btn = new Label(text);
        btn.setOnMouseClicked(e -> enterOrToggleBuildMode(mode));
        return btn;
    }

    private VBox iconButton(String icon, String tooltip) {
        VBox btn = new VBox(2);
        btn.setAlignment(Pos.CENTER);
        btn.setStyle("-fx-background-color: #0D1E38; -fx-background-radius: 6; " +
            "-fx-padding: 8 10 8 10; -fx-cursor: hand;");
        Label iconL = new Label(icon);
        iconL.setStyle("-fx-font-size: 16px;");
        Label tipL = new Label(tooltip);
        tipL.setStyle("-fx-font-family: 'Exo2'; -fx-font-size: 8px; -fx-text-fill: #4A6080;");
        btn.getChildren().addAll(iconL, tipL);
        return btn;
    }

    private String formatTimer(int seconds) {
        return String.format("%02d:%02d", seconds / 60, seconds % 60);
    }
}