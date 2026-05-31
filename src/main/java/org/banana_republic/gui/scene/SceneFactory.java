package org.banana_republic.gui.scene;

import javafx.scene.Scene;
import org.banana_republic.gui.bridge.GUIBridge;
import org.banana_republic.gui.controller.LobbyController;
import org.banana_republic.gui.controller.MainMenuController;
import org.banana_republic.gui.controller.SplashController;

/**
 * Factory yang membangun Scene untuk setiap layar.
 * Tidak menggunakan FXML — semua layout dibangun secara programmatic
 * untuk kontrol penuh atas animasi dan styling.
 */
public class SceneFactory {

    private SceneFactory() {}

    public static Scene createSplash() {
        SplashController controller = new SplashController();
        return new Scene(controller.getRoot(), 1100, 700);
    }

    public static Scene createMainMenu() {
        MainMenuController controller = new MainMenuController();
        return new Scene(controller.getRoot(), 1100, 700);
    }

    public static Scene createLobby(GUIBridge bridge) {
        LobbyController controller = new LobbyController(bridge);
        return new Scene(controller.getRoot(), 1100, 700);
    }
}