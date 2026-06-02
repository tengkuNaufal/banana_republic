package org.banana_republic.gui.controller;

import javafx.animation.*;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.control.Slider;
import javafx.scene.effect.GaussianBlur;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.paint.CycleMethod;
import javafx.scene.paint.LinearGradient;
import javafx.scene.paint.Stop;
import javafx.scene.shape.Rectangle;
import javafx.stage.FileChooser;
import javafx.util.Duration;

import org.banana_republic.audio.AudioEngine;
import org.banana_republic.audio.SfxEvent;
import org.banana_republic.gui.scene.SceneManager;

import java.io.File;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;

public class MainMenuController {

    private static final int W = 1100;
    private static final int H = 700;
    private static final int SLIDE_COUNT = 3;
    private static final int SLIDE_INTERVAL_MS = 3800;
    private static final int SLIDE_FADE_MS = 800;
    private static final int SLIDE_SIZE = 380; // square side length

    // Flavor texts that rotate with each slide
    private static final String[] FLAVORS = {
        "The islands are rich. The Nimons are ready.\nWho will found the Republic?",
        "Gather resources, build your empire,\noutmaneuver your rivals.",
        "Trade wisely. Build swiftly.\nStrike when the moment calls."
    };

    private final StackPane root;
    private final List<ImageView> slides = new ArrayList<>();
    private final List<StackPane> dots  = new ArrayList<>();
    private Label flavorLabel;
    private Label loadStatusLabel;
    private int currentSlide = 0;

    public MainMenuController() {
        root = new StackPane();
        root.setPrefSize(W, H);
        root.setMinSize(W, H);
        root.getStyleClass().add("mm-root");
        root.getStylesheets().addAll(
            getClass().getResource("/css/theme.css").toExternalForm(),
            getClass().getResource("/css/mainmenu.css").toExternalForm()
        );

        buildBackground();
        buildHudCorners();
        buildLayout();
        buildVersionLabel();
        buildEditorialStamp();

        startAutoSlide();
        playEntranceAnimation();
    }

    public StackPane getRoot() { return root; }

    // ── Background ──────────────────────────────────────────────────────────

    private void buildBackground() {
        // BG image blurred
        URL bgUrl = getClass().getResource("/assets/images/mainmenubg.jpg");
        if (bgUrl != null) {
            ImageView bg = new ImageView(
                new Image(bgUrl.toExternalForm(), W, H, false, true)
            );
            bg.setFitWidth(W);
            bg.setFitHeight(H);
            bg.setEffect(new GaussianBlur(10));
            root.getChildren().add(bg);
        }

        // Deep dark overlay
        Rectangle dark = new Rectangle(W, H,
            Color.rgb(6, 13, 26, 0.88));
        root.getChildren().add(dark);

        // Left-to-center gradient so left panel stays readable
        Rectangle grad = new Rectangle(W, H);
        grad.setFill(new LinearGradient(
            0, 0, 1, 0, true, CycleMethod.NO_CYCLE,
            new Stop(0.00, Color.rgb(6, 13, 26, 0.70)),
            new Stop(0.42, Color.rgb(6, 13, 26, 0.40)),
            new Stop(1.00, Color.rgb(6, 13, 26, 0.00))
        ));
        root.getChildren().add(grad);
    }

    // ── HUD corner brackets ──────────────────────────────────────────────────

    private void buildHudCorners() {
        // Top-left bracket
        Region tl = new Region();
        tl.getStyleClass().add("mm-corner-tl");
        StackPane.setAlignment(tl, Pos.TOP_LEFT);
        StackPane.setMargin(tl, new Insets(16, 0, 0, 16));

        // Bottom-right bracket
        Region br = new Region();
        br.getStyleClass().add("mm-corner-br");
        StackPane.setAlignment(br, Pos.BOTTOM_RIGHT);
        StackPane.setMargin(br, new Insets(0, 16, 16, 0));

        root.getChildren().addAll(tl, br);
    }

    // ── Main two-column layout ───────────────────────────────────────────────

    private void buildLayout() {
        HBox columns = new HBox();
        columns.setPrefSize(W, H);
        columns.setAlignment(Pos.CENTER);

        VBox leftPanel  = buildLeftPanel();
        VBox rightPanel = buildRightPanel();

        HBox.setHgrow(leftPanel,  Priority.NEVER);
        HBox.setHgrow(rightPanel, Priority.ALWAYS);

        columns.getChildren().addAll(leftPanel, rightPanel);
        root.getChildren().add(columns);
    }

    // ── Left panel ──────────────────────────────────────────────────────────

    private VBox buildLeftPanel() {
        VBox panel = new VBox();
        panel.setAlignment(Pos.CENTER_LEFT);
        panel.setPrefWidth(480);
        panel.setPadding(new Insets(0, 0, 0, 72));
        panel.setSpacing(0);

        // Title
        Label title = new Label("BANANA\nREPUBLIC");
        title.getStyleClass().add("mm-title");
        title.setStyle("-fx-line-spacing: 2px;");

        // Subtitle
        Label subtitle = new Label("— A NIMONS CIVILIZATION GAME —");
        subtitle.getStyleClass().add("mm-subtitle");
        VBox.setMargin(subtitle, new Insets(8, 0, 0, 3));

        // Separator
        Region sep = new Region();
        sep.getStyleClass().add("mm-separator");
        sep.setPrefWidth(240);
        sep.setMaxWidth(240);
        VBox.setMargin(sep, new Insets(20, 0, 20, 0));

        // Flavor text
        flavorLabel = new Label(FLAVORS[0]);
        flavorLabel.getStyleClass().add("mm-flavor");
        flavorLabel.setMaxWidth(300);
        VBox.setMargin(flavorLabel, new Insets(0, 0, 24, 2));

        // Buttons
        Button btnNew  = menuButton("NEW GAME",  "mm-btn-primary");
        Button btnLoad = menuButton("LOAD GAME", "mm-btn-secondary");
        Button btnExit = menuButton("EXIT",       "mm-btn-ghost");
        loadStatusLabel = new Label("");
        loadStatusLabel.getStyleClass().add("mm-load-status");
        loadStatusLabel.setMaxWidth(300);
        loadStatusLabel.setWrapText(true);
        loadStatusLabel.setManaged(false);
        loadStatusLabel.setVisible(false);

        btnNew.setPrefWidth(230);
        btnLoad.setPrefWidth(230);
        btnExit.setPrefWidth(230);

        VBox.setMargin(btnLoad, new Insets(10, 0, 0, 0));
        VBox.setMargin(btnExit, new Insets(6,  0, 0, 0));
        VBox.setMargin(loadStatusLabel, new Insets(6, 0, 0, 2));

        VBox audioBox = buildAudioSettingsBox();
        VBox.setMargin(audioBox, new Insets(14, 0, 0, 0));

        // Session info box
        HBox sessionBox = buildSessionBox();
        VBox.setMargin(sessionBox, new Insets(14, 0, 0, 0));

        // Wire actions
        btnNew.setOnAction(e ->
            SceneManager.getInstance().showLobby()
        );
        btnLoad.setOnAction(e -> showLoadGameDialog());
        btnExit.setOnAction(e -> Platform.exit());

        panel.getChildren().addAll(
            title, subtitle, sep,
            flavorLabel,
            btnNew, btnLoad, btnExit, loadStatusLabel,
            audioBox,
            sessionBox
        );
        return panel;
    }

    private Button menuButton(String text, String styleClass) {
        Button btn = new Button(text);
        btn.getStyleClass().add(styleClass);
        return btn;
    }

    private VBox buildAudioSettingsBox() {
        AudioEngine audio = AudioEngine.getInstance();

        VBox box = new VBox(8);
        box.getStyleClass().add("mm-audio-box");
        box.setMaxWidth(230);

        HBox header = new HBox(8);
        header.setAlignment(Pos.CENTER_LEFT);
        Label title = new Label("AUDIO");
        title.getStyleClass().add("mm-audio-title");
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        CheckBox mute = new CheckBox("Mute");
        mute.getStyleClass().add("mm-audio-check");
        mute.setSelected(audio.isMuted());
        mute.selectedProperty().addListener((obs, oldValue, muted) -> audio.setMuted(muted));
        header.getChildren().addAll(title, spacer, mute);

        Slider bgmSlider = audioSlider(audio.getBgmVolume());
        bgmSlider.valueProperty().addListener((obs, oldValue, value) ->
            audio.setBgmVolume(value.doubleValue() / 100.0)
        );

        Slider sfxSlider = audioSlider(audio.getSfxVolume());
        sfxSlider.valueProperty().addListener((obs, oldValue, value) ->
            audio.setSfxVolume(value.doubleValue() / 100.0)
        );
        sfxSlider.setOnMouseReleased(e -> audio.playSfx(SfxEvent.BUILD));

        box.getChildren().addAll(
            header,
            audioControlRow("BGM", bgmSlider),
            audioControlRow("SFX", sfxSlider)
        );
        return box;
    }

    private Slider audioSlider(double value) {
        Slider slider = new Slider(0, 100, value * 100.0);
        slider.getStyleClass().add("mm-audio-slider");
        slider.setShowTickMarks(false);
        slider.setShowTickLabels(false);
        slider.setBlockIncrement(5);
        slider.setMajorTickUnit(25);
        return slider;
    }

    private HBox audioControlRow(String labelText, Slider slider) {
        HBox row = new HBox(8);
        row.setAlignment(Pos.CENTER_LEFT);

        Label label = new Label(labelText);
        label.getStyleClass().add("mm-audio-label");
        label.setMinWidth(30);

        Label value = new Label(formatVolume(slider.getValue()));
        value.getStyleClass().add("mm-audio-value");
        value.setMinWidth(36);

        slider.valueProperty().addListener((obs, oldValue, newValue) ->
            value.setText(formatVolume(newValue.doubleValue()))
        );
        HBox.setHgrow(slider, Priority.ALWAYS);

        row.getChildren().addAll(label, slider, value);
        return row;
    }

    private String formatVolume(double value) {
        return Math.round(value) + "%";
    }

    private void showLoadGameDialog() {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Load Saved Game");
        chooser.getExtensionFilters().add(
            new FileChooser.ExtensionFilter("Banana Republic Save", "*.json")
        );

        File file = chooser.showOpenDialog(SceneManager.getInstance().getStage());
        if (file == null) {
            return;
        }

        try {
            SceneManager.getInstance().getBridge().loadSavedGame(file.getAbsolutePath());
            setLoadStatus("Loaded " + file.getName(), false);
            SceneManager.getInstance().showGame();
        } catch (RuntimeException ex) {
            setLoadStatus("Load failed: " + ex.getMessage(), true);
        }
    }

    private void setLoadStatus(String message, boolean error) {
        loadStatusLabel.setText(message);
        loadStatusLabel.getStyleClass().setAll(error ? "mm-load-status-error" : "mm-load-status");
        loadStatusLabel.setManaged(true);
        loadStatusLabel.setVisible(true);
    }

    // ── Session info box ────────────────────────────────────────────────────

    private HBox buildSessionBox() {
        HBox box = new HBox(8);
        box.getStyleClass().add("mm-session-box");
        box.setAlignment(Pos.CENTER_LEFT);
        box.setMaxWidth(230);

        // Clock icon (unicode)
        Label icon = new Label("⏱");
        icon.getStyleClass().add("mm-session-label");

        Label lbl = new Label("LAST SESSION:");
        lbl.getStyleClass().add("mm-session-label");

        Label val = new Label("—");
        val.getStyleClass().add("mm-session-value");

        box.getChildren().addAll(icon, lbl, val);
        return box;
    }

    // ── Right panel — slider ─────────────────────────────────────────────────

    private VBox buildRightPanel() {
        VBox panel = new VBox(14);
        panel.setAlignment(Pos.CENTER);
        panel.setPadding(new Insets(0, 60, 0, 0));

        // Slide frame container
        StackPane frame = new StackPane();
        frame.getStyleClass().add("mm-slider-frame");
        frame.setPrefSize(SLIDE_SIZE, SLIDE_SIZE);
        frame.setMinSize(SLIDE_SIZE, SLIDE_SIZE);
        frame.setMaxSize(SLIDE_SIZE, SLIDE_SIZE);

        // Clip to rounded square
        Rectangle clip = new Rectangle(SLIDE_SIZE, SLIDE_SIZE);
        clip.setArcWidth(8);
        clip.setArcHeight(8);
        frame.setClip(clip);

        // Load slides
        for (int i = 1; i <= SLIDE_COUNT; i++) {
            URL url = getClass().getResource("/assets/images/mainmenu" + i + ".png");
            ImageView iv;
            if (url != null) {
                iv = new ImageView(
                    new Image(url.toExternalForm(), SLIDE_SIZE, SLIDE_SIZE, false, true)
                );
            } else {
                // Placeholder: dark tile with index number
                iv = placeholderSlide(i);
            }
            iv.setFitWidth(SLIDE_SIZE);
            iv.setFitHeight(SLIDE_SIZE);
            iv.setPreserveRatio(false);
            iv.setOpacity(i == 1 ? 1.0 : 0.0);
            slides.add(iv);
            frame.getChildren().add(iv);
        }

        // Corner tag on top of frame
        Label tag = new Label("TIPS & TRICKS");
        tag.getStyleClass().add("mm-slide-tag");
        StackPane.setAlignment(tag, Pos.TOP_RIGHT);
        StackPane.setMargin(tag, new Insets(8, 8, 0, 0));
        frame.getChildren().add(tag);

        // Dots below frame
        HBox dotRow = buildDotRow();

        panel.getChildren().addAll(frame, dotRow);
        return panel;
    }

    private ImageView placeholderSlide(int index) {
        // Dark placeholder rectangle — won't crash if assets missing
        javafx.scene.canvas.Canvas c =
            new javafx.scene.canvas.Canvas(SLIDE_SIZE, SLIDE_SIZE);
        var gc = c.getGraphicsContext2D();
        gc.setFill(javafx.scene.paint.Color.rgb(10, 22, 40));
        gc.fillRect(0, 0, SLIDE_SIZE, SLIDE_SIZE);
        gc.setFill(javafx.scene.paint.Color.rgb(74, 158, 219, 0.2));
        gc.setFont(javafx.scene.text.Font.font(48));
        gc.fillText(String.valueOf(index), SLIDE_SIZE / 2.0 - 14, SLIDE_SIZE / 2.0 + 16);
        // ImageView can't wrap Canvas — return blank ImageView, frame bg shows
        return new ImageView();
    }

    // ── Dot row ──────────────────────────────────────────────────────────────

    private HBox buildDotRow() {
        HBox row = new HBox(7);
        row.setAlignment(Pos.CENTER);
        for (int i = 0; i < SLIDE_COUNT; i++) {
            StackPane dot = new StackPane();
            dot.getStyleClass().add(i == 0 ? "mm-dot-active" : "mm-dot");
            dot.setPrefHeight(6);
            dots.add(dot);
            row.getChildren().add(dot);
        }
        return row;
    }

    private void updateDots(int active) {
        for (int i = 0; i < dots.size(); i++) {
            StackPane dot = dots.get(i);
            dot.getStyleClass().clear();
            boolean isActive = (i == active);
            dot.getStyleClass().add(isActive ? "mm-dot-active" : "mm-dot");
            dot.setPrefWidth(isActive ? 20 : 6);
        }
    }

    // ── Version + editorial labels ───────────────────────────────────────────

    private void buildVersionLabel() {
        Label ver = new Label("v0.1-alpha  ·  IF2010 OOP 2025/2026");
        ver.getStyleClass().add("mm-version");
        StackPane.setAlignment(ver, Pos.BOTTOM_RIGHT);
        StackPane.setMargin(ver, new Insets(0, 18, 14, 0));
        root.getChildren().add(ver);
    }

    private void buildEditorialStamp() {
        // Rotated vertical text on bottom-left — purely decorative
        Label stamp = new Label("IF2010  ·  OOP  ·  2025/2026");
        stamp.getStyleClass().add("mm-stamp");
        stamp.setRotate(-90);
        StackPane.setAlignment(stamp, Pos.BOTTOM_LEFT);
        StackPane.setMargin(stamp, new Insets(0, 0, 80, -60));
        root.getChildren().add(stamp);
    }

    // ── Auto-slide ───────────────────────────────────────────────────────────

    private void startAutoSlide() {
        Timeline timer = new Timeline(
            new KeyFrame(Duration.millis(SLIDE_INTERVAL_MS), e -> advanceSlide())
        );
        timer.setCycleCount(Timeline.INDEFINITE);
        timer.play();
    }

    private void advanceSlide() {
        int next = (currentSlide + 1) % SLIDE_COUNT;
        crossFade(currentSlide, next);
        updateFlavor(next);
        currentSlide = next;
        updateDots(currentSlide);
    }

    private void crossFade(int from, int to) {
        FadeTransition out = new FadeTransition(Duration.millis(SLIDE_FADE_MS), slides.get(from));
        out.setFromValue(1.0);
        out.setToValue(0.0);

        FadeTransition in = new FadeTransition(Duration.millis(SLIDE_FADE_MS), slides.get(to));
        in.setFromValue(0.0);
        in.setToValue(1.0);

        new ParallelTransition(out, in).play();
    }

    private void updateFlavor(int index) {
        // Cross-fade the flavor text too
        FadeTransition out = new FadeTransition(Duration.millis(300), flavorLabel);
        out.setFromValue(1.0);
        out.setToValue(0.0);
        out.setOnFinished(e -> {
            flavorLabel.setText(FLAVORS[index % FLAVORS.length]);
            FadeTransition in = new FadeTransition(Duration.millis(400), flavorLabel);
            in.setFromValue(0.0);
            in.setToValue(1.0);
            in.play();
        });
        out.play();
    }

    // ── Entrance animation ───────────────────────────────────────────────────

    private void playEntranceAnimation() {
        root.setOpacity(0);

        FadeTransition fade = new FadeTransition(Duration.millis(900), root);
        fade.setFromValue(0);
        fade.setToValue(1);

        TranslateTransition slide = new TranslateTransition(Duration.millis(750), root);
        slide.setFromX(-16);
        slide.setToX(0);
        slide.setInterpolator(Interpolator.EASE_OUT);

        new ParallelTransition(fade, slide).play();
    }
}
