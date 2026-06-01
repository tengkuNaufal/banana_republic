package org.banana_republic.gui.controller;

import javafx.animation.FadeTransition;
import javafx.application.Platform;
import javafx.scene.layout.StackPane;
import javafx.scene.media.Media;
import javafx.scene.media.MediaPlayer;
import javafx.scene.media.MediaView;
import javafx.scene.paint.Color;
import javafx.scene.shape.Rectangle;
import javafx.util.Duration;

import java.net.URL;

public class SplashController {

    private final StackPane root;

    public SplashController() {
        root = new StackPane();
        root.setStyle("-fx-background-color: #000000;");
        root.setPrefSize(1100, 700);
        root.setMinSize(1100, 700);

        URL videoUrl = getClass().getResource("/assets/video/splash.mp4");
        if (videoUrl == null) {
            scheduleSkip(300);
            return;
        }

        try {
            Media media = new Media(videoUrl.toExternalForm());
            MediaPlayer player = new MediaPlayer(media);
            MediaView view = new MediaView(player);
            view.setFitWidth(1100);
            view.setFitHeight(700);
            view.setPreserveRatio(false);

            // Overlay hitam untuk fade-out ke main menu
            Rectangle overlay = new Rectangle(1100, 700, Color.BLACK);
            overlay.setOpacity(0);

            root.getChildren().addAll(view, overlay);

            player.setOnEndOfMedia(() -> fadeOutThenSwitch(overlay, player));
            player.setOnError(() -> scheduleSkip(0));
            player.play();

            // Klik di mana saja untuk skip splash
            root.setOnMouseClicked(e -> fadeOutThenSwitch(overlay, player));

        } catch (Exception e) {
            System.err.println("[SplashController] Video error: " + e.getMessage());
            scheduleSkip(300);
        }
    }

    public StackPane getRoot() {
        return root;
    }

    private void fadeOutThenSwitch(Rectangle overlay, MediaPlayer player) {
        player.stop();
        FadeTransition ft = new FadeTransition(Duration.millis(500), overlay);
        ft.setFromValue(0);
        ft.setToValue(1);
        ft.setOnFinished(e -> switchToMainMenu());
        ft.play();
    }

    private void scheduleSkip(long delayMs) {
        new Thread(() -> {
            try { Thread.sleep(delayMs); } catch (InterruptedException ignored) {}
            Platform.runLater(this::switchToMainMenu);
        }).start();
    }

    private void switchToMainMenu() {
        org.banana_republic.gui.scene.SceneManager.getInstance().showMainMenu();
    }
}
