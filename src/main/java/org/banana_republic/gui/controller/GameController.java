package org.banana_republic.gui.controller;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Rectangle;

import org.banana_republic.gui.board.BoardCanvas;
import org.banana_republic.gui.bridge.GUIBridge;
import org.banana_republic.gui.dto.*;

import java.util.List;

public class GameController {

    private static final int W = 1100;
    private static final int H = 700;

    private final GUIBridge bridge;
    private final BorderPane root;
    private BoardCanvas boardCanvas;

    public GameController(GUIBridge bridge) {
        this.bridge = bridge;
        root = new BorderPane();
        root.setPrefSize(W, H);
        root.setStyle("-fx-background-color: #060D1A;");
        root.getStylesheets().add(
            getClass().getResource("/css/theme.css").toExternalForm()
        );
        build();
    }

    public BorderPane getRoot() { return root; }

    private void build() {
        GameStateDTO state = bridge.getGameState();

        root.setCenter(buildBoardArea(state));
        root.setRight(buildRightPanel(state));
        root.setBottom(buildBottomBar(state));
    }

    // ── Board area (center) ──────────────────────────────────────────────

    private StackPane buildBoardArea(GameStateDTO state) {
        boardCanvas = new BoardCanvas();
        boardCanvas.redraw(state);

        StackPane area = new StackPane(boardCanvas);
        area.setAlignment(Pos.CENTER);
        area.setStyle("-fx-background-color: #0B1A2E;");
        // Board mengambil sisa ruang setelah panel kanan dan bottom bar
        area.setPrefSize(W - 270, H - 90);
        return area;
    }

    // ── Right panel ──────────────────────────────────────────────────────

    private VBox buildRightPanel(GameStateDTO state) {
        VBox panel = new VBox(0);
        panel.setPrefWidth(270);
        panel.setMinWidth(270);
        panel.setStyle("-fx-background-color: #080F1E; -fx-border-color: #1A2940; -fx-border-width: 0 0 0 1;");

        Label teamLabel = new Label("NIMON TEAM");
        teamLabel.setStyle("-fx-font-family: 'Exo2'; -fx-font-size: 10px; -fx-font-weight: 700; " +
            "-fx-text-fill: #4A6080; -fx-padding: 14 16 10 16;");

        panel.getChildren().add(teamLabel);

        for (PlayerSummaryDTO player : state.players()) {
            panel.getChildren().add(buildPlayerCard(player));
        }

        // Logbook
        panel.getChildren().add(buildLogbook(state.logbook()));

        return panel;
    }

    private VBox buildPlayerCard(PlayerSummaryDTO player) {
        VBox card = new VBox(5);
        card.setPadding(new Insets(10, 14, 10, 14));

        String borderStyle = player.isActive()
            ? "-fx-border-color: " + player.color() + "; -fx-border-width: 0 0 0 3;"
            : "-fx-border-color: #1A2940; -fx-border-width: 0 0 0 3;";
        card.setStyle(borderStyle + " -fx-background-color: " +
            (player.isActive() ? "#0D1E38" : "transparent") + ";");

        // Name row with VP badge
        HBox nameRow = new HBox(6);
        nameRow.setAlignment(Pos.CENTER_LEFT);

        Circle colorDot = new Circle(5);
        colorDot.setFill(Color.web(player.color()));

        Label nameLabel = new Label(player.name() + (player.isActive() ? " (You)" : ""));
        nameLabel.setStyle("-fx-font-family: 'Exo2'; -fx-font-size: 13px; -fx-font-weight: 700; -fx-text-fill: #E8EDF5;");
        HBox.setHgrow(nameLabel, Priority.ALWAYS);

        Label vpBadge = new Label(player.publicVictoryPoints() + " VP");
        vpBadge.setStyle("-fx-font-family: 'Exo2'; -fx-font-size: 11px; -fx-font-weight: 700; " +
            "-fx-text-fill: #E8C42A; -fx-background-color: #1A1500; " +
            "-fx-background-radius: 4; -fx-padding: 2 6 2 6;");

        nameRow.getChildren().addAll(colorDot, nameLabel, vpBadge);

        // Stats row
        HBox statsRow = new HBox(12);
        statsRow.setAlignment(Pos.CENTER_LEFT);
        statsRow.getChildren().addAll(
            statLabel("PIPE", player.pipeCount()),
            statLabel("POST", player.watchPostCount()),
            statLabel("LAB",  player.labCount())
        );

        // Resource and dev card count
        HBox resRow = new HBox(10);
        resRow.setAlignment(Pos.CENTER_LEFT);
        resRow.getChildren().addAll(
            iconLabel("🃏 " + player.resourceTotal()),
            iconLabel("🧪 " + player.devCardCount())
        );

        card.getChildren().addAll(nameRow, statsRow, resRow);
        return card;
    }

    private Label statLabel(String key, int val) {
        Label l = new Label(key + ": " + val);
        l.setStyle("-fx-font-family: 'Exo2'; -fx-font-size: 10px; -fx-text-fill: #4A6080;");
        return l;
    }

    private Label iconLabel(String text) {
        Label l = new Label(text);
        l.setStyle("-fx-font-family: 'Exo2'; -fx-font-size: 11px; -fx-text-fill: #7A93B8;");
        return l;
    }

    private VBox buildLogbook(List<String> entries) {
        VBox box = new VBox(0);
        VBox.setVgrow(box, Priority.ALWAYS);

        Label title = new Label("LOGBOOK");
        title.setStyle("-fx-font-family: 'Exo2'; -fx-font-size: 10px; -fx-font-weight: 700; " +
            "-fx-text-fill: #4A6080; -fx-padding: 14 16 8 16;");

        Rectangle sep = new Rectangle(270, 1);
        sep.setFill(Color.rgb(26, 41, 64));

        VBox entryBox = new VBox(4);
        entryBox.setPadding(new Insets(8, 14, 8, 14));
        for (String entry : entries) {
            Label l = new Label("• " + entry);
            l.setStyle("-fx-font-family: 'Exo2'; -fx-font-size: 11px; -fx-text-fill: #5A7090; -fx-wrap-text: true;");
            l.setMaxWidth(242);
            entryBox.getChildren().add(l);
        }

        ScrollPane scroll = new ScrollPane(entryBox);
        scroll.setFitToWidth(true);
        scroll.setStyle("-fx-background: transparent; -fx-background-color: transparent; -fx-border-color: transparent;");
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        VBox.setVgrow(scroll, Priority.ALWAYS);

        box.getChildren().addAll(title, sep, scroll);
        return box;
    }

    // ── Bottom bar ───────────────────────────────────────────────────────

    private HBox buildBottomBar(GameStateDTO state) {
        HBox bar = new HBox(0);
        bar.setPrefHeight(90);
        bar.setMinHeight(90);
        bar.setStyle("-fx-background-color: #070E1C; -fx-border-color: #1A2940; -fx-border-width: 1 0 0 0;");
        bar.setAlignment(Pos.CENTER_LEFT);

        // Resource cards
        HBox resourceBar = buildResourceBar(state.activePlayer());
        HBox.setHgrow(resourceBar, Priority.ALWAYS);

        // Timer + action buttons
        HBox actionArea = buildActionArea(state.activePlayer());

        bar.getChildren().addAll(resourceBar, actionArea);
        return bar;
    }

    private HBox buildResourceBar(ActivePlayerDTO active) {
        HBox bar = new HBox(6);
        bar.setAlignment(Pos.CENTER_LEFT);
        bar.setPadding(new Insets(0, 0, 0, 16));

        String[] types   = {"WOOD", "BRICK", "WHEAT", "IRON", "BANANA"};
        String[] icons   = {"🪵", "🧱", "🌾", "⛏", "🍌"};

        for (int i = 0; i < types.length; i++) {
            int count = active.resources().getOrDefault(types[i], 0);
            bar.getChildren().add(buildResourceCard(icons[i], types[i], count));
        }
        return bar;
    }

    private VBox buildResourceCard(String icon, String label, int count) {
        VBox card = new VBox(2);
        card.setAlignment(Pos.CENTER);
        card.setPadding(new Insets(8, 12, 8, 12));
        card.setStyle("-fx-background-color: #0D1E38; -fx-background-radius: 6; -fx-min-width: 60;");

        Label iconL  = new Label(icon);
        iconL.setStyle("-fx-font-size: 18px;");

        Label countL = new Label(String.valueOf(count));
        countL.setStyle("-fx-font-family: 'Exo2'; -fx-font-size: 16px; -fx-font-weight: 700; -fx-text-fill: #E8EDF5;");

        Label nameL  = new Label(label);
        nameL.setStyle("-fx-font-family: 'Exo2'; -fx-font-size: 9px; -fx-text-fill: #4A6080;");

        card.getChildren().addAll(iconL, countL, nameL);
        return card;
    }

    private HBox buildActionArea(ActivePlayerDTO active) {
        HBox area = new HBox(12);
        area.setAlignment(Pos.CENTER_RIGHT);
        area.setPadding(new Insets(0, 20, 0, 0));

        // Timer display
        VBox timerBox = new VBox(2);
        timerBox.setAlignment(Pos.CENTER);
        Label timerVal = new Label(formatTimer(active.timerSeconds()));
        timerVal.setStyle("-fx-font-family: 'Exo2'; -fx-font-size: 22px; -fx-font-weight: 700; -fx-text-fill: #E8EDF5;");
        Label timerLbl = new Label("TIME REMAINING");
        timerLbl.setStyle("-fx-font-family: 'Exo2'; -fx-font-size: 9px; -fx-text-fill: #4A6080;");
        timerBox.getChildren().addAll(timerVal, timerLbl);

        // Action icon buttons (Trade, Cards, Save, Settings)
        HBox iconBtns = new HBox(8);
        iconBtns.setAlignment(Pos.CENTER);
        iconBtns.getChildren().addAll(
            iconButton("⇄", "Trade"),
            iconButton("🃏", "Cards"),
            iconButton("💾", "Save"),
            iconButton("⚙", "Settings")
        );

        // End Turn button
        Label endTurnBtn = new Label("END TURN");
        endTurnBtn.setStyle(
            "-fx-font-family: 'Exo2'; -fx-font-size: 13px; -fx-font-weight: 700; " +
            "-fx-text-fill: #0B1A2E; -fx-background-color: #E8C42A; " +
            "-fx-background-radius: 4; -fx-padding: 12 24 12 24; -fx-cursor: hand;"
        );

        area.getChildren().addAll(timerBox, iconBtns, endTurnBtn);
        return area;
    }

    private VBox iconButton(String icon, String tooltip) {
        VBox btn = new VBox(2);
        btn.setAlignment(Pos.CENTER);
        btn.setStyle("-fx-background-color: #0D1E38; -fx-background-radius: 6; " +
            "-fx-padding: 8 10 8 10; -fx-cursor: hand;");

        Label iconL = new Label(icon);
        iconL.setStyle("-fx-font-size: 16px;");

        Label tipL = new Label(tooltip);
        tipL.setStyle("-fx-font-family: 'Exo2'; -fx-font-size: 8px; -fx-text-fill: #4A6080;");

        btn.getChildren().addAll(iconL, tipL);
        return btn;
    }

    private String formatTimer(int seconds) {
        return String.format("%02d:%02d", seconds / 60, seconds % 60);
    }
}