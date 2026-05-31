package org.banana_republic.gui.controller;

import javafx.animation.*;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.effect.GaussianBlur;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.paint.LinearGradient;
import javafx.scene.paint.CycleMethod;
import javafx.scene.paint.Stop;
import javafx.scene.shape.Rectangle;
import javafx.util.Duration;

import java.net.URL;
import java.util.ArrayList;
import java.util.List;

public class MainMenuController {

    private static final int W = 1100;
    private static final int H = 700;
    private static final int SLIDE_COUNT = 3;
    private static final int SLIDE_INTERVAL_MS = 3500;
    private static final int SLIDE_FADE_MS = 700;

    private final StackPane root;
    private final List<ImageView> slides = new ArrayList<>();
    private final List<StackPane> dots = new ArrayList<>();
    private int currentSlide = 0;
    private Timeline autoSlideTimer;

    public MainMenuController() {
        root = new StackPane();
        root.setPrefSize(W, H);
        root.setMinSize(W, H);
        root.getStylesheets().add(
            getClass().getResource("/css/theme.css").toExternalForm()
        );

        buildBackground();
        buildSlider();
        buildOverlayGradient();
        buildContent();
        buildVersionLabel();

        startAutoSlide();
        playEntranceAnimation();
    }

    public StackPane getRoot() {
        return root;
    }

    // ── Background ──────────────────────────────────────────────────────────

    private void buildBackground() {
        URL bgUrl = getClass().getResource("/assets/images/mainmenubg.jpg");
        if (bgUrl != null) {
            ImageView bg = new ImageView(new Image(bgUrl.toExternalForm(), W, H, false, true));
            bg.setFitWidth(W);
            bg.setFitHeight(H);
            bg.setEffect(new GaussianBlur(8));
            root.getChildren().add(bg);
        }

        Rectangle darkOverlay = new Rectangle(W, H);
        darkOverlay.setFill(Color.rgb(11, 26, 46, 0.78));
        root.getChildren().add(darkOverlay);
    }

    // ── Image Slider ────────────────────────────────────────────────────────

    private void buildSlider() {
        StackPane sliderPane = new StackPane();
        sliderPane.setPrefSize(W, H);

        for (int i = 1; i <= SLIDE_COUNT; i++) {
            URL imgUrl = getClass().getResource("/assets/images/mainmenu" + i + ".png");
            ImageView iv;
            if (imgUrl != null) {
                iv = new ImageView(new Image(imgUrl.toExternalForm(), W, H, false, true));
            } else {
                iv = new ImageView();
            }
            iv.setFitWidth(W);
            iv.setFitHeight(H);
            iv.setOpacity(i == 1 ? 0.35 : 0.0);
            iv.setPreserveRatio(false);
            slides.add(iv);
            sliderPane.getChildren().add(iv);
        }

        root.getChildren().add(sliderPane);
    }

    // ── Gradient overlay ────────────────────────────────────────────────────

    private void buildOverlayGradient() {
        Rectangle leftGrad = new Rectangle(W, H);
        leftGrad.setFill(new LinearGradient(
            0, 0, 1, 0, true, CycleMethod.NO_CYCLE,
            new Stop(0.0,  Color.rgb(11, 26, 46, 0.92)),
            new Stop(0.55, Color.rgb(11, 26, 46, 0.75)),
            new Stop(1.0,  Color.rgb(11, 26, 46, 0.15))
        ));
        root.getChildren().add(leftGrad);
    }

    // ── Main content ────────────────────────────────────────────────────────

    private void buildContent() {
        BorderPane layout = new BorderPane();
        layout.setPrefSize(W, H);
        layout.setPickOnBounds(false);

        VBox leftPanel = new VBox();
        leftPanel.setAlignment(Pos.CENTER_LEFT);
        leftPanel.setPadding(new Insets(0, 0, 0, 90));
        leftPanel.setSpacing(0);
        leftPanel.setPrefWidth(480);

        // ── Title block ──
        // Title uses br-title (Orbitron Bold) — H1, the only Orbitron usage
        Label title = new Label("BANANA\nREPUBLIC");
        title.getStyleClass().add("br-title");

        // Subtitle uses br-subtitle (Exo2 Regular) — tracking via inline style
        // JavaFX does not support letter-spacing in CSS, so we set it inline
        Label subtitle = new Label("A  N I M O N S  C I V I L I Z A T I O N  G A M E");
        subtitle.getStyleClass().add("br-subtitle");
        VBox.setMargin(subtitle, new Insets(10, 0, 0, 2));

        // ── Separator ──
        Region sep = new Region();
        sep.getStyleClass().add("br-separator");
        sep.setPrefWidth(200);
        sep.setMaxWidth(200);
        VBox.setMargin(sep, new Insets(24, 0, 32, 0));

        // ── Buttons — three visual weight levels ──
        Button btnNew  = menuButton("NEW GAME",  "br-btn-primary");
        Button btnLoad = menuButton("LOAD GAME", "br-btn-secondary");
        Button btnExit = menuButton("EXIT",       "br-btn-ghost");

        btnNew.setPrefWidth(220);
        btnLoad.setPrefWidth(220);
        btnExit.setPrefWidth(220);

        VBox.setMargin(btnLoad, new Insets(10, 0, 0, 0));
        // Tighter gap before EXIT — it reads as "leave" not a peer action
        VBox.setMargin(btnExit, new Insets(4, 0, 0, 0));

        // ── Dot indicators ──
        HBox dotRow = buildDotRow();
        VBox.setMargin(dotRow, new Insets(38, 0, 0, 4));

        // ── Actions ──
        btnNew.setOnAction(e ->
            org.banana_republic.gui.scene.SceneManager.getInstance().showLobby()
        );
        btnLoad.setOnAction(e ->
            System.out.println("[MainMenu] Load Game — coming soon")
        );
        btnExit.setOnAction(e -> Platform.exit());

        leftPanel.getChildren().addAll(title, subtitle, sep, btnNew, btnLoad, btnExit, dotRow);

        layout.setLeft(leftPanel);
        StackPane.setAlignment(layout, Pos.CENTER_LEFT);

        root.getChildren().add(layout);
    }

    private Button menuButton(String text, String styleClass) {
        Button btn = new Button(text);
        btn.getStyleClass().add(styleClass);
        return btn;
    }

    // ── Dot row ─────────────────────────────────────────────────────────────

    private HBox buildDotRow() {
        HBox row = new HBox(6);
        row.setAlignment(Pos.CENTER_LEFT);
        for (int i = 0; i < SLIDE_COUNT; i++) {
            StackPane dot = new StackPane();
            dot.getStyleClass().add(i == 0 ? "br-dot-active" : "br-dot");
            dot.setPrefHeight(7);
            dots.add(dot);
            row.getChildren().add(dot);
        }
        return row;
    }

    private void updateDots(int active) {
        for (int i = 0; i < dots.size(); i++) {
            StackPane dot = dots.get(i);
            dot.getStyleClass().clear();
            dot.getStyleClass().add(i == active ? "br-dot-active" : "br-dot");
            dot.setPrefWidth(i == active ? 22 : 7);
        }
    }

    // ── Version label ────────────────────────────────────────────────────────

    private void buildVersionLabel() {
        Label ver = new Label("v0.1-alpha  ·  IF2010 OOP");
        ver.getStyleClass().add("br-version");
        StackPane.setAlignment(ver, Pos.BOTTOM_RIGHT);
        StackPane.setMargin(ver, new Insets(0, 16, 12, 0));
        root.getChildren().add(ver);
    }

    // ── Auto-slide ───────────────────────────────────────────────────────────

    private void startAutoSlide() {
        autoSlideTimer = new Timeline(
            new KeyFrame(Duration.millis(SLIDE_INTERVAL_MS), e -> advanceSlide())
        );
        autoSlideTimer.setCycleCount(Timeline.INDEFINITE);
        autoSlideTimer.play();
    }

    private void advanceSlide() {
        int next = (currentSlide + 1) % SLIDE_COUNT;
        crossFadeSlide(currentSlide, next);
        currentSlide = next;
        updateDots(currentSlide);
    }

    private void crossFadeSlide(int from, int to) {
        ImageView outView = slides.get(from);
        ImageView inView  = slides.get(to);

        FadeTransition fadeOut = new FadeTransition(Duration.millis(SLIDE_FADE_MS), outView);
        fadeOut.setFromValue(0.35);
        fadeOut.setToValue(0.0);

        FadeTransition fadeIn = new FadeTransition(Duration.millis(SLIDE_FADE_MS), inView);
        fadeIn.setFromValue(0.0);
        fadeIn.setToValue(0.35);

        new ParallelTransition(fadeOut, fadeIn).play();
    }

    // ── Entrance animation ───────────────────────────────────────────────────

    private void playEntranceAnimation() {
        root.setOpacity(0);

        FadeTransition ft = new FadeTransition(Duration.millis(800), root);
        ft.setFromValue(0);
        ft.setToValue(1);

        TranslateTransition tt = new TranslateTransition(Duration.millis(700), root);
        tt.setFromX(-20);
        tt.setToX(0);
        tt.setInterpolator(Interpolator.EASE_OUT);

        new ParallelTransition(ft, tt).play();
    }
}