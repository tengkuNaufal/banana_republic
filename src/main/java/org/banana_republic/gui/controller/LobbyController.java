package org.banana_republic.gui.controller;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Rectangle;
import javafx.stage.FileChooser;
import org.banana_republic.core.PlayerStrategy;
import org.banana_republic.core.external.BotPluginLoader;
import org.banana_republic.gui.bridge.GUIBridge;
import org.banana_republic.gui.dto.LobbyConfigDTO;
import org.banana_republic.gui.dto.LobbyStateDTO;
import org.banana_republic.gui.dto.PlayerSlotDTO;
import org.banana_republic.gui.scene.SceneManager;

import java.io.File;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class LobbyController {

    private static final String[] COLOR_HEX = {
        "#E84C2A", "#2A7FE8", "#E8C42A", "#2AE87F"
    };

    private final GUIBridge bridge;
    private final StackPane root;

    // ── Mutable UI state ──────────────────────────────────────────────────
    private int playerCount = 3;
    private final TextField[]  nameFields    = new TextField[4];
    private final int[]        selectedColor = new int[]{ 0, 1, 2, 3 };
    private final Circle[][]   colorDots     = new Circle[4][4];
    private final VBox[]       playerRows    = new VBox[4];
    private VBox               playerSlotsBox;

    // Plugin paths (null = not loaded)
    private String mapPluginPath = null;
    private String botPluginPath = null;
    private File lastPluginDirectory = null;

    // Bot toggle state per player slot
    private final boolean[] isBot = new boolean[4];

    // Loaded bot strategies and their UI selectors
    private List<PlayerStrategy> loadedStrategies = new ArrayList<>();
    private List<String>         strategyNames    = new ArrayList<>();
    @SuppressWarnings("unchecked")
    private final ComboBox<String>[] strategyBoxes = new ComboBox[4];

    // Plugin status labels (updated after browse)
    private Label mapStatusLabel;
    private Label botStatusLabel;
    private VBox  mapSlot;
    private VBox  botSlot;

    // Start button — disabled until validation passes
    private Button btnStart;

    public LobbyController(GUIBridge bridge) {
        this.bridge = bridge;
        root = new StackPane();
        root.setPrefSize(1100, 700);
        root.setMinSize(1100, 700);
        root.getStyleClass().add("lb-root");
        root.getStylesheets().addAll(
            getClass().getResource("/css/theme.css").toExternalForm(),
            getClass().getResource("/css/lobby.css").toExternalForm()
        );

        buildBackground();
        buildHudCorners();
        buildScreenTitle();
        buildContent(bridge.getLobbyState());
        buildBackButton();
    }

    public StackPane getRoot() { return root; }

    // ── Background ────────────────────────────────────────────────────────

    private void buildBackground() {
        Pane dotGrid = new Pane();
        dotGrid.setPrefSize(1100, 700);
        dotGrid.setStyle("-fx-background-color: #060D1A;");
        for (int x = 0; x < 1100; x += 44) {
            for (int y = 0; y < 700; y += 44) {
                Circle dot = new Circle(x, y, 1.0);
                dot.setFill(Color.rgb(74, 158, 219, 0.045));
                dotGrid.getChildren().add(dot);
            }
        }
        root.getChildren().add(dotGrid);

        // Radial vignette
        Rectangle vig = new Rectangle(1100, 700);
        vig.setStyle(
            "-fx-fill: radial-gradient(center 50% 50%, radius 72%, " +
            "transparent 0%, rgba(4,9,18,0.6) 100%);"
        );
        root.getChildren().add(vig);
    }

    // ── HUD corners ───────────────────────────────────────────────────────

    private void buildHudCorners() {
        Region tl = new Region();
        tl.getStyleClass().add("lb-corner-tl");
        StackPane.setAlignment(tl, Pos.TOP_LEFT);
        StackPane.setMargin(tl, new Insets(14, 0, 0, 14));

        Region br = new Region();
        br.getStyleClass().add("lb-corner-br");
        StackPane.setAlignment(br, Pos.BOTTOM_RIGHT);
        StackPane.setMargin(br, new Insets(0, 14, 14, 0));

        root.getChildren().addAll(tl, br);
    }

    // ── Screen title ──────────────────────────────────────────────────────

    private void buildScreenTitle() {
        Label title = new Label("G A M E  S E T U P");
        title.getStyleClass().add("lb-screen-title");
        StackPane.setAlignment(title, Pos.TOP_CENTER);
        StackPane.setMargin(title, new Insets(28, 0, 0, 0));
        root.getChildren().add(title);
    }

    // ── Main content ──────────────────────────────────────────────────────

    private void buildContent(LobbyStateDTO state) {
        VBox outerWrapper = new VBox();
        outerWrapper.setAlignment(Pos.CENTER);
        outerWrapper.setPrefSize(1100, 700);

        HBox card = new HBox(44);
        card.getStyleClass().add("lb-card");
        card.setAlignment(Pos.TOP_LEFT);
        card.setMaxWidth(780);
        card.setPadding(new Insets(38, 44, 38, 44));

        card.getChildren().addAll(
            buildSessionPanel(state),
            buildDivider(),
            buildPluginPanel(state)
        );

        outerWrapper.getChildren().add(card);
        root.getChildren().add(outerWrapper);
    }

    // ── Session panel (left) ──────────────────────────────────────────────

    private VBox buildSessionPanel(LobbyStateDTO state) {
        VBox panel = new VBox(0);
        panel.setPrefWidth(310);
        panel.setAlignment(Pos.TOP_LEFT);

        Label sectionTitle = new Label("SESSION SETUP");
        sectionTitle.getStyleClass().add("lb-section-title");

        // Player count
        Label countLabel = new Label("NUMBER OF PLAYERS");
        countLabel.getStyleClass().add("lb-field-label");
        VBox.setMargin(countLabel, new Insets(22, 0, 7, 0));

        ComboBox<String> countBox = new ComboBox<>();
        countBox.getItems().addAll("3 PLAYERS", "4 PLAYERS");
        countBox.setValue("3 PLAYERS");
        countBox.setPrefWidth(268);
        countBox.getStyleClass().add("lb-combo-box");
        countBox.setOnAction(e -> {
            playerCount = countBox.getValue().startsWith("3") ? 3 : 4;
            refreshPlayerRows();
            validate();
        });

        // Player rows
        Label nameLabel = new Label("PLAYERS NAME");
        nameLabel.getStyleClass().add("lb-field-label");
        VBox.setMargin(nameLabel, new Insets(20, 0, 9, 0));

        playerSlotsBox = new VBox(9);
        buildAllPlayerRows(state);

        panel.getChildren().addAll(
            sectionTitle, countLabel, countBox, nameLabel, playerSlotsBox
        );
        return panel;
    }

    // ── Player rows ───────────────────────────────────────────────────────

    private void buildAllPlayerRows(LobbyStateDTO state) {
        for (int i = 0; i < 4; i++) {
            playerRows[i] = buildPlayerRow(i, state.players().get(i));
        }
        refreshPlayerRows();
    }

    private VBox buildPlayerRow(int index, PlayerSlotDTO slot) {
        final int i = index;

        TextField nameField = new TextField(slot.name());
        nameField.setPromptText(index == 0 ? "El Presidente..." : "Enter Name...");
        nameField.setPrefWidth(140);
        nameField.getStyleClass().add("lb-text-field");
        nameField.textProperty().addListener((obs, o, n) -> {
            nameField.getStyleClass().remove("lb-text-field-error");
            validate();
        });
        nameFields[index] = nameField;

        ComboBox<String> stratBox = new ComboBox<>();
        stratBox.setPromptText("Select strategy...");
        stratBox.setPrefWidth(160);
        stratBox.getStyleClass().add("lb-combo-box");
        stratBox.setVisible(false);
        stratBox.setManaged(false);
        if (!strategyNames.isEmpty()) {
            stratBox.getItems().setAll(strategyNames);
            stratBox.setValue(strategyNames.get(0));
        }
        strategyBoxes[index] = stratBox;

        Button botToggle = new Button("BOT");
        botToggle.getStyleClass().add("lb-btn-bot");
        botToggle.setPrefWidth(40);
        botToggle.setOnAction(e -> {
            isBot[i] = !isBot[i];
            if (isBot[i]) {
                botToggle.getStyleClass().setAll("lb-btn-bot", "lb-btn-bot-active");
                if (nameFields[i].getText().trim().isEmpty()) {
                    nameFields[i].setText("Bot " + (i + 1));
                }
                stratBox.setVisible(true);
                stratBox.setManaged(true);
            } else {
                botToggle.getStyleClass().setAll("lb-btn-bot");
                stratBox.setVisible(false);
                stratBox.setManaged(false);
            }
            validate();
        });

        HBox dotRow = new HBox(7);
        dotRow.setAlignment(Pos.CENTER_LEFT);
        for (int c = 0; c < 4; c++) {
            Circle dot = new Circle(7);
            colorDots[index][c] = dot;
            final int ci = c;
            dot.setOnMouseClicked(e -> onColorSelected(index, ci));
            dot.setStyle("-fx-cursor: hand;");
            dotRow.getChildren().add(dot);
        }
        refreshColorDots(index);

        HBox topRow = new HBox(10);
        topRow.setAlignment(Pos.CENTER_LEFT);
        topRow.getChildren().addAll(nameField, botToggle, dotRow);

        VBox wrapper = new VBox(5);
        wrapper.getChildren().addAll(topRow, stratBox);
        return wrapper;
    }

    private void refreshPlayerRows() {
        playerSlotsBox.getChildren().clear();
        for (int i = 0; i < playerCount; i++) {
            playerSlotsBox.getChildren().add(playerRows[i]);
        }
    }

    // ── Color selection ───────────────────────────────────────────────────

    private void onColorSelected(int playerIndex, int colorIndex) {
        for (int i = 0; i < playerCount; i++) {
            if (i != playerIndex && selectedColor[i] == colorIndex) return;
        }
        selectedColor[playerIndex] = colorIndex;
        for (int i = 0; i < playerCount; i++) refreshColorDots(i);
    }

    private void refreshColorDots(int playerIndex) {
        for (int c = 0; c < 4; c++) {
            Circle dot = colorDots[playerIndex][c];
            boolean isSelected   = (selectedColor[playerIndex] == c);
            boolean takenByOther = false;
            for (int i = 0; i < playerCount; i++) {
                if (i != playerIndex && selectedColor[i] == c) {
                    takenByOther = true;
                    break;
                }
            }
            dot.setFill(Color.web(COLOR_HEX[c]));
            if (isSelected) {
                dot.setStroke(Color.WHITE);
                dot.setStrokeWidth(2);
                dot.setOpacity(1.0);
            } else if (takenByOther) {
                dot.setStroke(Color.TRANSPARENT);
                dot.setStrokeWidth(0);
                dot.setOpacity(0.18);
            } else {
                dot.setStroke(Color.TRANSPARENT);
                dot.setStrokeWidth(0);
                dot.setOpacity(0.5);
            }
        }
    }

    // ── Divider ───────────────────────────────────────────────────────────

    private Region buildDivider() {
        Region div = new Region();
        div.getStyleClass().add("lb-divider");
        div.setMinHeight(360);
        HBox.setHgrow(div, Priority.NEVER);
        return div;
    }

    // ── Plugin panel (right) ──────────────────────────────────────────────

    private VBox buildPluginPanel(LobbyStateDTO state) {
        VBox panel = new VBox(0);
        panel.setPrefWidth(310);
        panel.setAlignment(Pos.TOP_LEFT);

        Label sectionTitle = new Label("PLUGIN MATRIX");
        sectionTitle.getStyleClass().add("lb-section-title");

        // Map plugin
        Label envLabel = new Label("ENVIRONMENT DATA");
        envLabel.getStyleClass().add("lb-field-label");
        VBox.setMargin(envLabel, new Insets(22, 0, 8, 0));

        mapStatusLabel = new Label("No plugin loaded");
        mapStatusLabel.getStyleClass().add("lb-plugin-status");
        mapSlot = buildPluginSlot("Load Map Plugin (.jar)", mapStatusLabel, this::onLoadMapPlugin);

        // Bot plugin
        Label botLabel = new Label("AUTOMATON INTELLIGENCE");
        botLabel.getStyleClass().add("lb-field-label");
        VBox.setMargin(botLabel, new Insets(18, 0, 8, 0));

        botStatusLabel = new Label("No plugin loaded");
        botStatusLabel.getStyleClass().add("lb-plugin-status");
        botSlot = buildPluginSlot("Load Bot Plugin (.jar)", botStatusLabel, this::onLoadBotPlugin);

        // Start button
        btnStart = new Button("START GAME");
        btnStart.getStyleClass().add("lb-btn-start");
        btnStart.setPrefWidth(240);
        btnStart.setDisable(true);
        VBox.setMargin(btnStart, new Insets(30, 0, 0, 0));
        btnStart.setOnAction(e -> onStartGame());

        panel.getChildren().addAll(
            sectionTitle,
            envLabel, mapSlot,
            botLabel, botSlot,
            btnStart
        );
        return panel;
    }

    private VBox buildPluginSlot(String label, Label statusLabel, Runnable onBrowse) {
        VBox slot = new VBox(7);
        slot.getStyleClass().add("lb-plugin-slot");

        HBox row = new HBox(10);
        row.setAlignment(Pos.CENTER_LEFT);

        Label nameLabel = new Label(label);
        nameLabel.getStyleClass().add("lb-plugin-name");
        HBox.setHgrow(nameLabel, Priority.ALWAYS);

        Button browseBtn = new Button("BROWSE");
        browseBtn.getStyleClass().add("lb-btn-browse");
        browseBtn.setOnAction(e -> onBrowse.run());

        row.getChildren().addAll(nameLabel, browseBtn);
        slot.getChildren().addAll(row, statusLabel);
        return slot;
    }

    // ── Plugin loading ────────────────────────────────────────────────────

    private void onLoadMapPlugin() {
        File f = openJarChooser("Load Map Generator Plugin");
        if (f == null) return;
        mapPluginPath = f.getAbsolutePath();
        mapStatusLabel.setText(f.getName());
        mapStatusLabel.getStyleClass().setAll("lb-plugin-status-loaded");
        mapSlot.getStyleClass().setAll("lb-plugin-slot", "lb-plugin-slot-loaded");
    }

    private void onLoadBotPlugin() {
        File f = openJarChooser("Load Bot Strategy Plugin");
        if (f == null) return;
        botPluginPath = f.getAbsolutePath();
        try {
            loadedStrategies = BotPluginLoader.loadFromJar(Path.of(botPluginPath));
            strategyNames = loadedStrategies.stream()
                .map(s -> s.getClass().getSimpleName())
                .collect(java.util.stream.Collectors.toList());

            for (int i = 0; i < 4; i++) {
                if (strategyBoxes[i] != null) {
                    strategyBoxes[i].getItems().setAll(strategyNames);
                    if (!strategyNames.isEmpty()) {
                        strategyBoxes[i].setValue(strategyNames.get(0));
                    }
                }
            }
            botStatusLabel.setText(f.getName() + " (" + loadedStrategies.size() + " strategi)");
        } catch (Exception e) {
            botStatusLabel.setText("Gagal memuat: " + e.getMessage());
        }
        botStatusLabel.getStyleClass().setAll("lb-plugin-status-loaded");
        botSlot.getStyleClass().setAll("lb-plugin-slot", "lb-plugin-slot-loaded");
    }

    private File openJarChooser(String title) {
        FileChooser fc = new FileChooser();
        fc.setTitle(title);
        fc.getExtensionFilters().add(
            new FileChooser.ExtensionFilter("JAR Files", "*.jar")
        );
        File initialDirectory = lastPluginDirectory != null
            ? lastPluginDirectory
            : defaultPluginDirectory(title);
        if (initialDirectory != null && initialDirectory.isDirectory()) {
            fc.setInitialDirectory(initialDirectory);
        }

        File selected = fc.showOpenDialog(SceneManager.getInstance().getStage());
        if (selected != null && selected.getParentFile() != null) {
            lastPluginDirectory = selected.getParentFile();
        }
        return selected;
    }

    private File defaultPluginDirectory(String title) {
        List<File> candidates = new ArrayList<>();
        String lowerTitle = title == null ? "" : title.toLowerCase();
        if (lowerTitle.contains("bot")) {
            candidates.add(Path.of("bots", "GreedyBot", "target").toFile());
        }
        candidates.add(Path.of("target").toFile());
        candidates.add(Path.of("plugins").toFile());
        candidates.add(Path.of(".").toAbsolutePath().normalize().toFile());

        for (File candidate : candidates) {
            if (candidate.isDirectory()) {
                return candidate;
            }
        }
        return null;
    }

    // ── Validation ────────────────────────────────────────────────────────

    private void validate() {
        for (int i = 0; i < playerCount; i++) {
            if (nameFields[i] == null) { btnStart.setDisable(true); return; }
            if (nameFields[i].getText().trim().isEmpty()) {
                btnStart.setDisable(true);
                return;
            }
        }
        btnStart.setDisable(false);
    }

    // ── Back button ───────────────────────────────────────────────────────

    private void buildBackButton() {
        Button btnBack = new Button("← BACK");
        btnBack.getStyleClass().add("lb-btn-back");
        StackPane.setAlignment(btnBack, Pos.BOTTOM_LEFT);
        StackPane.setMargin(btnBack, new Insets(0, 0, 22, 28));
        btnBack.setOnAction(e ->
            SceneManager.getInstance().showMainMenu()
        );
        root.getChildren().add(btnBack);
    }

    // ── Start Game ────────────────────────────────────────────────────────

    private void onStartGame() {
        // Re-validate and highlight empty fields
        boolean valid = true;
        for (int i = 0; i < playerCount; i++) {
            if (nameFields[i].getText().trim().isEmpty()) {
                nameFields[i].getStyleClass().add("lb-text-field-error");
                valid = false;
            }
        }
        if (!valid) return;

        List<PlayerSlotDTO> players = new ArrayList<>();
        for (int i = 0; i < playerCount; i++) {
            players.add(new PlayerSlotDTO(
                i,
                nameFields[i].getText().trim(),
                COLOR_HEX[selectedColor[i]],
                isBot[i],
                true
            ));
        }

        Map<Integer, String> botStrategyNames = new HashMap<>();
        for (int i = 0; i < playerCount; i++) {
            if (isBot[i] && strategyBoxes[i] != null && strategyBoxes[i].getValue() != null) {
                botStrategyNames.put(i, strategyBoxes[i].getValue());
            }
        }

        LobbyConfigDTO config = new LobbyConfigDTO(players, mapPluginPath, botPluginPath, botStrategyNames);
        bridge.startGame(config);
        SceneManager.getInstance().showGame();
    }
}
