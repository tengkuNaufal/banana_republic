package org.banana_republic;

import org.banana_republic.gui.bridge.RealGUIBridge;
import org.banana_republic.gui.scene.SceneManager;

import javafx.application.Application;
import javafx.stage.Stage;

public class App extends Application {

    @Override
    public void start(Stage primaryStage) {
        SceneManager sm = SceneManager.getInstance();
        // sm.init(primaryStage, new DummyGUIBridge());
        sm.init(primaryStage, new RealGUIBridge());
        sm.showSplash();
    }

    public static void main(String[] args) {
        launch(args);
    }
}