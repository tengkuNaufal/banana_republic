package org.banana_republic.gui.scene;

import org.banana_republic.audio.AudioEngine;
import org.banana_republic.audio.BgmTrack;
import org.banana_republic.gui.bridge.GUIBridge;
import org.banana_republic.gui.controller.DiscardCardDialogController;
import org.banana_republic.gui.controller.ExperimentCardsDialogController;
import org.banana_republic.gui.controller.StealCardDialogController;
import org.banana_republic.gui.controller.VictoryDeclarationController;

import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.layout.StackPane;
import javafx.stage.Stage;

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
        AudioEngine.getInstance().playBGM(BgmTrack.MAIN_MENU);
        switchScene(SceneFactory.createMainMenu());
    }

    public void showLobby() {
        switchScene(SceneFactory.createLobby(bridge));
    }

    // Dipanggil dari LobbyController setelah startGame() sukses.
    public void showGame() {
        AudioEngine.getInstance().playBGM(BgmTrack.GAME);
        switchScene(SceneFactory.createGame(bridge));
    }

    // Dipanggil dari GameController setelah pemain menekan End Turn.
    public void showTurnTransition() {
        switchScene(SceneFactory.createTurnTransition(bridge));
    }

    // Dipanggil dari VictoryDeclarationController setelah pemain mengkonfirmasi kemenangan,
    // atau langsung dari layar Game saat permainan berakhir.
    public void showGameResult() {
        AudioEngine.getInstance().playBGM(BgmTrack.VICTORY);
        switchScene(SceneFactory.createGameResult(bridge));
    }

    // Menampilkan popup Victory Declaration sebagai overlay modal di atas layar saat ini.
    // Layar di belakang tetap utuh — overlay dilepas kembali saat pemain menekan Cancel/✕.
    public void showVictoryDeclaration() {
        Scene scene = primaryStage.getScene();
        if (scene == null) return;

        if (bridge.getVictoryDeclaration() == null) return;

        Parent current = scene.getRoot();
        StackPane host;

        if (OVERLAY_HOST_ID.equals(current.getId())) {
            // Host sudah terpasang dari pemanggilan sebelumnya — pakai ulang, jangan
            // bungkus ulang base. Cegah juga overlay bertumpuk dua.
            host = (StackPane) current;
            for (Node child : host.getChildren()) {
                if (OVERLAY_LAYER_ID.equals(child.getId())) return;
            }
        } else {
            // Bungkus root game ke dalam host StackPane SATU KALI saja, lalu biarkan
            // permanen. Sebelumnya method ini menukar root scene (base ⇄ host) tiap
            // buka/tutup overlay; reparent berulang itu memaksa JavaFX me-resolve ulang
            // CSS subtree game dan menyisakan state hover yang nyangkut pada tombol
            // (mis. Declare ikut "membesar" saat tombol lain di-hover). Dengan host
            // permanen, base tidak pernah di-reparent lagi.
            host = new StackPane();
            host.setId(OVERLAY_HOST_ID);
            scene.setRoot(host);             // base terlepas dari scene
            host.getChildren().add(current); // pasang kembali base sebagai lapisan bawah
        }

        VictoryDeclarationController controller = new VictoryDeclarationController(bridge);
        controller.getRoot().setId(OVERLAY_LAYER_ID);
        // Tutup overlay = cukup lepas lapisannya; base tetap di dalam host (tak di-reparent).
        controller.setOnClose(() -> host.getChildren().remove(controller.getRoot()));
        host.getChildren().add(controller.getRoot());
    }

    private static final String OVERLAY_HOST_ID  = "br-overlay-host";
    private static final String OVERLAY_LAYER_ID = "br-overlay-layer";

    // Dialog Kartu Temuan Dr. Neroifa — overlay di atas scene game saat ini.
    // onPlayCard menerima handIndex kartu yang dipilih agar GameController memandu pemainannya
    // (mis. memilih petak Nimon Ungu / jalur pipa di papan untuk kartu interaktif).
    public void showExperimentCardsDialog(java.util.function.IntConsumer onPlayCard) {
        ExperimentCardsDialogController controller = new ExperimentCardsDialogController(
            bridge,
            this::hideDialogOverlay,
            onPlayCard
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
        AudioEngine.getInstance().stopAllSfx();
        activeDialogOverlay = null;
        primaryStage.setScene(scene);
        if (!primaryStage.isShowing()) primaryStage.show();
    }
}
