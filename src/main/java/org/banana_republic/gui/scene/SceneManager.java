package org.banana_republic.gui.scene;

import javafx.scene.Parent;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.StackPane;
import javafx.stage.Stage;
import org.banana_republic.gui.bridge.GUIBridge;
import org.banana_republic.gui.controller.DiscardCardDialogController;
import org.banana_republic.gui.controller.ExperimentCardsDialogController;
import org.banana_republic.gui.controller.StealCardDialogController;
import org.banana_republic.gui.controller.VictoryDeclarationController;

// Singleton yang memegang Stage dan mengelola semua transisi layar.
// Satu-satunya class yang boleh menyentuh Stage langsung.
public class SceneManager {

    private static SceneManager instance;

    private Stage primaryStage;
    private GUIBridge bridge;
    private StackPane activeDialogOverlay;

    private SceneManager() {}

    public static SceneManager getInstance() {
        if (instance == null) {
            instance = new SceneManager();
        }
        return instance;
    }

    public void init(Stage stage, GUIBridge bridge) {
        this.primaryStage = stage;
        this.bridge = bridge;
        primaryStage.setWidth(1100);
        primaryStage.setHeight(700);
        primaryStage.setResizable(false);
        primaryStage.setTitle("Banana Republic");
    }

    public GUIBridge getBridge() { return bridge; }
    public Stage getStage()      { return primaryStage; }

    // Tampilkan splash screen (video), lalu otomatis lanjut ke main menu.
    public void showSplash() {
        try {
            primaryStage.setScene(SceneFactory.createSplash());
            primaryStage.show();
        } catch (Exception e) {
            System.err.println("[SceneManager] Splash gagal dimuat: " + e.getMessage());
            showMainMenu();
        }
    }

    public void showMainMenu() {
        switchScene(SceneFactory.createMainMenu());
    }

    public void showLobby() {
        switchScene(SceneFactory.createLobby(bridge));
    }

    // Dipanggil dari LobbyController setelah startGame() sukses.
    public void showGame() {
        switchScene(SceneFactory.createGame(bridge));
    }

    // Dipanggil dari GameController setelah pemain menekan End Turn.
    public void showTurnTransition() {
        switchScene(SceneFactory.createTurnTransition(bridge));
    }

    // Dipanggil dari VictoryDeclarationController setelah pemain mengkonfirmasi kemenangan,
    // atau langsung dari layar Game saat permainan berakhir.
    public void showGameResult() {
        switchScene(SceneFactory.createGameResult(bridge));
    }

    // Menampilkan popup Victory Declaration sebagai overlay modal di atas layar saat ini.
    // Layar di belakang tetap utuh — overlay dilepas kembali saat pemain menekan Cancel/✕.
    public void showVictoryDeclaration() {
        Scene scene = primaryStage.getScene();
        if (scene == null) return;

        Parent base = scene.getRoot();
        if (OVERLAY_HOST_ID.equals(base.getId())) return; // overlay sudah aktif

        // Bungkus root saat ini ke dalam StackPane agar overlay bisa ditumpuk di atasnya.
        StackPane host = new StackPane();
        host.setId(OVERLAY_HOST_ID);
        scene.setRoot(host);            // base terlepas dari scene
        host.getChildren().add(base);   // pasang kembali base sebagai lapisan bawah

        VictoryDeclarationController controller = new VictoryDeclarationController(bridge);
        controller.setOnClose(() -> {
            host.getChildren().remove(controller.getRoot());
            scene.setRoot(base);        // kembalikan root asli, buang host
        });
        host.getChildren().add(controller.getRoot());
    }

    private static final String OVERLAY_HOST_ID = "br-overlay-host";

    // Dialog Kartu Temuan Dr. Neroifa — overlay di atas scene game saat ini.
    public void showExperimentCardsDialog(Runnable afterAction) {
        ExperimentCardsDialogController controller = new ExperimentCardsDialogController(
            bridge,
            this::hideDialogOverlay,
            afterAction
        );
        showDialogOverlay(controller.getRoot());
    }

    // Dialog discard saat dadu 7 membuat hand limit terlampaui.
    public void showDiscardCardDialog(Runnable afterAction) {
        DiscardCardDialogController controller = new DiscardCardDialogController(
            bridge,
            this::hideDialogOverlay,
            afterAction
        );
        showDialogOverlay(controller.getRoot());
    }

    // Dialog pilih target steal resource setelah Nimon Ungu dipindahkan.
    public void showStealCardDialog(Runnable afterAction) {
        StealCardDialogController controller = new StealCardDialogController(
            bridge,
            this::hideDialogOverlay,
            afterAction
        );
        showDialogOverlay(controller.getRoot());
    }

    public void hideDialogOverlay() {
        if (activeDialogOverlay == null || primaryStage.getScene() == null) return;
        StackPane host = ensureOverlayHost();
        host.getChildren().remove(activeDialogOverlay);
        activeDialogOverlay = null;
    }

    private void showDialogOverlay(StackPane overlay) {
        StackPane host = ensureOverlayHost();
        hideDialogOverlay();
        activeDialogOverlay = overlay;
        host.getChildren().add(overlay);
    }

    private StackPane ensureOverlayHost() {
        Scene scene = primaryStage.getScene();
        Parent currentRoot = scene.getRoot();
        if (currentRoot instanceof StackPane stackPane && stackPane.getStyleClass().contains("scene-overlay-host")) {
            return stackPane;
        }
        StackPane host = new StackPane(currentRoot);
        host.getStyleClass().add("scene-overlay-host");
        host.setPrefSize(primaryStage.getWidth(), primaryStage.getHeight());

        // Penting: sebelumnya stylesheet game.css nempel di root lama (GameController),
        // jadi overlay dialog yang menjadi sibling tidak kebagian style class.
        // Akibatnya modal muncul putih polos dan melebar satu layar.
        host.getStylesheets().addAll(currentRoot.getStylesheets());

        scene.setRoot(host);
        return host;
    }

    private void switchScene(Scene scene) {
        activeDialogOverlay = null;
        primaryStage.setScene(scene);
        if (!primaryStage.isShowing()) primaryStage.show();
    }
}
