package org.banana_republic.gui.controller;

import java.io.File;
import java.util.List;

import org.banana_republic.audio.AudioEngine;
import org.banana_republic.audio.SfxEvent;
import org.banana_republic.gui.bridge.GUIBridge;
import org.banana_republic.gui.dto.PluginStatusDTO;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Slider;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.Window;

public class SettingsPluginsDialogController {
    private final GUIBridge bridge;
    private final Stage dialog;
    private final VBox pluginListBox = new VBox(8);
    private final Label statusLabel = new Label("");
    private String pendingSavePath;
    private File lastPluginDirectory;
    private Slider bgmSlider;
    private Slider sfxSlider;
    private CheckBox muteCheckBox;

    public SettingsPluginsDialogController(GUIBridge bridge) {
        this.bridge = bridge;
        this.dialog = new Stage();
        build();
    }

    public void show(Window owner) {
        if (owner != null) {
            dialog.initOwner(owner);
        }
        refreshPluginList();
        dialog.showAndWait();
    }

    private void build() {
        dialog.initModality(Modality.APPLICATION_MODAL);
        dialog.setTitle("Settings & Plugins");
        dialog.setResizable(false);

        VBox root = new VBox(14);
        root.getStyleClass().add("gm-dialog-root");
        root.setPadding(new Insets(26, 34, 18, 34));

        HBox titleRow = new HBox(12);
        titleRow.setAlignment(Pos.CENTER_LEFT);
        Label titleIcon = new Label("▣");
        titleIcon.getStyleClass().add("gm-dialog-title-icon");
        Label title = new Label("SETTINGS & PLUGINS");
        title.getStyleClass().add("gm-dialog-title");
        titleRow.getChildren().addAll(titleIcon, title);

        HBox actionCards = new HBox(18);
        actionCards.setAlignment(Pos.CENTER);
        actionCards.getChildren().addAll(
            actionCard("▣", "Save Current\nGame", "SAVE STATE", "gm-dialog-save-icon", this::chooseSavePath),
            actionCard("✿", "Load Card\nPlugin (.jar)", "BROWSE\nFILES", "gm-dialog-plugin-icon", this::loadPlugin)
        );

        VBox audioPanel = buildAudioPanel();

        VBox pluginPanel = new VBox(8);
        pluginPanel.getStyleClass().add("gm-dialog-list-panel");
        pluginPanel.setPadding(new Insets(12));

        ScrollPane pluginScroll = new ScrollPane(pluginListBox);
        pluginScroll.getStyleClass().add("gm-dialog-scroll");
        pluginScroll.setFitToWidth(true);
        pluginScroll.setPrefHeight(78);
        pluginScroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);

        statusLabel.getStyleClass().add("gm-dialog-status");

        pluginPanel.getChildren().addAll(pluginScroll, statusLabel);

        Region footerLine = new Region();
        footerLine.getStyleClass().add("gm-dialog-footer-line");
        footerLine.setMinHeight(1);

        HBox footer = new HBox(12);
        footer.setAlignment(Pos.CENTER_RIGHT);
        Label cancelBtn = dialogButton("CANCEL", "gm-dialog-btn-secondary");
        cancelBtn.setOnMouseClicked(e -> dialog.close());
        Label applyBtn = dialogButton("✓  APPLY CHANGES", "gm-dialog-btn-primary");
        applyBtn.setOnMouseClicked(e -> applyAndClose());
        footer.getChildren().addAll(cancelBtn, applyBtn);

        root.getChildren().addAll(titleRow, actionCards, audioPanel, pluginPanel, footerLine, footer);

        Scene scene = new Scene(root, 560, 500);
        scene.getStylesheets().addAll(
            getClass().getResource("/css/theme.css").toExternalForm(),
            getClass().getResource("/css/game.css").toExternalForm()
        );
        dialog.setScene(scene);
    }

    private VBox buildAudioPanel() {
        AudioEngine audio = AudioEngine.getInstance();

        VBox panel = new VBox(10);
        panel.getStyleClass().add("gm-dialog-audio-panel");
        panel.setPadding(new Insets(12));

        HBox header = new HBox(8);
        header.setAlignment(Pos.CENTER_LEFT);
        Label title = new Label("AUDIO SETTINGS");
        title.getStyleClass().add("gm-dialog-audio-title");
        Region headerSpacer = new Region();
        HBox.setHgrow(headerSpacer, Priority.ALWAYS);

        muteCheckBox = new CheckBox("Mute All");
        muteCheckBox.getStyleClass().add("gm-dialog-audio-check");
        muteCheckBox.setSelected(audio.isMuted());
        muteCheckBox.selectedProperty().addListener((obs, oldValue, muted) -> {
            audio.setMuted(muted);
            statusLabel.setText(muted ? "Audio muted." : "Audio unmuted.");
        });
        header.getChildren().addAll(title, headerSpacer, muteCheckBox);

        bgmSlider = audioSlider(audio.getBgmVolume());
        bgmSlider.valueProperty().addListener((obs, oldValue, value) ->
            audio.setBgmVolume(value.doubleValue() / 100.0)
        );

        sfxSlider = audioSlider(audio.getSfxVolume());
        sfxSlider.valueProperty().addListener((obs, oldValue, value) ->
            audio.setSfxVolume(value.doubleValue() / 100.0)
        );
        sfxSlider.setOnMouseReleased(e -> audio.playSfx(SfxEvent.BUILD));

        panel.getChildren().addAll(
            header,
            audioRow("BGM", bgmSlider),
            audioRow("SFX", sfxSlider)
        );
        return panel;
    }

    private Slider audioSlider(double value) {
        Slider slider = new Slider(0, 100, value * 100.0);
        slider.getStyleClass().add("gm-dialog-audio-slider");
        slider.setShowTickMarks(false);
        slider.setShowTickLabels(false);
        slider.setBlockIncrement(5);
        slider.setMajorTickUnit(25);
        return slider;
    }

    private HBox audioRow(String labelText, Slider slider) {
        HBox row = new HBox(12);
        row.setAlignment(Pos.CENTER_LEFT);

        Label label = new Label(labelText);
        label.getStyleClass().add("gm-dialog-audio-label");
        label.setMinWidth(44);

        Label valueLabel = new Label(formatVolume(slider.getValue()));
        valueLabel.getStyleClass().add("gm-dialog-audio-value");
        valueLabel.setMinWidth(42);
        slider.valueProperty().addListener((obs, oldValue, value) ->
            valueLabel.setText(formatVolume(value.doubleValue()))
        );

        HBox.setHgrow(slider, Priority.ALWAYS);
        row.getChildren().addAll(label, slider, valueLabel);
        return row;
    }

    private String formatVolume(double value) {
        return Math.round(value) + "%";
    }

    private VBox actionCard(String icon, String title, String buttonText, String iconStyle, Runnable action) {
        VBox card = new VBox(14);
        card.getStyleClass().add("gm-dialog-action-card");
        card.setAlignment(Pos.CENTER);
        card.setPadding(new Insets(20, 18, 18, 18));
        card.setPrefSize(205, 160);

        StackPane iconBox = new StackPane();
        iconBox.getStyleClass().add(iconStyle);
        iconBox.setPrefSize(34, 34);
        iconBox.setMaxSize(34, 34);
        Label iconLabel = new Label(icon);
        iconLabel.getStyleClass().add("gm-dialog-action-icon-label");
        iconBox.getChildren().add(iconLabel);

        Label titleLabel = new Label(title);
        titleLabel.getStyleClass().add("gm-dialog-action-title");
        titleLabel.setAlignment(Pos.CENTER);

        Label actionBtn = dialogButton(buttonText, "gm-dialog-action-button");
        actionBtn.setOnMouseClicked(e -> action.run());

        card.getChildren().addAll(iconBox, titleLabel, actionBtn);
        return card;
    }

    private Label dialogButton(String text, String styleClass) {
        Label button = new Label(text);
        button.getStyleClass().add(styleClass);
        return button;
    }

    private void applyAndClose() {
        if (pendingSavePath != null) {
            try {
                bridge.saveCurrentGame(pendingSavePath);
            } catch (RuntimeException ex) {
                statusLabel.setText("Save failed: " + ex.getMessage());
                return;
            }
        }
        dialog.close();
    }

    private void chooseSavePath() {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Save Current Game");
        chooser.getExtensionFilters().add(
            new FileChooser.ExtensionFilter("Banana Republic Save", "*.json")
        );
        chooser.setInitialFileName("banana-republic-save.json");

        File file = chooser.showSaveDialog(dialog);
        if (file == null) {
            return;
        }

        pendingSavePath = file.getAbsolutePath();
        statusLabel.setText("Will save to: " + pendingSavePath);
    }

    private void loadPlugin() {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Load Experiment Card Plugin");
        chooser.getExtensionFilters().add(
            new FileChooser.ExtensionFilter("JAR Files", "*.jar")
        );
        File initialDirectory = lastPluginDirectory != null
            ? lastPluginDirectory
            : defaultPluginDirectory();
        if (initialDirectory != null && initialDirectory.isDirectory()) {
            chooser.setInitialDirectory(initialDirectory);
        }

        File file = chooser.showOpenDialog(dialog);
        if (file == null) {
            return;
        }
        if (file.getParentFile() != null) {
            lastPluginDirectory = file.getParentFile();
        }

        try {
            PluginStatusDTO loaded = bridge.loadExperimentCardPlugin(file.getAbsolutePath());
            statusLabel.setText("Loaded " + loaded.fileName() + " (" + loaded.loadedCardCount() + " card(s))");
            refreshPluginList();
        } catch (RuntimeException ex) {
            statusLabel.setText("Failed to load plugin: " + ex.getMessage());
        }
    }

    private File defaultPluginDirectory() {
        List<File> candidates = List.of(
            new File("plugins"),
            new File("target"),
            new File("bots/GreedyBot/target"),
            new File(".").getAbsoluteFile()
        );
        for (File candidate : candidates) {
            if (candidate.isDirectory()) {
                return candidate;
            }
        }
        return null;
    }

    private void refreshPluginList() {
        pluginListBox.getChildren().clear();
        List<PluginStatusDTO> plugins = bridge.getLoadedPlugins();
        if (plugins.isEmpty()) {
            Label empty = new Label(pendingSavePath == null
                    ? "No plugins loaded. Save or load a plugin to update this panel."
                    : "No plugins loaded.");
            empty.getStyleClass().add("gm-dialog-muted");
            pluginListBox.getChildren().add(empty);
            return;
        }

        for (PluginStatusDTO plugin : plugins) {
            pluginListBox.getChildren().add(pluginRow(plugin));
        }
    }

    private VBox pluginRow(PluginStatusDTO plugin) {
        VBox row = new VBox(4);
        row.getStyleClass().add("gm-dialog-plugin-row");
        row.setPadding(new Insets(8));

        HBox top = new HBox(8);
        top.setAlignment(Pos.CENTER_LEFT);
        Label name = new Label(plugin.fileName());
        name.getStyleClass().add("gm-dialog-plugin-name");
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        Label count = new Label(plugin.loadedCardCount() + " card(s)");
        count.getStyleClass().add("gm-dialog-chip");
        top.getChildren().addAll(name, spacer, count);

        Label path = new Label(plugin.filePath());
        path.getStyleClass().add("gm-dialog-plugin-path");
        path.setWrapText(true);

        row.getChildren().addAll(top, path);
        return row;
    }
}
