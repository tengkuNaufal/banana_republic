package org.banana_republic.gui.scene;

import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.layout.StackPane;
import javafx.stage.Stage;
import org.banana_republic.gui.bridge.GUIBridge;
import org.banana_republic.gui.controller.VictoryDeclarationController;

// Singleton yang memegang Stage dan mengelola semua transisi layar.
// Satu-satunya class yang boleh menyentuh Stage langsung.
public class SceneManager {

    private static SceneManager instance;

    private Stage primaryStage;
    private GUIBridge bridge;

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

    private void switchScene(Scene scene) {
        primaryStage.setScene(scene);
        if (!primaryStage.isShowing()) primaryStage.show();
    }
}