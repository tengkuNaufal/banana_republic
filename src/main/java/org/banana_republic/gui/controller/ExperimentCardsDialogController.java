package org.banana_republic.gui.controller;

import java.util.List;
import java.util.function.IntConsumer;

import org.banana_republic.gui.bridge.GUIBridge;
import org.banana_republic.gui.dto.ExperimentCardDTO;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

public class ExperimentCardsDialogController {

    private final GUIBridge bridge;
    private final Runnable closeDialog;
    private final IntConsumer onPlayCard;
    private final StackPane root;

    private HBox cardsRow;
    private Label playButton;
    private Label errorLabel;
    private int selectedIndex = -1;
    private List<ExperimentCardDTO> cards;

    public ExperimentCardsDialogController(GUIBridge bridge, Runnable closeDialog, IntConsumer onPlayCard) {
        this.bridge = bridge;
        this.closeDialog = closeDialog;
        this.onPlayCard = onPlayCard;
        this.root = new StackPane();
        root.getStyleClass().add("dlg-backdrop");
        root.setAlignment(Pos.CENTER);
        build();
    }

    public StackPane getRoot() {
        return root;
    }

    private void build() {
        VBox modal = new VBox(0);
        modal.getStyleClass().addAll("dlg-modal", "dlg-modal-wide");
        modal.setPrefWidth(860);
        modal.setMinWidth(Region.USE_PREF_SIZE);
        modal.setMaxWidth(Region.USE_PREF_SIZE);
        modal.setMaxHeight(470);

        HBox header = new HBox(12);
        header.setAlignment(Pos.CENTER_LEFT);
        header.getStyleClass().add("dlg-header");

        Label title = new Label("KARTU TEMUAN DR. NEROIFA");
        title.getStyleClass().add("dlg-title-gold");
        HBox.setHgrow(title, Priority.ALWAYS);

        Label close = new Label("×");
        close.getStyleClass().add("dlg-close");
        close.setOnMouseClicked(e -> closeDialog.run());
        header.getChildren().addAll(title, close);

        cards = bridge.getExperimentCards();
        cardsRow = new HBox(22);
        cardsRow.setAlignment(Pos.CENTER_LEFT);
        cardsRow.setPadding(new Insets(12, 22, 12, 22));
        populateCards();

        ScrollPane scroll = new ScrollPane(cardsRow);
        scroll.getStyleClass().add("dlg-scroll");
        scroll.setFitToHeight(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        scroll.setVbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroll.setPrefHeight(252);

        errorLabel = new Label("");
        errorLabel.getStyleClass().add("dlg-warning");
        errorLabel.setMinHeight(18);

        HBox footer = new HBox(14);
        footer.setAlignment(Pos.CENTER_RIGHT);
        footer.getStyleClass().add("dlg-footer");

        Label cancel = new Label("TUTUP");
        cancel.getStyleClass().add("dlg-btn-ghost");
        cancel.setOnMouseClicked(e -> closeDialog.run());

        // Pembelian Kartu Temuan dipindahkan ke tombol di panel bawah (sebaris dengan
        // tombol bangunan), sehingga dialog ini fokus untuk memainkan kartu di tangan.

        playButton = new Label("▶  MAINKAN KARTU TERPILIH");
        playButton.getStyleClass().add("dlg-btn-primary");
        playButton.setDisable(true);
        playButton.setOnMouseClicked(e -> playSelectedCard());

        footer.getChildren().addAll(errorLabel, spacer(), cancel, playButton);

        modal.getChildren().addAll(header, scroll, footer);
        StackPane.setAlignment(modal, Pos.CENTER);
        root.getChildren().add(modal);
    }

    private void populateCards() {
        cardsRow.getChildren().clear();
        if (cards.isEmpty()) {
            VBox empty = new VBox(8);
            empty.setAlignment(Pos.CENTER);
            empty.setPrefWidth(760);
            empty.setMinHeight(210);
            Label icon = new Label("🃏");
            icon.getStyleClass().add("dlg-empty-icon");
            Label text = new Label("Belum ada Kartu Temuan di tangan pemain aktif.");
            text.getStyleClass().add("dlg-empty-text");
            empty.getChildren().addAll(icon, text);
            cardsRow.getChildren().add(empty);
            return;
        }

        for (int i = 0; i < cards.size(); i++) {
            cardsRow.getChildren().add(buildCardNode(cards.get(i), i));
        }
    }

    private VBox buildCardNode(ExperimentCardDTO card, int listIndex) {
        VBox node = new VBox(0);
        node.setPrefSize(170, 230);
        node.setMinSize(170, 230);
        node.getStyleClass().addAll("exp-card", cardClass(card.category()));
        if (listIndex == selectedIndex) node.getStyleClass().add("exp-card-selected");
        node.setOnMouseClicked(e -> selectCard(listIndex));

        VBox top = new VBox(8);
        top.setAlignment(Pos.CENTER);
        top.getStyleClass().add("exp-card-top");
        ImageView art = loadCardImage(card.category());
        if (art != null) {
            top.getChildren().add(art);
        } else {
            Label icon = new Label(cardIcon(card.category()));
            icon.getStyleClass().add("exp-card-icon");
            top.getChildren().add(icon);
        }

        VBox body = new VBox(8);
        body.setAlignment(Pos.TOP_CENTER);
        body.getStyleClass().add("exp-card-body");

        Label name = new Label(card.name());
        name.getStyleClass().add("exp-card-name");
        name.setWrapText(true);
        name.setMaxWidth(142);
        name.setAlignment(Pos.CENTER);

        Label desc = new Label(card.description());
        desc.getStyleClass().add("exp-card-desc");
        desc.setWrapText(true);
        desc.setMaxWidth(138);
        desc.setAlignment(Pos.CENTER);

        Region grow = new Region();
        VBox.setVgrow(grow, Priority.ALWAYS);

        String statusText;
        String statusStyle;
        if (card.passive()) {
            statusText = "PASIF";
            statusStyle = "exp-card-status-passive";
        } else if (!card.playable()) {
            statusText = "BARU DIBELI";
            statusStyle = "exp-card-status-passive";
        } else {
            statusText = "DAPAT DIMAINKAN";
            statusStyle = "exp-card-status-playable";
        }
        Label status = new Label(statusText);
        status.getStyleClass().add(statusStyle);

        body.getChildren().addAll(name, desc, grow, status);
        node.getChildren().addAll(top, body);
        return node;
    }

    private void selectCard(int index) {
        selectedIndex = index;
        playButton.setDisable(false);
        errorLabel.setText("");
        populateCards();
    }

    private void playSelectedCard() {
        if (selectedIndex < 0 || selectedIndex >= cards.size()) return;
        ExperimentCardDTO selected = cards.get(selectedIndex);
        if (selected.passive()) {
            errorLabel.setText("Kartu ini pasif, jadi belum bisa dimainkan manual.");
            return;
        }
        if (!selected.playable()) {
            errorLabel.setText("Kartu yang baru dibeli tidak bisa dimainkan pada giliran yang sama.");
            return;
        }
        // Tutup dialog lalu serahkan ke GameController. Untuk Kartu Penjaga & Pembangunan Jalan,
        // controller memandu pemain memilih petak/jalur di papan (tidak lagi acak).
        int handIndex = selected.handIndex();
        closeDialog.run();
        onPlayCard.accept(handIndex);
    }

    // Memuat gambar kartu dari asset sesuai kategori. Mengembalikan null bila tidak ada.
    private ImageView loadCardImage(String category) {
        String file = switch (category) {
            case "GUARDIAN"      -> "card_knight";
            case "MONOPOLY"      -> "card_progress_monopoly";
            case "ROAD_BUILDING" -> "card_progress_road_building";
            case "VICTORY_POINT" -> "card_victory_point";
            default              -> null;
        };
        if (file == null) return null;
        try {
            var url = getClass().getResource("/assets/images/" + file + ".png");
            if (url == null) return null;
            ImageView iv = new ImageView(new Image(url.toExternalForm(), false));
            iv.setFitHeight(82);
            iv.setPreserveRatio(true);
            return iv;
        } catch (Exception ignored) {
            return null;
        }
    }

    private String cardClass(String category) {
        return switch (category) {
            case "GUARDIAN" -> "exp-card-guardian";
            case "INNOVATION" -> "exp-card-innovation";
            case "VICTORY_POINT" -> "exp-card-victory";
            case "MONOPOLY" -> "exp-card-monopoly";
            case "ROAD_BUILDING" -> "exp-card-road";
            default -> "exp-card-default";
        };
    }

    private String cardIcon(String category) {
        return switch (category) {
            case "GUARDIAN" -> "♜";
            case "INNOVATION" -> "⚙";
            case "VICTORY_POINT" -> "⚚";
            case "MONOPOLY" -> "◇";
            case "ROAD_BUILDING" -> "⇄";
            default -> "✦";
        };
    }

    private Region spacer() {
        Region r = new Region();
        HBox.setHgrow(r, Priority.ALWAYS);
        return r;
    }
}
