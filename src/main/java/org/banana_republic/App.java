package org.banana_republic;

import javafx.application.Application;
import javafx.stage.Stage;
import org.banana_republic.gui.bridge.DummyGUIBridge;
import org.banana_republic.gui.scene.SceneManager;

public class App extends Application {

    @Override
    public void start(Stage primaryStage) {
        SceneManager sm = SceneManager.getInstance();
        sm.init(primaryStage, new DummyGUIBridge());
        sm.showSplash();
    }

    public static void main(String[] args) {
        launch(args);
    }
}