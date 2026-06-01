package org.banana_republic.gui.scene;

import javafx.scene.Scene;
import org.banana_republic.gui.bridge.GUIBridge;
import org.banana_republic.gui.controller.GameController;
import org.banana_republic.gui.controller.GameResultController;
import org.banana_republic.gui.controller.LobbyController;
import org.banana_republic.gui.controller.MainMenuController;
import org.banana_republic.gui.controller.SplashController;
import org.banana_republic.gui.controller.TurnTransitionController;

// Factory yang membangun Scene untuk setiap layar.
// Semua layout dibangun secara programmatic — tidak menggunakan FXML
// agar animasi dan Canvas board bisa dikontrol penuh dari controller.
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

    public static Scene createGame(GUIBridge bridge) {
        GameController controller = new GameController(bridge);
        return new Scene(controller.getRoot(), 1100, 700);
    }

    public static Scene createTurnTransition(GUIBridge bridge) {
        TurnTransitionController controller = new TurnTransitionController(bridge);
        return new Scene(controller.getRoot(), 1100, 700);
    }

    public static Scene createGameResult(GUIBridge bridge) {
        GameResultController controller = new GameResultController(bridge);
        return new Scene(controller.getRoot(), 1100, 700);
    }
}