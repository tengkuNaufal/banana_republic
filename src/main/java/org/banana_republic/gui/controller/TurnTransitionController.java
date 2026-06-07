package org.banana_republic.gui.controller;

import javafx.animation.FadeTransition;
import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.Timeline;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Rectangle;
import javafx.util.Duration;

import org.banana_republic.gui.bridge.GUIBridge;
import org.banana_republic.gui.dto.TurnTransitionDTO;
import org.banana_republic.gui.scene.SceneManager;

public class TurnTransitionController {

    private static final int W = 1100;
    private static final int H = 700;

    private final GUIBridge  bridge;
    private final StackPane  root;

    public TurnTransitionController(GUIBridge bridge) {
        this.bridge = bridge;
        root = new StackPane();
        root.setPrefSize(W, H);
        root.getStyleClass().add("tt-root");
        root.getStylesheets().addAll(
            getClass().getResource("/css/theme.css").toExternalForm(),
            getClass().getResource("/css/turntransition.css").toExternalForm()
        );
        build();
    }

    public StackPane getRoot() { return root; }


    private void build() {
        TurnTransitionDTO data = bridge.getTurnTransition();

        root.getChildren().add(buildAmbientBackground());
        root.getChildren().add(buildContent(data));

        root.setOpacity(0);
        FadeTransition fadeIn = new FadeTransition(Duration.millis(420), root);
        fadeIn.setFromValue(0);
        fadeIn.setToValue(1.0);
        fadeIn.play();
    }


    private StackPane buildAmbientBackground() {
        Rectangle scanLine = new Rectangle(W, 2);
        scanLine.setFill(Color.rgb(74, 158, 219, 0.06));

        StackPane bg = new StackPane(scanLine);
        bg.setAlignment(Pos.TOP_CENTER);

        Timeline scan = new Timeline(
            new KeyFrame(Duration.ZERO,       new KeyValue(scanLine.translateYProperty(), -4)),
            new KeyFrame(Duration.seconds(4), new KeyValue(scanLine.translateYProperty(), H + 4))
        );
        scan.setCycleCount(Timeline.INDEFINITE);
        scan.play();

        return bg;
    }


    private VBox buildContent(TurnTransitionDTO data) {
        VBox content = new VBox(0);
        content.setAlignment(Pos.CENTER);
        content.setPrefSize(W, H);

        Label gameTitle = new Label("BANANA REPUBLIC");
        gameTitle.getStyleClass().add("tt-game-title");

        Region topRule = makeRule(360);

        VBox centreCard = buildCentreCard(data);

        Label btnReady = new Label("I AM READY, START MY TURN!  ›");
        btnReady.getStyleClass().add("tt-btn-ready");
        btnReady.setOnMouseClicked(e -> navigateToGame());

        Region bottomRule = makeRule(360);
        HBox hint = buildHint();

        content.getChildren().addAll(
            gameTitle,
            spacer(28),
            topRule,
            spacer(40),
            centreCard,
            spacer(44),
            btnReady,
            spacer(32),
            bottomRule,
            spacer(16),
            hint
        );

        return content;
    }


    private VBox buildCentreCard(TurnTransitionDTO data) {
        VBox iconCard = new VBox();
        iconCard.setAlignment(Pos.CENTER);
        iconCard.getStyleClass().add("tt-icon-card");
        Label icon = new Label("⬡");
        icon.getStyleClass().add("tt-icon-label");
        iconCard.getChildren().add(icon);

        Label turnComplete = new Label("Turn Complete.");
        turnComplete.getStyleClass().add("tt-turn-complete");

        HBox waitingLine = buildWaitingLine(data);

        Label turnBadge = new Label("TURN " + data.turnNumber());
        turnBadge.getStyleClass().add("tt-turn-badge");

        VBox card = new VBox(14);
        card.setAlignment(Pos.CENTER);
        card.getChildren().addAll(iconCard, spacer(4), turnComplete, waitingLine, spacer(6), turnBadge);
        return card;
    }

    private HBox buildWaitingLine(TurnTransitionDTO data) {
        Label prefix = new Label("Waiting for ");
        prefix.getStyleClass().add("tt-waiting-line");

        Circle dot = new Circle(4);
        dot.setFill(Color.web(data.nextPlayerColor()));
        dot.setStyle("-fx-effect: dropshadow(gaussian," + data.nextPlayerColor() + ",6,0.6,0,0);");

        Label playerName = new Label(data.nextPlayerName() + ".");
        playerName.getStyleClass().add("tt-next-player-name");
        playerName.setStyle("-fx-text-fill: " + data.nextPlayerColor() + ";");

        HBox line = new HBox(6, prefix, dot, playerName);
        line.setAlignment(Pos.CENTER);
        return line;
    }


    private HBox buildHint() {
        Label hintIcon = new Label("⇄");
        hintIcon.getStyleClass().add("tt-hint-icon");

        Label hintText = new Label("PASS THE DEVICE TO THE NEXT PLAYER");
        hintText.getStyleClass().add("tt-hint-text");

        HBox hint = new HBox(8, hintIcon, hintText);
        hint.setAlignment(Pos.CENTER);
        return hint;
    }


    private void navigateToGame() {
        FadeTransition fadeOut = new FadeTransition(Duration.millis(300), root);
        fadeOut.setFromValue(1.0);
        fadeOut.setToValue(0.0);
        fadeOut.setOnFinished(e -> SceneManager.getInstance().showGame());
        fadeOut.play();
    }


    private Region makeRule(double width) {
        Region rule = new Region();
        rule.getStyleClass().add("tt-rule");
        rule.setPrefWidth(width);
        rule.setMaxWidth(width);
        return rule;
    }

    private Region spacer(double height) {
        Region r = new Region();
        r.setPrefHeight(height);
        r.setMinHeight(height);
        return r;
    }
}