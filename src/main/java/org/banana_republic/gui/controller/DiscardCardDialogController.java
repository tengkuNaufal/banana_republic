package org.banana_republic.gui.controller;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.shape.Rectangle;

import org.banana_republic.gui.bridge.GUIBridge;
import org.banana_republic.gui.dto.DiscardStateDTO;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class DiscardCardDialogController {

    private record ResourceMeta(String key, String label, String imageName) {}

    private static final List<ResourceMeta> RESOURCE_ORDER = List.of(
        new ResourceMeta("WOOD", "WOOD", "wood"),
        new ResourceMeta("BRICK", "BRICK", "brick"),
        new ResourceMeta("WHEAT", "WHEAT", "wheat"),
        new ResourceMeta("IRON", "ORE", "iron"),
        new ResourceMeta("BANANA", "BANANA", "banana")
    );

    private final GUIBridge bridge;
    private final Runnable closeDialog;
    private final Runnable afterAction;
    private final StackPane root;
    private final DiscardStateDTO state;
    private final Map<String, Integer> selected = new LinkedHashMap<>();
    private final Map<String, Label> holdLabels = new LinkedHashMap<>();
    private final Map<String, Label> selectedLabels = new LinkedHashMap<>();

    private Label selectedSummary;
    private Label confirmButton;
    private Label errorLabel;

    public DiscardCardDialogController(GUIBridge bridge, Runnable closeDialog, Runnable afterAction) {
        this.bridge = bridge;
        this.closeDialog = closeDialog;
        this.afterAction = afterAction;
        this.root = new StackPane();
        this.state = bridge.getDiscardState();
        root.getStyleClass().add("dlg-backdrop");
        root.setAlignment(Pos.CENTER);
        for (ResourceMeta meta : RESOURCE_ORDER) selected.put(meta.key(), 0);
        build();
        refreshSelection();
    }

    public StackPane getRoot() {
        return root;
    }

    private void build() {
        VBox modal = new VBox(0);
        modal.getStyleClass().addAll("dlg-modal", "dlg-modal-discard");
        modal.setPrefWidth(560);
        modal.setMinWidth(Region.USE_PREF_SIZE);
        modal.setMaxWidth(Region.USE_PREF_SIZE);
        modal.setMaxHeight(480);

        HBox header = new HBox(12);
        header.setAlignment(Pos.CENTER_LEFT);
        header.getStyleClass().add("discard-header");

        Label warn = new Label("⚠");
        warn.getStyleClass().add("discard-warn-icon");
        VBox titleBox = new VBox(3);
        Label title = new Label("Hand Limit Exceeded!");
        title.getStyleClass().add("discard-title");
        Label playerTag = new Label("👤 Giliran membuang: " + state.playerName());
        playerTag.getStyleClass().add("discard-player-tag");
        Label subtitle = new Label("A 7 was rolled. " + state.playerName() + " has " + state.totalCards()
            + " cards and must discard " + state.requiredDiscardCount() + ".");
        subtitle.getStyleClass().add("discard-subtitle");
        titleBox.getChildren().addAll(title, playerTag, subtitle);
        header.getChildren().addAll(warn, titleBox);

        HBox cards = new HBox(10);
        cards.setAlignment(Pos.CENTER);
        cards.setPadding(new Insets(22, 24, 22, 24));
        for (ResourceMeta meta : RESOURCE_ORDER) {
            cards.getChildren().add(buildResourceSelector(meta));
        }

        selectedSummary = new Label();
        selectedSummary.getStyleClass().add("discard-selected-summary");
        StackPane selectedWrap = new StackPane(selectedSummary);
        selectedWrap.setPadding(new Insets(0, 0, 18, 0));

        errorLabel = new Label("");
        errorLabel.getStyleClass().add("dlg-error");
        errorLabel.setMinHeight(18);

        HBox footer = new HBox(12);
        footer.setAlignment(Pos.CENTER_RIGHT);
        footer.getStyleClass().add("dlg-footer");

        confirmButton = new Label("CONFIRM DISCARD");
        confirmButton.getStyleClass().add("dlg-btn-primary-muted");
        confirmButton.setOnMouseClicked(e -> confirmDiscard());
        footer.getChildren().addAll(errorLabel, spacer(), confirmButton);

        modal.getChildren().addAll(header, cards, selectedWrap, footer);
        StackPane.setAlignment(modal, Pos.CENTER);
        root.getChildren().add(modal);
    }

    private VBox buildResourceSelector(ResourceMeta meta) {
        VBox card = new VBox(7);
        card.setAlignment(Pos.CENTER);
        card.getStyleClass().add("discard-resource-card");
        card.setPrefSize(88, 136);

        StackPane imageBox = new StackPane();
        imageBox.getStyleClass().add("discard-resource-image-box");
        imageBox.setPrefSize(42, 42);
        ImageView iv = loadResourceImage(meta.imageName());
        if (iv != null) imageBox.getChildren().add(iv);
        else imageBox.getChildren().add(new Label(meta.label().substring(0, 1)));

        Label name = new Label(meta.label());
        name.getStyleClass().add("discard-resource-name");

        Label hold = new Label();
        hold.getStyleClass().add("discard-hold-label");
        holdLabels.put(meta.key(), hold);

        HBox stepper = new HBox(5);
        stepper.setAlignment(Pos.CENTER);
        Label minus = stepButton("−");
        Label count = new Label("0");
        count.getStyleClass().add("discard-count-box");
        Label plus = stepButton("+");
        selectedLabels.put(meta.key(), count);

        minus.setOnMouseClicked(e -> adjust(meta.key(), -1));
        plus.setOnMouseClicked(e -> adjust(meta.key(), 1));
        stepper.getChildren().addAll(minus, count, plus);

        card.getChildren().addAll(imageBox, name, hold, stepper);
        return card;
    }

    private ImageView loadResourceImage(String imageName) {
        try {
            var url = getClass().getResource("/assets/images/card_" + imageName + ".png");
            if (url == null) return null;
            ImageView iv = new ImageView(new Image(url.toExternalForm(), false));
            iv.setFitWidth(34);
            iv.setFitHeight(42);
            iv.setPreserveRatio(false);
            Rectangle clip = new Rectangle(34, 42);
            clip.setArcWidth(4);
            clip.setArcHeight(4);
            iv.setClip(clip);
            return iv;
        } catch (Exception ignored) {
            return null;
        }
    }

    private Label stepButton(String text) {
        Label btn = new Label(text);
        btn.getStyleClass().add("discard-step-btn");
        return btn;
    }

    private void adjust(String key, int delta) {
        int current = selected.getOrDefault(key, 0);
        int max = state.resources().getOrDefault(key, 0);
        int total = selectedTotal();
        int required = state.requiredDiscardCount();
        int next = Math.max(0, Math.min(max, current + delta));
        if (delta > 0 && total >= required) return;
        selected.put(key, next);
        errorLabel.setText("");
        refreshSelection();
    }

    private void refreshSelection() {
        for (ResourceMeta meta : RESOURCE_ORDER) {
            int owned = state.resources().getOrDefault(meta.key(), 0);
            int chosen = selected.getOrDefault(meta.key(), 0);
            Label hold = holdLabels.get(meta.key());
            if (hold != null) hold.setText("Hold: " + owned);
            Label count = selectedLabels.get(meta.key());
            if (count != null) count.setText(String.valueOf(chosen));
        }
        int total = selectedTotal();
        selectedSummary.setText(total + " / " + state.requiredDiscardCount() + " Selected");
        boolean ready = total == state.requiredDiscardCount();
        confirmButton.getStyleClass().setAll(ready ? "dlg-btn-primary" : "dlg-btn-primary-muted");
    }

    private int selectedTotal() {
        return selected.values().stream().mapToInt(Integer::intValue).sum();
    }

    private void confirmDiscard() {
        if (selectedTotal() != state.requiredDiscardCount()) {
            errorLabel.setText("Jumlah pilihan discard belum sesuai.");
            return;
        }
        try {
            bridge.discardResources(new LinkedHashMap<>(selected));
            closeDialog.run();
            afterAction.run();
        } catch (RuntimeException ex) {
            errorLabel.setText(ex.getMessage());
        }
    }

    private Region spacer() {
        Region r = new Region();
        HBox.setHgrow(r, Priority.ALWAYS);
        return r;
    }
}
