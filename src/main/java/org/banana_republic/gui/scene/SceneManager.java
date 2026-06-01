package org.banana_republic.gui.scene;

import javafx.scene.Scene;
import javafx.stage.Stage;
import org.banana_republic.gui.bridge.GUIBridge;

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

    private void switchScene(Scene scene) {
        primaryStage.setScene(scene);
        if (!primaryStage.isShowing()) primaryStage.show();
    }
}