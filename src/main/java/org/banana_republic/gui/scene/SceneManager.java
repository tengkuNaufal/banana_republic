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

    public void showGame() {
        AudioEngine.getInstance().playBGM(BgmTrack.GAME);
        switchScene(SceneFactory.createGame(bridge));
    }

    public void showTurnTransition() {
        switchScene(SceneFactory.createTurnTransition(bridge));
    }

    public void showGameResult() {
        AudioEngine.getInstance().playBGM(BgmTrack.VICTORY);
        switchScene(SceneFactory.createGameResult(bridge));
    }

    public void showVictoryDeclaration() {
        Scene scene = primaryStage.getScene();
        if (scene == null) return;

        if (bridge.getVictoryDeclaration() == null) return;

        Parent current = scene.getRoot();
        StackPane host;

        if (OVERLAY_HOST_ID.equals(current.getId())) {
            host = (StackPane) current;
            for (Node child : host.getChildren()) {
                if (OVERLAY_LAYER_ID.equals(child.getId())) return;
            }
        } else {
            host = new StackPane();
            host.setId(OVERLAY_HOST_ID);
            scene.setRoot(host);
            host.getChildren().add(current);
        }

        VictoryDeclarationController controller = new VictoryDeclarationController(bridge);
        controller.getRoot().setId(OVERLAY_LAYER_ID);
        controller.setOnClose(() -> host.getChildren().remove(controller.getRoot()));
        host.getChildren().add(controller.getRoot());
    }

    private static final String OVERLAY_HOST_ID  = "br-overlay-host";
    private static final String OVERLAY_LAYER_ID = "br-overlay-layer";

    public void showExperimentCardsDialog(java.util.function.IntConsumer onPlayCard) {
        ExperimentCardsDialogController controller = new ExperimentCardsDialogController(
            bridge,
            this::hideDialogOverlay,
            onPlayCard
        );
        showDialogOverlay(controller.getRoot());
    }

    public void showDiscardCardDialog(Runnable afterAction) {
        DiscardCardDialogController controller = new DiscardCardDialogController(
            bridge,
            this::hideDialogOverlay,
            afterAction
        );
        showDialogOverlay(controller.getRoot());
    }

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
