package org.banana_republic.gui.controller;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Rectangle;
import javafx.stage.FileChooser;
import org.banana_republic.gui.bridge.GUIBridge;
import org.banana_republic.gui.dto.LobbyConfigDTO;
import org.banana_republic.gui.dto.LobbyStateDTO;
import org.banana_republic.gui.dto.PlayerSlotDTO;
import org.banana_republic.gui.scene.SceneManager;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

public class LobbyController {

    // ── Available player colors (hex, display name) ──────────────────────
    private static final String[] COLOR_HEX   = { "#E84C2A", "#2A7FE8", "#E8C42A", "#2AE87F" };

    private final GUIBridge bridge;
    private final StackPane root;

    // ── Mutable UI state ──────────────────────────────────────────────────
    private int playerCount = 3;

    // Per-slot: name field, selected color index, dot buttons
    private final TextField[]   nameFields   = new TextField[4];
    private final int[]         selectedColor = new int[]{ 0, 1, 2, 3 };
    private final Circle[][]    colorDots    = new Circle[4][4];

    // Plugin paths (null = not loaded)
    private String mapPluginPath = null;
    private String botPluginPath = null;

    // Plugin status labels
    private Label mapPluginLabel;
    private Label botPluginLabel;

    // Player rows — shown/hidden when count changes
    private final HBox[] playerRows = new HBox[4];

    // Container rebuilt when player count changes
    private VBox playerSlotsBox;

    public LobbyController(GUIBridge bridge) {
        this.bridge = bridge;
        root = new StackPane();
        root.setPrefSize(1100, 700);
        root.setMinSize(1100, 700);
        root.getStylesheets().add(
            getClass().getResource("/css/theme.css").toExternalForm()
        );

        buildBackground();
        buildContent(bridge.getLobbyState());
    }

    public StackPane getRoot() {
        return root;
    }

    // ── Background ────────────────────────────────────────────────────────

    private void buildBackground() {
        // Hex-tile pattern: repeated small rectangles to evoke the game board
        Pane patternPane = new Pane();
        patternPane.setPrefSize(1100, 700);
        patternPane.setStyle("-fx-background-color: #0D1F38;");

        // Subtle dot-grid overlay for depth
        for (int x = 0; x < 1100; x += 48) {
            for (int y = 0; y < 700; y += 48) {
                Circle dot = new Circle(x, y, 1.2);
                dot.setFill(Color.rgb(255, 255, 255, 0.04));
                patternPane.getChildren().add(dot);
            }
        }
        root.getChildren().add(patternPane);

        // Radial vignette — darker edges, lighter center
        Rectangle vignette = new Rectangle(1100, 700);
        vignette.setStyle(
            "-fx-fill: radial-gradient(center 50% 50%, radius 70%, " +
            "transparent 0%, rgba(5,12,24,0.55) 100%);"
        );
        root.getChildren().add(vignette);
    }

    // ── Main content ──────────────────────────────────────────────────────

    private void buildContent(LobbyStateDTO state) {
        // Outer centering wrapper
        VBox outerWrapper = new VBox();
        outerWrapper.setAlignment(Pos.CENTER);
        outerWrapper.setPrefSize(1100, 700);

        // Card container
        HBox card = new HBox(48);
        card.setAlignment(Pos.TOP_LEFT);
        card.setMaxWidth(760);
        card.setMaxHeight(440);
        card.setPadding(new Insets(40, 44, 40, 44));
        card.setStyle(
            "-fx-background-color: rgba(17,34,64,0.92);" +
            "-fx-background-radius: 8px;" +
            "-fx-effect: dropshadow(gaussian, rgba(0,0,0,0.55), 32, 0.2, 0, 8);"
        );

        card.getChildren().addAll(
            buildSessionPanel(state),
            buildDivider(),
            buildPluginPanel(state)
        );

        outerWrapper.getChildren().add(card);
        root.getChildren().add(outerWrapper);
    }

    // ── Left panel: Session Setup ─────────────────────────────────────────

    private VBox buildSessionPanel(LobbyStateDTO state) {
        VBox panel = new VBox(0);
        panel.setPrefWidth(300);
        panel.setAlignment(Pos.TOP_LEFT);

        Label sectionTitle = sectionLabel("SESSION SETUP");
        panel.getChildren().add(sectionTitle);

        // ── Number of players ──
        Label countLabel = fieldLabel("NUMBER OF PLAYERS");
        VBox.setMargin(countLabel, new Insets(20, 0, 6, 0));

        ComboBox<String> countBox = new ComboBox<>();
        countBox.getItems().addAll("3 PLAYERS", "4 PLAYERS");
        countBox.setValue("3 PLAYERS");
        countBox.setPrefWidth(260);
        countBox.setStyle(
            "-fx-font-family: 'Exo2'; -fx-font-size: 13px;" +
            "-fx-background-color: rgba(27,52,97,0.8);" +
            "-fx-border-color: rgba(90,171,255,0.25); -fx-border-width: 1px;" +
            "-fx-border-radius: 3px; -fx-background-radius: 3px;" +
            "-fx-text-fill: #F0F4FF; -fx-cursor: hand;"
        );
        countBox.setOnAction(e -> {
            playerCount = countBox.getValue().startsWith("3") ? 3 : 4;
            refreshPlayerRows();
        });

        // ── Player name + color rows ──
        Label nameLabel = fieldLabel("PLAYERS NAME");
        VBox.setMargin(nameLabel, new Insets(20, 0, 8, 0));

        playerSlotsBox = new VBox(8);
        buildPlayerRows(state);

        panel.getChildren().addAll(countLabel, countBox, nameLabel, playerSlotsBox);
        return panel;
    }

    // ── Player rows ───────────────────────────────────────────────────────

    private void buildPlayerRows(LobbyStateDTO state) {
        playerSlotsBox.getChildren().clear();

        for (int i = 0; i < 4; i++) {
            HBox row = buildPlayerRow(i, state.players().get(i));
            playerRows[i] = row;
        }
        refreshPlayerRows();
    }

    private HBox buildPlayerRow(int index, PlayerSlotDTO slot) {
        HBox row = new HBox(10);
        row.setAlignment(Pos.CENTER_LEFT);

        // Name field
        TextField nameField = new TextField(slot.name());
        nameField.setPromptText("Enter Name...");
        nameField.setPrefWidth(160);
        nameField.setStyle(
            "-fx-font-family: 'Exo2'; -fx-font-size: 13px;" +
            "-fx-background-color: rgba(27,52,97,0.6);" +
            "-fx-border-color: rgba(90,171,255,0.20); -fx-border-width: 1px;" +
            "-fx-border-radius: 3px; -fx-background-radius: 3px;" +
            "-fx-text-fill: #F0F4FF; -fx-prompt-text-fill: rgba(122,147,184,0.5);"
        );
        nameFields[index] = nameField;

        // Color dots
        HBox dotRow = new HBox(6);
        dotRow.setAlignment(Pos.CENTER_LEFT);

        for (int c = 0; c < 4; c++) {
            Circle dot = new Circle(8);
            colorDots[index][c] = dot;
            final int colorIdx = c;
            dot.setOnMouseClicked(e -> onColorSelected(index, colorIdx));
            dot.setStyle("-fx-cursor: hand;");
            dotRow.getChildren().add(dot);
        }

        refreshColorDots(index);
        row.getChildren().addAll(nameField, dotRow);
        return row;
    }

    private void refreshPlayerRows() {
        playerSlotsBox.getChildren().clear();
        for (int i = 0; i < playerCount; i++) {
            playerSlotsBox.getChildren().add(playerRows[i]);
        }
    }

    // ── Color selection logic (exclusive) ────────────────────────────────

    private void onColorSelected(int playerIndex, int colorIndex) {
        // Check if this color is already taken by another active player
        for (int i = 0; i < playerCount; i++) {
            if (i != playerIndex && selectedColor[i] == colorIndex) {
                return; // color taken — ignore click
            }
        }
        selectedColor[playerIndex] = colorIndex;

        // Refresh dots for all active rows so taken colors dim correctly
        for (int i = 0; i < playerCount; i++) {
            refreshColorDots(i);
        }
    }

    private void refreshColorDots(int playerIndex) {
        for (int c = 0; c < 4; c++) {
            Circle dot = colorDots[playerIndex][c];
            boolean isSelected = (selectedColor[playerIndex] == c);

            // Check if this color is taken by another active player
            boolean takenByOther = false;
            for (int i = 0; i < playerCount; i++) {
                if (i != playerIndex && selectedColor[i] == c) {
                    takenByOther = true;
                    break;
                }
            }

            if (isSelected) {
                dot.setFill(Color.web(COLOR_HEX[c]));
                dot.setStroke(Color.WHITE);
                dot.setStrokeWidth(2);
                dot.setOpacity(1.0);
            } else if (takenByOther) {
                // Dimmed — unavailable
                dot.setFill(Color.web(COLOR_HEX[c]));
                dot.setStroke(Color.TRANSPARENT);
                dot.setStrokeWidth(0);
                dot.setOpacity(0.2);
            } else {
                // Available but not selected
                dot.setFill(Color.web(COLOR_HEX[c]));
                dot.setStroke(Color.TRANSPARENT);
                dot.setStrokeWidth(0);
                dot.setOpacity(0.55);
            }
        }
    }

    // ── Vertical divider ─────────────────────────────────────────────────

    private Region buildDivider() {
        Region div = new Region();
        div.setPrefWidth(1);
        div.setStyle("-fx-background-color: rgba(90,171,255,0.12);");
        VBox.setVgrow(div, Priority.ALWAYS);
        HBox.setHgrow(div, Priority.NEVER);
        div.setMinHeight(360);
        return div;
    }

    // ── Right panel: Plugin Matrix ────────────────────────────────────────

    private VBox buildPluginPanel(LobbyStateDTO state) {
        VBox panel = new VBox(0);
        panel.setPrefWidth(300);
        panel.setAlignment(Pos.TOP_LEFT);

        Label sectionTitle = sectionLabel("PLUGIN MATRIX");
        panel.getChildren().add(sectionTitle);

        // ── Map plugin ──
        Label envLabel = fieldLabel("ENVIRONMENT DATA");
        VBox.setMargin(envLabel, new Insets(20, 0, 8, 0));

        mapPluginLabel = new Label(state.mapPluginLoaded()
            ? state.mapPluginName() : "No plugin loaded");
        VBox mapSlot = buildPluginSlot("Load Map Plugin (.jar)", mapPluginLabel, () -> {
            File f = openJarChooser("Load Map Generator Plugin");
            if (f != null) {
                mapPluginPath = f.getAbsolutePath();
                mapPluginLabel.setText(f.getName());
                mapPluginLabel.setStyle(mapPluginLabel.getStyle()
                    .replace("#7A93B8", "#2AE87F"));
            }
        });

        // ── Bot plugin ──
        Label botLabel = fieldLabel("AUTOMATON INTELLIGENCE");
        VBox.setMargin(botLabel, new Insets(20, 0, 8, 0));

        botPluginLabel = new Label(state.botPluginLoaded()
            ? state.botPluginName() : "No plugin loaded");
        VBox botSlot = buildPluginSlot("Load Bot Plugin (.jar)", botPluginLabel, () -> {
            File f = openJarChooser("Load Bot Plugin");
            if (f != null) {
                botPluginPath = f.getAbsolutePath();
                botPluginLabel.setText(f.getName());
                botPluginLabel.setStyle(botPluginLabel.getStyle()
                    .replace("#7A93B8", "#2AE87F"));
            }
        });

        // ── Start Game button ──
        Button btnStart = new Button("START GAME");
        btnStart.getStyleClass().add("br-btn-primary");
        btnStart.setPrefWidth(220);
        VBox.setMargin(btnStart, new Insets(32, 0, 0, 0));
        btnStart.setOnAction(e -> onStartGame());

        panel.getChildren().addAll(
            envLabel, mapSlot,
            botLabel, botSlot,
            btnStart
        );
        return panel;
    }

    private VBox buildPluginSlot(String slotLabel, Label statusLabel, Runnable onBrowse) {
        VBox slot = new VBox(6);
        slot.setPadding(new Insets(12, 14, 12, 14));
        slot.setStyle(
            "-fx-background-color: rgba(27,52,97,0.5);" +
            "-fx-border-color: rgba(90,171,255,0.18);" +
            "-fx-border-width: 1px; -fx-border-style: dashed;" +
            "-fx-border-radius: 4px; -fx-background-radius: 4px;"
        );

        HBox row = new HBox(10);
        row.setAlignment(Pos.CENTER_LEFT);

        Label nameLabel = new Label(slotLabel);
        nameLabel.setStyle(
            "-fx-font-family: 'Exo2'; -fx-font-size: 13px; -fx-text-fill: #F0F4FF;"
        );
        HBox.setHgrow(nameLabel, Priority.ALWAYS);

        // Browse icon button
        Button browseBtn = new Button("⬆");
        browseBtn.setStyle(
            "-fx-font-size: 12px; -fx-text-fill: #5AABFF;" +
            "-fx-background-color: rgba(42,127,232,0.15);" +
            "-fx-border-color: rgba(42,127,232,0.35); -fx-border-width: 1px;" +
            "-fx-border-radius: 3px; -fx-background-radius: 3px;" +
            "-fx-cursor: hand; -fx-padding: 4px 8px;"
        );
        browseBtn.setOnAction(e -> onBrowse.run());

        row.getChildren().addAll(nameLabel, browseBtn);

        statusLabel.setStyle(
            "-fx-font-family: 'Exo2'; -fx-font-size: 11px; -fx-text-fill: #7A93B8;"
        );

        slot.getChildren().addAll(row, statusLabel);
        return slot;
    }

    private File openJarChooser(String title) {
        FileChooser chooser = new FileChooser();
        chooser.setTitle(title);
        chooser.getExtensionFilters().add(
            new FileChooser.ExtensionFilter("JAR Files", "*.jar")
        );
        return chooser.showOpenDialog(SceneManager.getInstance().getStage());
    }

    // ── Start Game ────────────────────────────────────────────────────────

    private void onStartGame() {
        // Validate: all active players must have a name
        for (int i = 0; i < playerCount; i++) {
            String name = nameFields[i].getText().trim();
            if (name.isEmpty()) {
                nameFields[i].setStyle(nameFields[i].getStyle() +
                    "-fx-border-color: #E84C2A;");
                return;
            }
        }

        List<PlayerSlotDTO> players = new ArrayList<>();
        for (int i = 0; i < playerCount; i++) {
            players.add(new PlayerSlotDTO(
                i,
                nameFields[i].getText().trim(),
                COLOR_HEX[selectedColor[i]],
                false,
                true
            ));
        }

        LobbyConfigDTO config = new LobbyConfigDTO(players, mapPluginPath, botPluginPath);
        bridge.startGame(config);
        // Navigation to game screen goes here once GameController is ready
        System.out.println("[LobbyController] startGame dispatched — game screen coming soon");
    }

    // ── Style helpers ─────────────────────────────────────────────────────

    private Label sectionLabel(String text) {
        Label lbl = new Label(text);
        lbl.setStyle(
            "-fx-font-family: 'Exo2-Bold'; -fx-font-size: 11px;" +
            "-fx-text-fill: #7A93B8; -fx-letter-spacing: 2px;"
        );
        return lbl;
    }

    private Label fieldLabel(String text) {
        Label lbl = new Label(text);
        lbl.setStyle(
            "-fx-font-family: 'Exo2-Bold'; -fx-font-size: 10px;" +
            "-fx-text-fill: #5A7399;"
        );
        return lbl;
    }
}