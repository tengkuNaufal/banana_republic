package org.banana_republic.gui.controller;

import javafx.animation.FadeTransition;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.layout.*;
import javafx.util.Duration;

import org.banana_republic.gui.bridge.GUIBridge;
import org.banana_republic.gui.dto.SecretCardDTO;
import org.banana_republic.gui.dto.VictoryDeclarationDTO;
import org.banana_republic.gui.scene.SceneManager;

// Popup modal "Declare Victory?" — muncul di atas layar Game ketika pemain
// mencapai 10 Poin Prestasi dan masih punya Kartu rahasia untuk diungkap.
// Dibangun sebagai overlay (scrim gelap + kartu di tengah) oleh SceneManager.
public class VictoryDeclarationController {

    private static final int W = 1100;
    private static final int H = 700;

    private final GUIBridge bridge;
    private final StackPane root;

    // Dipanggil saat pemain menutup popup tanpa menang (Cancel / ✕).
    private Runnable onClose = () -> {};

    public VictoryDeclarationController(GUIBridge bridge) {
        this.bridge = bridge;
        root = new StackPane();
        root.setPrefSize(W, H);
        root.getStyleClass().add("vd-overlay");
        root.getStylesheets().addAll(
            getClass().getResource("/css/theme.css").toExternalForm(),
            getClass().getResource("/css/victory.css").toExternalForm()
        );
        build();
        playFadeIn();
    }

    public StackPane getRoot() { return root; }

    public void setOnClose(Runnable onClose) {
        this.onClose = (onClose != null) ? onClose : () -> {};
    }

    // ── Build ─────────────────────────────────────────────────────────────

    private void build() {
        VictoryDeclarationDTO data = bridge.getVictoryDeclaration();

        // Scrim — klik area gelap menutup popup (sama seperti Cancel).
        Region scrim = new Region();
        scrim.getStyleClass().add("vd-scrim");
        scrim.setOnMouseClicked(e -> close());

        VBox card = buildCard(data);

        root.getChildren().addAll(scrim, card);
        StackPane.setAlignment(card, Pos.CENTER);
    }

    private VBox buildCard(VictoryDeclarationDTO data) {
        VBox card = new VBox(0);
        card.getStyleClass().add("vd-card");
        card.setMaxSize(520, Region.USE_PREF_SIZE);
        card.setAlignment(Pos.TOP_LEFT);
        // Cegah klik di kartu menembus ke scrim.
        card.setOnMouseClicked(javafx.scene.input.MouseEvent::consume);

        card.getChildren().addAll(
            buildHeader(),
            buildSubtitle(data),
            spacer(18),
            buildPointBoxes(data),
            spacer(20),
            buildSecretList(data),
            spacer(22),
            buildFooter()
        );
        return card;
    }

    // ── Header: trophy + title + close ────────────────────────────────────

    private HBox buildHeader() {
        Label trophy = new Label("🏆"); // 🏆
        trophy.getStyleClass().add("vd-trophy");

        Label title = new Label("DECLARE VICTORY?");
        title.getStyleClass().add("vd-title");

        Region grow = new Region();
        HBox.setHgrow(grow, Priority.ALWAYS);

        Label close = new Label("✕"); // ✕
        close.getStyleClass().add("vd-close");
        close.setOnMouseClicked(e -> close());

        HBox header = new HBox(12, trophy, title, grow, close);
        header.setAlignment(Pos.CENTER_LEFT);
        return header;
    }

    private Label buildSubtitle(VictoryDeclarationDTO data) {
        Label sub = new Label("You have reached " + data.totalVictoryPoints() + " Victory Points!");
        sub.getStyleClass().add("vd-subtitle");
        sub.setMaxWidth(Double.MAX_VALUE);
        sub.setAlignment(Pos.CENTER);
        VBox.setMargin(sub, new Insets(20, 0, 0, 0));
        return sub;
    }

    // ── Two point boxes: PUBLIC / SECRET CARD ─────────────────────────────

    private HBox buildPointBoxes(VictoryDeclarationDTO data) {
        VBox publicBox = pointBox("PUBLIC POINTS", data.publicPoints(), "vd-point-box");
        VBox secretBox = pointBox("SECRET CARD POINTS", data.secretCardPoints(), "vd-point-box-secret");

        HBox.setHgrow(publicBox, Priority.ALWAYS);
        HBox.setHgrow(secretBox, Priority.ALWAYS);

        HBox row = new HBox(14, publicBox, secretBox);
        row.setAlignment(Pos.CENTER);
        return row;
    }

    private VBox pointBox(String caption, int value, String styleClass) {
        Label cap = new Label(caption);
        cap.getStyleClass().add("vd-point-caption");

        Label val = new Label(String.valueOf(value));
        val.getStyleClass().add("vd-point-value");

        VBox box = new VBox(6, cap, val);
        box.setAlignment(Pos.CENTER);
        box.getStyleClass().add(styleClass);
        box.setMaxWidth(Double.MAX_VALUE);
        return box;
    }

    // ── Secret card list ──────────────────────────────────────────────────

    private VBox buildSecretList(VictoryDeclarationDTO data) {
        Label header = new Label("REVEAL SECRET CARDS");
        header.getStyleClass().add("vd-list-header");

        VBox list = new VBox(8);
        list.setFillWidth(true);
        list.getChildren().add(header);
        for (SecretCardDTO card : data.secretCards()) {
            list.getChildren().add(buildSecretRow(card));
        }
        return list;
    }

    private HBox buildSecretRow(SecretCardDTO card) {
        // Chip ikon kiri — warna & simbol mengikuti jenis kartu.
        Label chip = new Label(iconFor(card.cardType()));
        chip.getStyleClass().addAll("vd-card-chip", chipStyleFor(card.cardType()));

        Label title = new Label(card.title());
        title.getStyleClass().add("vd-card-title");
        Label subtitle = new Label(card.subtitle());
        subtitle.getStyleClass().add("vd-card-subtitle");
        VBox texts = new VBox(1, title, subtitle);
        texts.setAlignment(Pos.CENTER_LEFT);

        Region grow = new Region();
        HBox.setHgrow(grow, Priority.ALWAYS);

        HBox row = new HBox(12, chip, texts, grow);
        row.setAlignment(Pos.CENTER_LEFT);
        row.getStyleClass().add("vd-card-row");

        // Kartu yang menyumbang VP menampilkan badge "+N VP".
        if (card.victoryPointValue() > 0) {
            Label vp = new Label("+" + card.victoryPointValue() + " VP");
            vp.getStyleClass().add("vd-card-vp");
            row.getChildren().add(vp);
        }
        return row;
    }

    private String iconFor(String cardType) {
        return switch (cardType) {
            case "KNIGHT"        -> "🛡"; // 🛡
            case "PROGRESS"      -> "⚙";        // ⚙
            case "VICTORY_POINT" -> "🏅"; // 🏅
            default              -> "❖";        // ❖
        };
    }

    private String chipStyleFor(String cardType) {
        return switch (cardType) {
            case "KNIGHT"        -> "vd-chip-knight";
            case "PROGRESS"      -> "vd-chip-progress";
            case "VICTORY_POINT" -> "vd-chip-vp";
            default              -> "vd-chip-knight";
        };
    }

    // ── Footer buttons ────────────────────────────────────────────────────

    private HBox buildFooter() {
        Label cancel = new Label("CANCEL");
        cancel.getStyleClass().add("vd-btn-cancel");
        cancel.setOnMouseClicked(e -> close());

        Label confirm = new Label("❖  REVEAL SECRETS & WIN GAME");
        confirm.getStyleClass().add("vd-btn-confirm");
        confirm.setOnMouseClicked(e -> confirmWin());

        Region grow = new Region();
        HBox.setHgrow(grow, Priority.ALWAYS);

        HBox footer = new HBox(12, grow, cancel, confirm);
        footer.setAlignment(Pos.CENTER_RIGHT);
        return footer;
    }

    // ── Actions ───────────────────────────────────────────────────────────

    private void confirmWin() {
        bridge.declareVictory();
        FadeTransition fade = new FadeTransition(Duration.millis(260), root);
        fade.setFromValue(1.0);
        fade.setToValue(0.0);
        fade.setOnFinished(e -> SceneManager.getInstance().showGameResult());
        fade.play();
    }

    private void close() {
        FadeTransition fade = new FadeTransition(Duration.millis(200), root);
        fade.setFromValue(root.getOpacity());
        fade.setToValue(0.0);
        fade.setOnFinished(e -> onClose.run());
        fade.play();
    }

    private void playFadeIn() {
        root.setOpacity(0);
        FadeTransition fade = new FadeTransition(Duration.millis(240), root);
        fade.setFromValue(0);
        fade.setToValue(1.0);
        fade.play();
    }

    // ── Helpers ───────────────────────────────────────────────────────────

    private Region spacer(double height) {
        Region r = new Region();
        r.setMinHeight(height);
        r.setPrefHeight(height);
        return r;
    }
}
