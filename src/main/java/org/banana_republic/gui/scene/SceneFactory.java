package org.banana_republic.gui.scene;

import javafx.scene.Scene;
import org.banana_republic.gui.bridge.GUIBridge;
import org.banana_republic.gui.controller.SplashController;
import org.banana_republic.gui.controller.MainMenuController;

// Factory yang membangun Scene untuk setiap layar.
// Semua layout dibangun secara programmatic — tidak menggunakan FXML
// agar animasi dan styling bisa dikontrol penuh dari controller.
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
        // Akan diimplementasikan di step berikutnya
        throw new UnsupportedOperationException("Lobby belum diimplementasikan");
    }
}
