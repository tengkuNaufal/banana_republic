package org.banana_republic.gui.controller;

import java.io.File;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import org.banana_republic.gui.board.BoardCanvas;
import org.banana_republic.gui.board.BuildMode;
import org.banana_republic.gui.bridge.GUIBridge;
import org.banana_republic.gui.dto.ActivePlayerDTO;
import org.banana_republic.gui.dto.BotTradeOfferDTO;
import org.banana_republic.gui.dto.GameStateDTO;
import org.banana_republic.gui.dto.IntersectionRenderDTO;
import org.banana_republic.gui.dto.PathRenderDTO;
import org.banana_republic.gui.dto.PlayerSummaryDTO;
import org.banana_republic.gui.dto.TileRenderDTO;
import org.banana_republic.gui.dto.TradeOfferDTO;
import org.banana_republic.gui.dto.TradePlayerDTO;
import org.banana_republic.gui.dto.TradeResultDTO;
import org.banana_republic.gui.dto.TradeStateDTO;
import org.banana_republic.gui.scene.SceneManager;

import javafx.application.Platform;
import javafx.animation.FadeTransition;
import javafx.animation.KeyFrame;
import javafx.animation.ScaleTransition;
import javafx.animation.Timeline;
import javafx.geometry.Bounds;
import javafx.geometry.Insets;
import javafx.geometry.Point2D;
import javafx.geometry.Pos;
import javafx.scene.Cursor;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Rectangle;
import javafx.stage.FileChooser;
import javafx.util.Duration;

public class GameController {

    private static final int W = 1100;
    private static final int H = 700;
    private static final double SNAP_PATH         = 18.0;
    private static final double SNAP_INTERSECTION = 16.0;
    private static final double SNAP_TILE         = 42.0;
    private static final int    TIMER_WARN_SEC    = 20;

    private final GUIBridge  bridge;
    private final BorderPane gamePane;   // the actual game layout
    private final StackPane  root;       // wrapper that holds gamePane + dialog overlays

    // ── Board ────────────────────────────────────────────────────────────
    private BoardCanvas boardCanvas;
    private StackPane   boardArea;
    private Pane        robberGuideLayer;
    private Label       robberGuideBanner;
    private final List<ScaleTransition> robberGuidePulses = new java.util.ArrayList<>();

    // ── Interaction state ────────────────────────────────────────────────
    private BuildMode    currentMode  = BuildMode.NONE;
    private Set<Integer> validIndices = Collections.emptySet();
    private Integer      hoveredIndex = null;
    // Penanda saat mode papan sedang melayani pemainan kartu interaktif.
    private boolean      knightCardActive   = false; // ROBBER mode untuk Kartu Penjaga
    private boolean      roadBuildingActive = false; // PIPE mode untuk Kartu Pembangunan Jalan

    // ── Live-updatable field references ──────────────────────────────────
    // Right panel
    private VBox              playerCardsBox;
    private VBox              logEntryBox;
    private Label             longestRoadLabel;
    private Label             largestArmyLabel;

    // Bank status — jumlah resource tiap tipe yang tersisa di Bank
    private final Map<String, Label> bankCountLabels = new LinkedHashMap<>();

    // Node-node sumber/tujuan animasi trade (posisi diukur saat trade berhasil).
    private final Map<String, javafx.scene.Node> resourceCardNodes = new LinkedHashMap<>(); // kartu resource pemain (bottom bar)
    private final Map<String, javafx.scene.Node> bankCellNodes      = new LinkedHashMap<>(); // sel resource bank (sidebar)
    private final Map<String, javafx.scene.Node> playerCardNodes    = new HashMap<>();       // kartu ringkasan pemain (per nama)

    // Bottom bar — resource counts (keyed by resource type string)
    private final Map<String, Label> resourceCountLabels = new LinkedHashMap<>();

    // Bottom bar — action area
    private Label  timerValLabel;
    private HBox   rollDiceArea;   // shown during ROLL_DICE phase
    private HBox   tradeBuildArea; // shown during TRADE_BUILD phase
    private Label  btnPipe;
    private Label  btnPost;
    private Label  btnLab;
    private Label  remPipe;            // sisa stok pipa yang masih bisa dibangun
    private Label  remPost;            // sisa stok pos pantau
    private Label  remLab;             // sisa stok laboratorium
    private Label  btnEndTurn;        // shown selama permainan berjalan
    private Label  btnBackToResults;  // menggantikan End Turn saat GAME_OVER (lihat papan akhir)

    // ── Timer Timeline — berjalan di JavaFX thread, polling bridge ───────
    private Timeline timerTimeline;

    // ── Hamburger menu (pojok kiri atas) ─────────────────────────────────
    private VBox menuPanel;   // panel pilihan Save/Settings/Exit yang muncul saat hamburger diklik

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
        gamePane = new BorderPane();
        gamePane.setPrefSize(W, H);
        gamePane.getStyleClass().add("gm-root");
        root = new StackPane(gamePane);
        root.setPrefSize(W, H);
        root.getStylesheets().addAll(
            getClass().getResource("/css/theme.css").toExternalForm(),
            getClass().getResource("/css/game.css").toExternalForm()
        );
        loadCardImages();
        build();
        refreshUI();   // sinkronkan state awal + aktifkan mode SETUP bila perlu
        startTimerTimeline();
        showPhaseDialogIfNeeded();  // restore discard/robber dialog if loaded mid-phase
        processBotsIfNeeded();   // jika pemain aktif adalah bot, jalankan gilirannya otomatis
    }

    public StackPane getRoot() { return root; }

    // ── Initial build ────────────────────────────────────────────────────

    private void build() {
        cachedState = bridge.getGameState();
        gamePane.setCenter(buildBoardArea(cachedState));
        gamePane.setRight(buildRightPanel(cachedState));
        gamePane.setBottom(buildBottomBar(cachedState));
        root.getChildren().add(buildHamburgerMenu());
    }

    // ── Hamburger menu ────────────────────────────────────────────────────
    // Tombol hamburger di pojok kiri atas. Saat diklik memunculkan pilihan
    // Save, Settings, dan Exit — menjaga panel bawah tetap ringkas.

    private VBox buildHamburgerMenu() {
        VBox container = new VBox(6);
        container.setAlignment(Pos.TOP_LEFT);
        container.setPickOnBounds(false);   // area kosong tidak menghalangi klik papan
        // Jangan biarkan StackPane meregangkan container selebar layar — biar pas isi.
        container.setMaxWidth(Region.USE_PREF_SIZE);
        container.setMaxHeight(Region.USE_PREF_SIZE);
        StackPane.setAlignment(container, Pos.TOP_LEFT);
        StackPane.setMargin(container, new Insets(12, 0, 0, 12));

        Label hamburger = new Label("☰");
        hamburger.getStyleClass().add("gm-hamburger-btn");

        menuPanel = new VBox(2);
        menuPanel.getStyleClass().add("gm-hamburger-menu");
        menuPanel.setMaxWidth(Region.USE_PREF_SIZE);   // lebar mengikuti item terlebar saja
        menuPanel.setVisible(false);
        menuPanel.setManaged(false);
        menuPanel.getChildren().addAll(
            hamburgerMenuItem("⏸", "Pause", this::showPauseOverlay),
            hamburgerMenuItem("💾", "Save", this::saveGameShortcut),
            hamburgerMenuItem("⚙", "Settings", this::showSettingsPluginsDialog),
            hamburgerMenuItem("⎋", "Exit", this::showExitGameDialog)
        );

        hamburger.setOnMouseClicked(e -> setHamburgerMenuOpen(!menuPanel.isVisible()));

        container.getChildren().addAll(hamburger, menuPanel);
        return container;
    }

    private Label hamburgerMenuItem(String icon, String text, Runnable action) {
        Label item = new Label(icon + "  " + text);
        item.getStyleClass().add("gm-hamburger-item");
        item.setMaxWidth(Double.MAX_VALUE);   // isi lebar panel (panel sendiri sudah ringkas)
        item.setOnMouseClicked(e -> {
            setHamburgerMenuOpen(false);
            if (action != null) action.run();
        });
        return item;
    }

    private void setHamburgerMenuOpen(boolean open) {
        if (menuPanel == null) return;
        menuPanel.setVisible(open);
        menuPanel.setManaged(open);
    }

    // ── State refresh — called after any action that changes game state ──

    // Updates all dynamic parts of the UI without rebuilding the whole layout.
    private void refreshUI() {
        cachedState = bridge.getGameState();
        refreshPlayerCards(cachedState);
        refreshBankStatus();
        refreshLogbook(cachedState);
        refreshSpecialCards(cachedState);
        refreshResourceBar(cachedState.activePlayer());
        refreshBuildRemaining(cachedState.activePlayer());
        refreshPhaseArea(bridge.getTurnPhase());
        maybeAutoSetupMode();
        boardCanvas.redraw(cachedState, currentMode, validIndices, hoveredIndex);
    }

    // Selama fase SETUP, masuk otomatis ke mode build yang tepat (Pos Pantau lalu Pipa)
    // sehingga pemain cukup mengklik titik lalu jalur — tanpa menekan tombol mode dulu.
    private void maybeAutoSetupMode() {
        if (!"SETUP".equals(bridge.getTurnPhase())) return;
        if (bridge.isCurrentPlayerBot()) {
            currentMode  = BuildMode.NONE;
            validIndices = Collections.emptySet();
            hoveredIndex = null;
            return;
        }
        Set<Integer> posts = bridge.getValidWatchPostIntersections();
        if (!posts.isEmpty()) {
            currentMode  = BuildMode.WATCHPOST;
            validIndices = posts;
        } else {
            currentMode  = BuildMode.PIPE;
            validIndices = bridge.getValidPipePaths();
        }
        hoveredIndex = null;
        updateBuildButtonStyles();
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
            enterRobberMode();
        }
    }

    private void enterRobberMode() {
        currentMode  = BuildMode.ROBBER;
        validIndices = validRobberTileIndices();
        hoveredIndex = null;
        showRobberPlacementGuide();
        boardCanvas.redraw(cachedState, currentMode, validIndices, hoveredIndex);
    }

    private void handleExperimentCardPlay(int handIndex) {
        String mode;
        try {
            mode = bridge.beginExperimentCard(handIndex);
        } catch (RuntimeException ex) {
            refreshUI();
            showBoardToast("Gagal memainkan kartu: " + ex.getMessage(), true);
            return;
        }
        if ("KNIGHT".equals(mode)) {
            enterKnightTileMode();
        } else if ("ROAD_BUILDING".equals(mode)) {
            enterRoadBuildingMode();
        } else {
            // Kartu non-interaktif sudah diterapkan di backend.
            refreshUI();
        }
    }

    private void enterKnightTileMode() {
        refreshUI();
        knightCardActive = true;
        currentMode  = BuildMode.ROBBER;
        validIndices = validRobberTileIndices();
        hoveredIndex = null;
        showBoardToast("Kartu Penjaga: klik petak tujuan Nimon Ungu.", false);
        boardCanvas.redraw(cachedState, currentMode, validIndices, hoveredIndex);
    }

    private void enterRoadBuildingMode() {
        refreshUI();
        Set<Integer> valid = bridge.getRoadBuildingValidPaths();
        if (valid.isEmpty()) {
            bridge.cancelExperimentCard();
            showBoardToast("Tidak ada jalur valid untuk Kartu Pembangunan Jalan.", true);
            return;
        }
        roadBuildingActive = true;
        currentMode  = BuildMode.PIPE;
        validIndices = valid;
        hoveredIndex = null;
        showBoardToast("Kartu Pembangunan Jalan: pilih jalur pertama (terhubung jaringanmu).", false);
        boardCanvas.redraw(cachedState, currentMode, validIndices, hoveredIndex);
    }

    private Set<Integer> validRobberTileIndices() {
        Set<Integer> valid = new HashSet<>();
        List<TileRenderDTO> tiles = cachedState.tiles();
        for (int i = 0; i < tiles.size(); i++) {
            if (!tiles.get(i).hasRobber()) valid.add(i);
        }
        return valid;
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

        Integer newHovered = switch (currentMode) {
            case PIPE   -> findNearestPath(mx, my);
            case ROBBER -> findTileAt(mx, my);
            default     -> findNearestIntersection(mx, my);
        };

        if (!Objects.equals(newHovered, hoveredIndex)) {
            hoveredIndex = newHovered;
            boardArea.setCursor(hoveredIndex != null ? Cursor.HAND : Cursor.DEFAULT);
            boardCanvas.redraw(cachedState, currentMode, validIndices, hoveredIndex);
        }
    }

    private void handleMouseClick(MouseEvent e) {
        if (currentMode == BuildMode.NONE || hoveredIndex == null) return;
        int idx = hoveredIndex;
        if (currentMode == BuildMode.ROBBER) {
            TileRenderDTO tile = cachedState.tiles().get(idx);
            boolean knight = knightCardActive;
            knightCardActive = false; // dimatikan sebelum exitBuildMode agar kartu tak dibatalkan
            if (knight) {
                bridge.setKnightTargetTile(tile.coordX(), tile.coordY());
            } else {
                bridge.moveRobber(tile.coordX(), tile.coordY());
            }
            exitBuildMode();
            refreshUI();
            // Lanjut pilih korban pencurian (resource tetap acak di backend).
            // Nimon Ungu baru benar-benar berpindah di papan saat pencurian dikonfirmasi.
            SceneManager.getInstance().showStealCardDialog(this::refreshAfterDialogAction);
            return;
        }
        if (currentMode == BuildMode.PIPE && roadBuildingActive) {
            int chosen = bridge.addRoadBuildingPath(idx);
            if (chosen >= 2) {
                roadBuildingActive = false; // selesai; jangan batalkan saat exitBuildMode
                exitBuildMode();
                refreshUI();
            } else {
                validIndices = bridge.getRoadBuildingValidPaths();
                hoveredIndex = null;
                showBoardToast("Kartu Pembangunan Jalan: pilih jalur kedua (lanjutan jaringanmu).", false);
                boardCanvas.redraw(cachedState, currentMode, validIndices, hoveredIndex);
            }
            return;
        }
        switch (currentMode) {
            case PIPE      -> bridge.buildPipe(idx);
            case WATCHPOST -> bridge.buildWatchPost(idx);
            case LAB       -> bridge.buildLab(idx);
            default        -> { return; }
        }
        exitBuildMode();
        refreshUI();
        // Setelah penempatan SETUP manusia, peserta SETUP berikutnya bisa jadi bot.
        processBotsIfNeeded();
    }

    private void processBotsIfNeeded() {
        if (!bridge.isCurrentPlayerBot()) return;
        String phase = bridge.getTurnPhase();
        if ("SETUP".equals(phase)) {
            scheduleBotSetup();
        } else if ("ROLL_DICE".equals(phase)) {
            scheduleBotTurn();
        } else if ("TRADE_BUILD".equals(phase)) {
            scheduleBotContinue();
        }
    }

    private void scheduleBotContinue() {
        showBoardToast(cachedState.activePlayer().name() + " (Bot) sedang melanjutkan…", false);
        javafx.animation.PauseTransition pause =
            new javafx.animation.PauseTransition(Duration.millis(900));
        pause.setOnFinished(e -> {
            bridge.continueBotTurn();
            refreshUI();
            if (showPendingBotTradeOfferIfNeeded()) {
                return;
            }
            if ("GAME_OVER".equals(bridge.getTurnPhase())) {
                if (timerTimeline != null) timerTimeline.stop();
                SceneManager.getInstance().showGameResult();
            } else if (bridge.isCurrentPlayerBot()) {
                scheduleBotTurn();
            } else {
                handBackToHumanTurn();
            }
        });
        pause.play();
    }

    private void scheduleBotSetup() {
        showBoardToast("Bot sedang menempatkan bangunan awal…", false);
        javafx.animation.PauseTransition pause =
            new javafx.animation.PauseTransition(Duration.millis(700));
        pause.setOnFinished(e -> {
            bridge.runBotSetupPlacement();
            refreshUI();
            processBotsIfNeeded();   // peserta SETUP berikutnya, atau lanjut ke fase ROLL_DICE
        });
        pause.play();
    }

    private void scheduleBotTurn() {
        showBoardToast(cachedState.activePlayer().name() + " (Bot) sedang berpikir…", false);
        javafx.animation.PauseTransition pause =
            new javafx.animation.PauseTransition(Duration.millis(900));
        pause.setOnFinished(e -> {
            bridge.runBotTurn();
            refreshUI();
            if (showPendingBotTradeOfferIfNeeded()) {
                return;
            }
            if ("GAME_OVER".equals(bridge.getTurnPhase())) {
                if (timerTimeline != null) timerTimeline.stop();
                SceneManager.getInstance().showGameResult();
            } else if (bridge.isCurrentPlayerBot()) {
                scheduleBotTurn();          // pemain berikutnya juga bot — lanjutkan
            } else {
                handBackToHumanTurn();      // kembalikan kontrol ke pemain manusia
            }
        });
        pause.play();
    }

    private boolean showPendingBotTradeOfferIfNeeded() {
        BotTradeOfferDTO offer = bridge.getPendingBotTradeOffer();
        if (offer == null) return false;

        TradeStateDTO tradeState = bridge.getTradeState();
        TradePlayerDTO humanDTO = tradeState.allPlayers().stream()
            .filter(p -> p.name().equals(offer.targetName()))
            .findFirst().orElse(null);
        if (humanDTO == null) return false;

        // offered = apa yang bot berikan ke human; requested = apa yang bot minta dari human
        TradeOfferDTO incomingOffer = new TradeOfferDTO(
            offer.offered(), offer.requested(), offer.targetName());

        StackPane[] trcOverlayRef = new StackPane[1];

        TradeResponseController ctrl = new TradeResponseController(
            bridge,
            incomingOffer,
            offer.botName(),                 // tampilkan nama bot di header
            humanDTO,
            tradeState.activeResources(),    // resource bot → cap "I WANT INSTEAD" pada counter form
            action -> {                      // onDone: ACCEPT atau REJECT
                root.getChildren().remove(trcOverlayRef[0]);
                if ("ACCEPT".equals(action)) {
                    bridge.respondToBotTradeOffer(true);
                    bridge.continueBotTurn();  // bot lanjut setelah accept
                } else {
                    bridge.respondToBotTradeOffer(false);
                    bridge.endTurn();          // akhiri giliran bot supaya tidak spam
                }
                finishBotStepAfterDialog();
            },
            counterBack -> {                 // onCounter: human mengajukan counter ke bot
                root.getChildren().remove(trcOverlayRef[0]);
                bridge.respondToBotTradeCounter(counterBack); // bot evaluasi & eksekusi jika accept
                bridge.continueBotTurn();    // bot lanjut — bisa counter balik atau akhiri giliran
                finishBotStepAfterDialog();
            }
        );

        trcOverlayRef[0] = ctrl.getOverlay();
        root.getChildren().add(trcOverlayRef[0]);
        return true;
    }

    private void finishBotStepAfterDialog() {
        refreshUI();
        if (showPendingBotTradeOfferIfNeeded()) {
            return;
        }
        if ("GAME_OVER".equals(bridge.getTurnPhase())) {
            if (timerTimeline != null) timerTimeline.stop();
            SceneManager.getInstance().showGameResult();
        } else if (bridge.isCurrentPlayerBot()) {
            scheduleBotTurn();
        } else {
            handBackToHumanTurn();
        }
    }

    private void handBackToHumanTurn() {
        if (timerTimeline != null) timerTimeline.stop();
        javafx.animation.FadeTransition ft =
            new javafx.animation.FadeTransition(Duration.millis(280), root);
        ft.setFromValue(1.0);
        ft.setToValue(0.0);
        ft.setOnFinished(ev -> SceneManager.getInstance().showTurnTransition());
        ft.play();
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

    // Mengembalikan index tile valid (robber mode) yang mengandung titik (mx, my).
    private Integer findTileAt(double mx, double my) {
        List<TileRenderDTO> tiles = cachedState.tiles();
        for (Integer idx : validIndices) {
            if (idx == null || idx < 0 || idx >= tiles.size()) continue;
            TileRenderDTO t = tiles.get(idx);
            if (boardCanvas.getLayout().containsPoint(t.px(), t.py(), mx, my)) {
                return idx;
            }
        }
        return null;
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
        if (knightCardActive || roadBuildingActive) {
            bridge.cancelExperimentCard();
            knightCardActive   = false;
            roadBuildingActive = false;
        }
        clearRobberPlacementGuide();
        currentMode  = BuildMode.NONE;
        validIndices = Collections.emptySet();
        hoveredIndex = null;
        boardArea.setCursor(Cursor.DEFAULT);
        updateBuildButtonStyles();
        boardCanvas.redraw(cachedState, currentMode, validIndices, hoveredIndex);
    }

    private void showRobberPlacementGuide() {
        clearRobberPlacementGuide();
        if (boardArea == null || cachedState == null || validIndices.isEmpty()) {
            return;
        }

        robberGuideLayer = new Pane();
        robberGuideLayer.setMouseTransparent(true);
        robberGuideLayer.setPrefSize(BoardCanvas.canvasWidth(), BoardCanvas.canvasHeight());
        robberGuideLayer.setMinSize(BoardCanvas.canvasWidth(), BoardCanvas.canvasHeight());
        robberGuideLayer.setMaxSize(BoardCanvas.canvasWidth(), BoardCanvas.canvasHeight());

        List<TileRenderDTO> tiles = cachedState.tiles();
        for (Integer idx : validIndices) {
            if (idx == null || idx < 0 || idx >= tiles.size()) continue;
            TileRenderDTO tile = tiles.get(idx);
            Circle ring = new Circle(tile.px(), tile.py(), 21);
            ring.setFill(Color.TRANSPARENT);
            ring.setStroke(Color.rgb(255, 222, 48, 0.92));
            ring.setStrokeWidth(3.0);
            ring.setMouseTransparent(true);

            Circle glow = new Circle(tile.px(), tile.py(), 30);
            glow.setFill(Color.rgb(255, 222, 48, 0.12));
            glow.setStroke(Color.rgb(255, 222, 48, 0.38));
            glow.setStrokeWidth(1.0);
            glow.setMouseTransparent(true);

            robberGuideLayer.getChildren().addAll(glow, ring);

            ScaleTransition pulseRing = pulsingScale(ring, 1.0, 1.22, 760);
            ScaleTransition pulseGlow = pulsingScale(glow, 0.96, 1.14, 760);
            robberGuidePulses.add(pulseRing);
            robberGuidePulses.add(pulseGlow);
            pulseRing.play();
            pulseGlow.play();
        }

        robberGuideBanner = new Label("Pilih tile tujuan Nimon Ungu");
        robberGuideBanner.setMouseTransparent(true);
        robberGuideBanner.setStyle(
            "-fx-font-family: 'Exo2'; -fx-font-size: 13px; -fx-font-weight: 800; " +
            "-fx-text-fill: #0B1A2E; -fx-background-color: rgba(255,222,48,0.94); " +
            "-fx-background-radius: 8; -fx-padding: 10 16 10 16; " +
            "-fx-effect: dropshadow(gaussian,rgba(0,0,0,0.55),18,0.35,0,4);"
        );
        StackPane.setAlignment(robberGuideBanner, Pos.TOP_CENTER);
        StackPane.setMargin(robberGuideBanner, new Insets(20, 0, 0, 0));

        boardArea.getChildren().addAll(robberGuideLayer, robberGuideBanner);
    }

    private ScaleTransition pulsingScale(javafx.scene.Node node, double from, double to, double millis) {
        ScaleTransition pulse = new ScaleTransition(Duration.millis(millis), node);
        pulse.setFromX(from);
        pulse.setFromY(from);
        pulse.setToX(to);
        pulse.setToY(to);
        pulse.setAutoReverse(true);
        pulse.setCycleCount(Timeline.INDEFINITE);
        return pulse;
    }

    private void clearRobberPlacementGuide() {
        for (ScaleTransition pulse : robberGuidePulses) {
            pulse.stop();
        }
        robberGuidePulses.clear();
        if (boardArea != null) {
            if (robberGuideLayer != null) boardArea.getChildren().remove(robberGuideLayer);
            if (robberGuideBanner != null) boardArea.getChildren().remove(robberGuideBanner);
        }
        robberGuideLayer = null;
        robberGuideBanner = null;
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

        panel.getChildren().addAll(teamLabel, playerCardsBox, buildSpecialCardsRow(state), buildBankStatus(state), buildLogbook(state));
        return panel;
    }

    // ── Special Cards panel ───────────────────────────────────────────────
    // Jalan Terpanjang dan Pasukan Terbesar ditampilkan di sini.
    // Holder null berarti kartu masih di bank (belum ada yang memenuhi syarat minimal).

    private HBox buildSpecialCardsRow(GameStateDTO state) {
        HBox row = new HBox(12);
        row.setAlignment(Pos.CENTER_LEFT);
        row.setPadding(new Insets(5, 14, 5, 14));

        longestRoadLabel = new Label();
        largestArmyLabel = new Label();
        refreshSpecialCardLabels(state.longestRoadHolder(), state.largestArmyHolder());

        Label roadIcon = new Label("🛣");
        roadIcon.setStyle("-fx-font-size: 12px;");
        Label armyIcon = new Label("⚔");
        armyIcon.setStyle("-fx-font-size: 12px;");

        HBox roadItem = new HBox(4, roadIcon, longestRoadLabel);
        roadItem.setAlignment(Pos.CENTER_LEFT);
        HBox armyItem = new HBox(4, armyIcon, largestArmyLabel);
        armyItem.setAlignment(Pos.CENTER_LEFT);

        row.getChildren().addAll(roadItem, armyItem);
        return row;
    }

    private void refreshSpecialCards(GameStateDTO state) {
        refreshSpecialCardLabels(state.longestRoadHolder(), state.largestArmyHolder());
    }

    private void refreshSpecialCardLabels(String longestHolder, String largestHolder) {
        applySpecialLabel(longestRoadLabel, longestHolder);
        applySpecialLabel(largestArmyLabel, largestHolder);
    }

    private void applySpecialLabel(Label lbl, String holder) {
        if (lbl == null) return;
        if (holder != null) {
            lbl.setText(holder);
            lbl.setStyle("-fx-font-family: 'Exo2'; -fx-font-size: 11px; " +
                "-fx-font-weight: 700; -fx-text-fill: #E8C42A;");
        } else {
            lbl.setText("—");
            lbl.setStyle("-fx-font-family: 'Exo2'; -fx-font-size: 11px; " +
                "-fx-text-fill: #3A5070;");
        }
    }

    // ── Bank status ───────────────────────────────────────────────────────
    // Jumlah resource tiap tipe yang tersisa di Bank — di bawah status pemain, di atas logbook.

    private VBox buildBankStatus(GameStateDTO state) {
        VBox box = new VBox(6);
        box.setPadding(new Insets(4, 14, 10, 14));

        Label title = new Label("BANK");
        title.getStyleClass().add("gm-section-title");
        title.setPadding(new Insets(0, 0, 2, 0));

        HBox row = new HBox(6);
        row.setAlignment(Pos.CENTER_LEFT);

        String[] types  = {"WOOD", "BRICK", "WHEAT", "IRON", "BANANA"};
        String[] labels = {"WOOD", "BRICK", "WHEAT", "ORE",  "BANANA"};
        bankCountLabels.clear();
        bankCellNodes.clear();
        Map<String, Integer> bank = bridge.getBankResources();
        for (int i = 0; i < types.length; i++) {
            int count = bank.getOrDefault(types[i], 0);
            Label countLabel = new Label(String.valueOf(count));
            countLabel.getStyleClass().add("gm-bank-count");
            bankCountLabels.put(types[i], countLabel);

            Label nameLabel = new Label(labels[i]);
            nameLabel.getStyleClass().add("gm-bank-name");

            VBox cell = new VBox(0, countLabel, nameLabel);
            cell.setAlignment(Pos.CENTER);
            HBox.setHgrow(cell, Priority.ALWAYS);
            cell.setMaxWidth(Double.MAX_VALUE);
            bankCellNodes.put(types[i], cell);
            row.getChildren().add(cell);
        }

        box.getChildren().addAll(title, row);
        return box;
    }

    private void finishRollWithPopup(int d1, int d2, Map<String, Map<String, Integer>> beforeResources) {
        Map<String, Map<String, Integer>> resourceGains =
            resourceGains(beforeResources, snapshotPlayerResources());
        refreshUI();
        String phase = bridge.getTurnPhase();
        boolean needsFollowUp = "DISCARD".equals(phase) || "ROBBER_MOVE".equals(phase);
        String caption = (d1 + d2 == 7) ? "Dadu 7" : null;
        if (needsFollowUp) {
            showDicePopup(d1, d2, caption, this::showPhaseDialogIfNeeded);
        } else {
            showDicePopup(d1, d2, caption, () -> animateProductionCards(resourceGains));
        }
    }

    private void refreshBankStatus() {
        Map<String, Integer> bank = bridge.getBankResources();
        for (Map.Entry<String, Label> e : bankCountLabels.entrySet()) {
            e.getValue().setText(String.valueOf(bank.getOrDefault(e.getKey(), 0)));
        }
    }

    private void refreshPlayerCards(GameStateDTO state) {
        populatePlayerCards(state);
    }

    private void populatePlayerCards(GameStateDTO state) {
        playerCardsBox.getChildren().clear();
        playerCardNodes.clear();
        for (PlayerSummaryDTO player : state.players()) {
            VBox card = buildPlayerCard(player);
            playerCardNodes.put(player.name(), card);
            playerCardsBox.getChildren().add(card);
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

        HBox badges = new HBox(3);
        badges.setAlignment(Pos.CENTER_RIGHT);
        if (player.name().equals(cachedState.longestRoadHolder())) {
            Label road = new Label("🛣");
            road.setStyle("-fx-font-size: 11px;");
            badges.getChildren().add(road);
        }
        if (player.name().equals(cachedState.largestArmyHolder())) {
            Label army = new Label("⚔");
            army.setStyle("-fx-font-size: 11px;");
            badges.getChildren().add(army);
        }

        Label vp = new Label(player.publicVictoryPoints() + " VP");
        vp.getStyleClass().add("gm-vp-badge");
        nameRow.getChildren().addAll(dot, name, badges, vp);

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
            l.getStyleClass().add(logEntryStyle(entry));
            l.setMaxWidth(242);
            logEntryBox.getChildren().add(l);
        }
    }

    private void refreshLogbook(GameStateDTO state) {
        populateLogbook(state.logbook());
    }

    private String logEntryStyle(String entry) {
        String text = entry == null ? "" : entry.toLowerCase();
        if (text.contains("[error]") || text.contains("gagal") || text.contains("failed") || text.contains("habis")) {
            return "gm-log-entry-danger";
        }
        if (text.contains("[victory]") || text.contains("menang") || text.contains("kemenangan") || text.contains("win game")) {
            return "gm-log-entry-victory";
        }
        if (text.contains("[dice]") || text.contains("dadu") || text.contains("rolled")) {
            return "gm-log-entry-roll";
        }
        if (text.contains("[resource]") || text.contains("produksi") || text.contains("resource awal") || text.contains("received")
                || text.contains("menerima")) {
            return "gm-log-entry-resource";
        }
        if (text.contains("[build]") || text.contains("[setup]") || text.contains("membangun") || text.contains("menempatkan") || text.contains("upgrade")
                || text.contains("laboratorium") || text.contains("built")) {
            return "gm-log-entry-build";
        }
        if (text.contains("[trade]") || text.contains("perdagangan") || text.contains("trade")) {
            return "gm-log-entry-trade";
        }
        if (text.contains("[card]") || text.contains("[plugin]") || text.contains("kartu") || text.contains("card") || text.contains("plugin")) {
            return "gm-log-entry-card";
        }
        if (text.contains("[robber]") || text.contains("[steal]") || text.contains("[discard]")
                || text.contains("nimon") || text.contains("mencuri") || text.contains("steal")
                || text.contains("stole") || text.contains("membuang") || text.contains("discard")) {
            return "gm-log-entry-event";
        }
        if (text.contains("[save]") || text.contains("[load]") || text.contains("[map]") || text.contains("[system]")
                || text.contains("disimpan") || text.contains("dimuat") || text.contains("save")
                || text.contains("load") || text.contains("map")) {
            return "gm-log-entry-system";
        }
        return "gm-log-entry-default";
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

        resourceCardNodes.clear();
        for (int i = 0; i < types.length; i++) {
            int count = active.resources().getOrDefault(types[i], 0);
            Label countLabel = new Label(String.valueOf(count));
            resourceCountLabels.put(types[i], countLabel);
            StackPane card = buildResourceCard(types[i], labels[i], count, countLabel);
            resourceCardNodes.put(types[i], card);
            bar.getChildren().add(card);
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
        btnEndTurn = new Label("END TURN");
        btnEndTurn.getStyleClass().add("gm-btn-end-turn");
        btnEndTurn.setOnMouseClicked(e -> attemptEndTurn());
        
        btnBackToResults = new Label("◀ BACK TO RESULTS");
        btnBackToResults.getStyleClass().add("gm-btn-end-turn");
        btnBackToResults.setVisible(false);
        btnBackToResults.setManaged(false);
        btnBackToResults.setOnMouseClicked(e -> {
            if (timerTimeline != null) timerTimeline.stop();
            SceneManager.getInstance().showGameResult();
        });

        area.getChildren().addAll(rollDiceArea, tradeBuildArea, sep, timerBox, btnEndTurn, btnBackToResults);

        refreshPhaseArea(bridge.getTurnPhase());
        return area;
    }

    private void attemptEndTurn() {
        String phase = bridge.getTurnPhase();
        if (!"TRADE_BUILD".equals(phase) && !"END_TURN".equals(phase)) {
            String msg = switch (phase) {
                case "SETUP"     -> "Selesaikan penempatan awal (Pos Pantau & Pipa) dulu sebelum mengakhiri giliran.";
                case "ROLL_DICE" -> "Lempar dadu dulu sebelum mengakhiri giliran.";
                default          -> "Belum bisa mengakhiri giliran sekarang.";
            };
            showBoardToast(msg, true);
            return;
        }
        exitBuildMode();
        bridge.endTurn();
        // Fade out then switch to turn transition screen
        javafx.animation.FadeTransition ft =
            new javafx.animation.FadeTransition(javafx.util.Duration.millis(280), root);
        ft.setFromValue(1.0);
        ft.setToValue(0.0);
        ft.setOnFinished(ev -> SceneManager.getInstance().showTurnTransition());
        ft.play();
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
            Map<String, Map<String, Integer>> beforeResources = snapshotPlayerResources();
            int result = bridge.rollDice(dieVal1, dieVal2);
            System.out.println("[GameController] Rolled: " + dieVal1 + "+" + dieVal2 + " = " + result);
            finishRollWithPopup(dieVal1, dieVal2, beforeResources);
        });

        Label btnRollRandom = new Label("⟳  RANDOM");
        btnRollRandom.getStyleClass().add("gm-btn-roll-random");
        btnRollRandom.setOnMouseClicked(e -> {
            int d1 = 1 + (int)(Math.random() * 6);
            int d2 = 1 + (int)(Math.random() * 6);
            dieVal1 = d1; dieVal2 = d2;
            dieDisplay1.setText(String.valueOf(d1));
            dieDisplay2.setText(String.valueOf(d2));
            Map<String, Map<String, Integer>> beforeResources = snapshotPlayerResources();
            int result = bridge.rollDice(d1, d2);
            System.out.println("[GameController] Random roll: " + d1 + "+" + d2 + " = " + result);
            finishRollWithPopup(d1, d2, beforeResources);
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

        // Label sisa stok di bawah tiap tombol bangun (tombol jadi memanjang ke bawah).
        remPipe = makeBuildRemainingLabel();
        remPost = makeBuildRemainingLabel();
        remLab  = makeBuildRemainingLabel();

        // Tombol beli Kartu Temuan — diletakkan sebaris dengan tombol bangunan.
        Label btnBuyCard = new Label("🃏 Card");
        btnBuyCard.getStyleClass().add("gm-btn-build");
        btnBuyCard.setOnMouseClicked(e -> buyExperimentCardShortcut());

        HBox buildBtns = new HBox(6,
            buildBtnColumn(btnPipe, remPipe),
            buildBtnColumn(btnPost, remPost),
            buildBtnColumn(btnLab,  remLab),
            btnBuyCard);
        buildBtns.setAlignment(Pos.TOP_CENTER);

        if (cachedState != null) refreshBuildRemaining(cachedState.activePlayer());

        VBox buildGroup = new VBox(4, buildLabel, buildBtns);
        buildGroup.setAlignment(Pos.CENTER);

        Rectangle divider = new Rectangle(1, 40);
        divider.setFill(Color.rgb(26, 41, 64));

        // Icon action buttons
        HBox iconBtns = new HBox(8);
        iconBtns.setAlignment(Pos.CENTER);

        // Save, Settings, dan Exit dipindahkan ke menu hamburger di pojok kiri atas
        // agar panel bawah tidak terlalu penuh.
        iconBtns.getChildren().addAll(
            iconButton("⇄",  "Trade", () -> {
                if ("TRADE_BUILD".equals(bridge.getTurnPhase())) openTradeDialog();
            }),
            iconButton("🃏", "Cards", () -> SceneManager.getInstance().showExperimentCardsDialog(this::handleExperimentCardPlay)),
            iconButton("📋", "Cost", this::showCostReference),
            iconButton("🏆", "Declare", this::onDeclareVictory)
        );

        box.getChildren().addAll(buildGroup, divider, iconBtns);
        return box;
    }

    private void onDeclareVictory() {
        if (bridge.getVictoryDeclaration() == null) {
            showBoardToast("Poin Prestasi belum mencukupi untuk mendeklarasikan kemenangan.", true);
            return;
        }
        SceneManager.getInstance().showVictoryDeclaration();
    }

    private void openTradeDialog() {
        TradeController dialog = new TradeController(bridge, result -> {
            root.getChildren().remove(root.getChildren().size() - 1);
            if (result != null) {
                animateTradeCards(result);
            }
            refreshUI();
        });
        root.getChildren().add(dialog.getOverlay());
    }

    private Label makeBuildBtn(String text, BuildMode mode) {
        Label btn = new Label(text);
        btn.setOnMouseClicked(e -> {
            String phase = bridge.getTurnPhase();
            // Build aktif saat fase TRADE_BUILD, juga saat SETUP (penempatan awal interaktif).
            if (!"TRADE_BUILD".equals(phase) && !"SETUP".equals(phase)) return;
            enterOrToggleBuildMode(mode);
        });
        return btn;
    }

    // Label kecil sisa stok bangunan yang ditempel di bawah tombol bangun.
    private Label makeBuildRemainingLabel() {
        Label l = new Label("—");
        l.getStyleClass().add("gm-build-remaining");
        return l;
    }

    // Susun tombol bangun di atas label sisa stok-nya, sehingga tombol memanjang ke bawah.
    private VBox buildBtnColumn(Label btn, Label remaining) {
        VBox col = new VBox(2, btn, remaining);
        col.setAlignment(Pos.TOP_CENTER);
        return col;
    }

    // Perbarui angka sisa stok bangunan pemain aktif di bawah masing-masing tombol.
    private void refreshBuildRemaining(ActivePlayerDTO active) {
        if (remPipe == null || active == null) return;
        remPipe.setText("Sisa: " + active.pipesRemaining());
        remPost.setText("Sisa: " + active.watchPostsRemaining());
        remLab.setText("Sisa: " + active.labsRemaining());
    }

    // action boleh null untuk tombol yang belum punya aksi.
    private VBox iconButton(String icon, String tooltip, Runnable action) {
        VBox btn = new VBox(2);
        btn.setAlignment(Pos.CENTER);
        btn.getStyleClass().add("gm-icon-btn");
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

    // Beli Kartu Temuan langsung dari panel bawah (biaya 1 Pisang, 1 Bijih, 1 Gandum).
    private void buyExperimentCardShortcut() {
        if (!"TRADE_BUILD".equals(bridge.getTurnPhase())) return;
        try {
            bridge.buyExperimentCard();
            refreshUI();
            showBoardToast("Kartu Temuan dibeli", false);
        } catch (RuntimeException ex) {
            showBoardToast(ex.getMessage(), true);
        }
    }

    // ── Cost reference ────────────────────────────────────────────────────
    // Menampilkan gambar referensi biaya (asset cost_reference.png) sebagai overlay modal.

    private void showCostReference() {
        var url = getClass().getResource("/assets/images/cost_reference.png");
        if (url == null) {
            showBoardToast("Gambar cost reference tidak ditemukan.", true);
            return;
        }

        StackPane backdrop = new StackPane();
        backdrop.getStyleClass().add("dlg-backdrop");
        backdrop.setAlignment(Pos.CENTER);

        ImageView iv = new ImageView(new Image(url.toExternalForm(), false));
        iv.setPreserveRatio(true);
        iv.setFitHeight(560);
        iv.setFitWidth(900);

        Label close = new Label("×");
        close.getStyleClass().add("dlg-close");

        StackPane card = new StackPane(iv, close);
        card.getStyleClass().add("dlg-modal");
        card.setPadding(new Insets(16));
        card.setMaxSize(Region.USE_PREF_SIZE, Region.USE_PREF_SIZE);
        StackPane.setAlignment(close, Pos.TOP_RIGHT);

        Runnable dismiss = () -> root.getChildren().remove(backdrop);
        close.setOnMouseClicked(e -> dismiss.run());
        // Klik area gelap di luar kartu menutup overlay; klik kartu tidak.
        backdrop.setOnMouseClicked(e -> { if (e.getTarget() == backdrop) dismiss.run(); });

        backdrop.getChildren().add(card);
        root.getChildren().add(backdrop);
    }

    private static final String[] ANIM_TYPES = {"WOOD", "BRICK", "WHEAT", "IRON", "BANANA"};
    private static final int    MAX_CARDS_PER_TYPE = 4;
    private static final double FLY_W = 38, FLY_H = 52;

    private void animateTradeCards(TradeResultDTO result) {
        if (result == null) return;
        for (String key : ANIM_TYPES) {
            int received = result.received().getOrDefault(key, 0);
            int given    = result.given().getOrDefault(key, 0);
            Point2D playerPt = centerInRoot(resourceCardNodes.get(key));
            Point2D otherPt  = tradePartnerPoint(result, key);
            // Diterima: lawan/bank → deck pemain.
            flyCards(key, received, otherPt, playerPt);
            // Diberikan: deck pemain → lawan/bank.
            flyCards(key, given, playerPt, otherPt);
        }
    }

    private Map<String, Map<String, Integer>> snapshotPlayerResources() {
        Map<String, Map<String, Integer>> snapshot = new LinkedHashMap<>();
        if (cachedState == null) return snapshot;

        TradeStateDTO tradeState = bridge.getTradeState();
        snapshot.put(cachedState.activePlayer().name(), new LinkedHashMap<>(tradeState.activeResources()));
        for (TradePlayerDTO player : tradeState.allPlayers()) {
            snapshot.put(player.name(), new LinkedHashMap<>(player.resources()));
        }
        return snapshot;
    }

    private Map<String, Map<String, Integer>> resourceGains(
            Map<String, Map<String, Integer>> before,
            Map<String, Map<String, Integer>> after) {
        Map<String, Map<String, Integer>> gains = new LinkedHashMap<>();
        if (before == null || before.isEmpty() || after == null || after.isEmpty()) return gains;

        for (Map.Entry<String, Map<String, Integer>> playerEntry : after.entrySet()) {
            String playerName = playerEntry.getKey();
            Map<String, Integer> previous = before.getOrDefault(playerName, Collections.emptyMap());
            Map<String, Integer> current = playerEntry.getValue();
            Map<String, Integer> playerGains = new LinkedHashMap<>();
            for (String key : ANIM_TYPES) {
                int gained = current.getOrDefault(key, 0) - previous.getOrDefault(key, 0);
                if (gained > 0) {
                    playerGains.put(key, gained);
                }
            }
            if (!playerGains.isEmpty()) {
                gains.put(playerName, playerGains);
            }
        }
        return gains;
    }

    private void animateProductionCards(Map<String, Map<String, Integer>> gains) {
        if (gains == null || gains.isEmpty()) return;

        Platform.runLater(() -> {
            int batch = 0;
            for (Map.Entry<String, Map<String, Integer>> playerEntry : gains.entrySet()) {
                String playerName = playerEntry.getKey();
                Point2D to = centerInRoot(playerCardNodes.get(playerName));
                if (to == null) continue;

                for (String key : ANIM_TYPES) {
                    int gained = playerEntry.getValue().getOrDefault(key, 0);
                    if (gained <= 0) continue;

                    Point2D from = centerInRoot(bankCellNodes.get(key));
                    flyCards(key, gained, from, to, batch * 120);
                    batch++;
                }
            }
        });
    }

    // Titik sumber/tujuan di sisi lawan transaksi: bank (maritime) atau kartu pemain lawan.
    private Point2D tradePartnerPoint(TradeResultDTO result, String key) {
        if (result.maritime()) {
            return centerInRoot(bankCellNodes.get(key));
        }
        Point2D p = centerInRoot(playerCardNodes.get(result.targetName()));
        return p != null ? p : centerInRoot(bankCellNodes.get(key));
    }

    // Pusat sebuah node dalam koordinat lokal `root`. null bila node tidak ada/belum tampil.
    private Point2D centerInRoot(javafx.scene.Node node) {
        if (node == null || node.getScene() == null) return null;
        Bounds b = node.localToScene(node.getBoundsInLocal());
        return root.sceneToLocal(b.getMinX() + b.getWidth() / 2.0,
                                 b.getMinY() + b.getHeight() / 2.0);
    }

    private void flyCards(String key, int amount, Point2D from, Point2D to) {
        flyCards(key, amount, from, to, 0);
    }

    private void flyCards(String key, int amount, Point2D from, Point2D to, int delayBaseMs) {
        if (amount <= 0 || from == null || to == null) return;
        Image img = cardImages.get(key);
        if (img == null) return;
        int count = Math.min(amount, MAX_CARDS_PER_TYPE);
        for (int i = 0; i < count; i++) {
            flyOneCard(img, from, to, delayBaseMs + i * 90);
        }
    }

    private void flyOneCard(Image img, Point2D from, Point2D to, int delayMs) {
        ImageView iv = new ImageView(img);
        iv.setFitWidth(FLY_W);
        iv.setFitHeight(FLY_H);
        iv.setPreserveRatio(false);
        iv.setManaged(false);
        iv.setMouseTransparent(true);
        iv.setEffect(new javafx.scene.effect.DropShadow(10, Color.rgb(0, 0, 0, 0.55)));
        iv.relocate(from.getX() - FLY_W / 2.0, from.getY() - FLY_H / 2.0);
        iv.setOpacity(0);
        root.getChildren().add(iv);

        javafx.animation.TranslateTransition move =
            new javafx.animation.TranslateTransition(Duration.millis(640), iv);
        move.setFromX(0);
        move.setFromY(0);
        move.setToX(to.getX() - from.getX());
        move.setToY(to.getY() - from.getY());
        move.setInterpolator(javafx.animation.Interpolator.EASE_BOTH);

        javafx.animation.FadeTransition fadeIn =
            new javafx.animation.FadeTransition(Duration.millis(150), iv);
        fadeIn.setFromValue(0);
        fadeIn.setToValue(1);

        javafx.animation.FadeTransition fadeOut =
            new javafx.animation.FadeTransition(Duration.millis(200), iv);
        fadeOut.setFromValue(1);
        fadeOut.setToValue(0);
        fadeOut.setDelay(Duration.millis(440));

        javafx.animation.ParallelTransition pt =
            new javafx.animation.ParallelTransition(move, fadeIn, fadeOut);
        pt.setDelay(Duration.millis(delayMs));
        pt.setOnFinished(e -> root.getChildren().remove(iv));
        pt.play();
    }

    private void saveGameShortcut() {
        File selectedFile = chooseSaveFile();
        if (selectedFile == null) {
            return;
        }

        try {
            String savedPath = saveCurrentGameTo(selectedFile);
            showBoardToast("Game saved\n" + savedPath, false);
        } catch (RuntimeException ex) {
            showBoardToast("Save failed\n" + ex.getMessage(), true);
        }
    }

    private File chooseSaveFile() {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Save Current Game");
        chooser.getExtensionFilters().add(
            new FileChooser.ExtensionFilter("Banana Republic Save", "*.json")
        );
        chooser.setInitialFileName("banana-republic-save.json");

        File selectedFile = chooser.showSaveDialog(SceneManager.getInstance().getStage());
        if (selectedFile == null) {
            return null;
        }
        
        return withJsonExtension(selectedFile);
    }
    
    private String saveCurrentGameTo(File saveFile) {
        return bridge.saveCurrentGame(saveFile.getAbsolutePath());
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

    private void showPauseOverlay() {
        exitBuildMode();
        // Pause both the display timeline and the backend timer
        if (timerTimeline != null) timerTimeline.pause();
        bridge.pauseTimer();

        StackPane overlay = new StackPane();
        overlay.setStyle(
            "-fx-background-color: rgba(4,9,18,0.82);"
        );
        overlay.setPrefSize(root.getWidth(), root.getHeight());

        VBox dialog = new VBox(14);
        dialog.setAlignment(Pos.CENTER);
        dialog.setMaxWidth(320);
        dialog.setStyle(
            "-fx-background-color: #080F1E;" +
            "-fx-background-radius: 8;" +
            "-fx-border-color: rgba(74,158,219,0.25);" +
            "-fx-border-width: 1;" +
            "-fx-border-radius: 8;" +
            "-fx-padding: 36 40 36 40;" +
            "-fx-effect: dropshadow(gaussian,rgba(0,0,0,0.8),30,0.5,0,8);"
        );

        Label icon = new Label("⏸");
        icon.setStyle("-fx-font-size: 32px;");

        Label title = new Label("GAME PAUSED");
        title.setStyle(
            "-fx-font-family: 'Orbitron'; -fx-font-size: 20px; -fx-font-weight: 700;" +
            "-fx-text-fill: #E8C42A;" +
            "-fx-effect: dropshadow(gaussian,rgba(232,196,42,0.5),10,0.4,0,0);"
        );

        // Separator
        javafx.scene.shape.Rectangle sep = new javafx.scene.shape.Rectangle(200, 1);
        sep.setFill(javafx.scene.paint.Color.rgb(26, 41, 64));

        // Resume button
        Label btnResume = new Label("▶  RESUME");
        btnResume.setStyle(
            "-fx-font-family: 'Exo2'; -fx-font-size: 13px; -fx-font-weight: 700;" +
            "-fx-text-fill: #0B1A2E; -fx-background-color: #E8C42A;" +
            "-fx-background-radius: 4; -fx-padding: 11 0 11 0;" +
            "-fx-cursor: hand; -fx-alignment: center;" +
            "-fx-effect: dropshadow(gaussian,rgba(232,196,42,0.4),10,0.3,0,2);"
        );
        btnResume.setPrefWidth(240);
        btnResume.setMaxWidth(240);
        btnResume.setOnMouseClicked(e -> {
            root.getChildren().remove(overlay);
            bridge.resumeTimer();
            if (timerTimeline != null) timerTimeline.play();
        });

        dialog.getChildren().addAll(icon, title, sep, btnResume);
        overlay.getChildren().add(dialog);

        // Click outside dialog to resume
        overlay.setOnMouseClicked(e -> {
            if (e.getTarget() == overlay) {
                root.getChildren().remove(overlay);
                bridge.resumeTimer();
                if (timerTimeline != null) timerTimeline.play();
            }
        });

        root.getChildren().add(overlay);
    }

    private void showExitGameDialog() {
        exitBuildMode();

        StackPane overlay = new StackPane();
        overlay.getStyleClass().add("gm-exit-overlay");
        overlay.setPrefSize(root.getWidth(), root.getHeight());

        VBox dialog = new VBox(14);
        dialog.getStyleClass().add("gm-exit-dialog");
        dialog.setAlignment(Pos.CENTER);
        dialog.setMaxWidth(580);

        Label icon = new Label("⎋");
        icon.getStyleClass().add("gm-exit-icon");

        Label title = new Label("Exit Current Game?");
        title.getStyleClass().add("gm-exit-title");

        Label message = new Label("Choose whether to save your current game before returning to the main menu.");
        message.getStyleClass().add("gm-exit-message");
        message.setWrapText(true);
        message.setMaxWidth(430);

        Label status = new Label("");
        status.getStyleClass().add("gm-exit-status");
        status.setVisible(false);
        status.setManaged(false);
        status.setWrapText(true);
        status.setMaxWidth(340);

        HBox actions = new HBox(10);
        actions.setAlignment(Pos.CENTER);

        Label saveExit = exitDialogButton("SAVE & EXIT", "gm-exit-btn-primary");
        saveExit.setOnMouseClicked(e -> {
            File saveFile = chooseSaveFile();
            if (saveFile == null) {
                return;
            }
            try {
                saveCurrentGameTo(saveFile);
                SceneManager.getInstance().showMainMenu();
            } catch (RuntimeException ex) {
                status.setText("Save failed: " + ex.getMessage());
                status.setVisible(true);
                status.setManaged(true);
            }
        });

        Label exitNoSave = exitDialogButton("EXIT WITHOUT SAVING", "gm-exit-btn-danger");
        exitNoSave.setOnMouseClicked(e -> SceneManager.getInstance().showMainMenu());

        Label cancel = exitDialogButton("CANCEL", "gm-exit-btn-secondary");
        cancel.setOnMouseClicked(e -> root.getChildren().remove(overlay));

        actions.getChildren().addAll(saveExit, exitNoSave, cancel);
        dialog.getChildren().addAll(icon, title, message, status, actions);
        overlay.getChildren().add(dialog);

        root.getChildren().add(overlay);
    }

    private Label exitDialogButton(String text, String styleClass) {
        Label button = new Label(text);
        button.getStyleClass().add(styleClass);
        button.setAlignment(Pos.CENTER);
        double width = text.length() > 12 ? 190 : 145;
        button.setMinWidth(width);
        button.setPrefWidth(width);
        return button;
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
        boolean bot = bridge.isCurrentPlayerBot();
        boolean isRollPhase = "ROLL_DICE".equals(phase) && !bot;
        // Build area juga tampil saat SETUP agar pemain bisa menempatkan Pos Pantau & Pipa awal.
        boolean isBuildPhase = ("TRADE_BUILD".equals(phase) || "SETUP".equals(phase)) && !bot;
        rollDiceArea.setVisible(isRollPhase);
        rollDiceArea.setManaged(isRollPhase);
        tradeBuildArea.setVisible(isBuildPhase);
        tradeBuildArea.setManaged(isBuildPhase);

        boolean gameOver = "GAME_OVER".equals(phase);
        if (btnEndTurn != null) {
            btnEndTurn.setVisible(!gameOver);
            btnEndTurn.setManaged(!gameOver);
        }
        if (btnBackToResults != null) {
            btnBackToResults.setVisible(gameOver);
            btnBackToResults.setManaged(gameOver);
        }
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
            // Timer habis saat giliran build → akhiri giliran & tampilkan Transisi Turn.
            if (remaining <= 0 && "TRADE_BUILD".equals(bridge.getTurnPhase())) {
                onTimerExpired();
            }
        }));
        timerTimeline.setCycleCount(Timeline.INDEFINITE);
        timerTimeline.play();
    }

    private void onTimerExpired() {
        if (timerTimeline != null) timerTimeline.stop();
        exitBuildMode();
        bridge.endTurn();
        javafx.animation.FadeTransition ft =
            new javafx.animation.FadeTransition(Duration.millis(280), root);
        ft.setFromValue(1.0);
        ft.setToValue(0.0);
        ft.setOnFinished(ev -> SceneManager.getInstance().showTurnTransition());
        ft.play();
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
        showDicePopup(d1, d2, null);
    }

    private void showDicePopup(int d1, int d2, String caption) {
        showDicePopup(d1, d2, caption, null);
    }

    private void showDicePopup(int d1, int d2, String caption, Runnable afterHidden) {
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

        VBox popup = new VBox(8);
        popup.setAlignment(javafx.geometry.Pos.CENTER);
        if (caption != null && !caption.isBlank()) {
            Label captionLabel = new Label(caption);
            captionLabel.getStyleClass().add("gm-dice-popup-caption");
            popup.getChildren().add(captionLabel);
        }
        popup.getChildren().addAll(diceRow, totalLabel);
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
        popup.setOpacity(0);
        popup.setScaleX(0.92);
        popup.setScaleY(0.92);

        boardArea.getChildren().add(popup);

        FadeTransition fadeIn = new FadeTransition(Duration.millis(180), popup);
        fadeIn.setFromValue(0);
        fadeIn.setToValue(1);
        fadeIn.play();

        ScaleTransition scaleIn = new ScaleTransition(Duration.millis(220), popup);
        scaleIn.setFromX(0.92);
        scaleIn.setFromY(0.92);
        scaleIn.setToX(1);
        scaleIn.setToY(1);
        scaleIn.play();

        // Auto-dismiss after 1.8s with fade-out
        javafx.animation.PauseTransition pause =
            new javafx.animation.PauseTransition(javafx.util.Duration.millis(1200));
        pause.setOnFinished(ev -> {
            javafx.animation.FadeTransition ft =
                new javafx.animation.FadeTransition(javafx.util.Duration.millis(500), popup);
            ft.setFromValue(1.0);
            ft.setToValue(0.0);
            ft.setOnFinished(ev2 -> {
                boardArea.getChildren().remove(popup);
                if (afterHidden != null) afterHidden.run();
            });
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

