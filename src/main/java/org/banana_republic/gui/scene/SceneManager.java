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

    public GUIBridge getBridge() {
        return bridge;
    }

    public Stage getStage() {
        return primaryStage;
    }

    // Tampilkan splash screen (video), lalu otomatis lanjut ke main menu.
    public void showSplash() {
        try {
            var scene = SceneFactory.createSplash();
            primaryStage.setScene(scene);
            primaryStage.show();
        } catch (Exception e) {
            System.err.println("[SceneManager] Splash gagal dimuat, langsung ke main menu: " + e.getMessage());
            showMainMenu();
        }
    }

    // Tampilkan layar Main Menu.
    public void showMainMenu() {
        try {
            Scene scene = SceneFactory.createMainMenu();
            switchScene(scene);
        } catch (Exception e) {
            throw new RuntimeException("Gagal memuat Main Menu", e);
        }
    }

    // Tampilkan layar Lobby.
    public void showLobby() {
        try {
            Scene scene = SceneFactory.createLobby(bridge);
            switchScene(scene);
        } catch (Exception e) {
            throw new RuntimeException("Gagal memuat Lobby", e);
        }
    }

    private void switchScene(Scene scene) {
        primaryStage.setScene(scene);
        if (!primaryStage.isShowing()) {
            primaryStage.show();
        }
    }
}
