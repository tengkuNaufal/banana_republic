package org.banana_republic.gui.controller;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;

import org.banana_republic.gui.bridge.GUIBridge;
import org.banana_republic.gui.dto.StealTargetDTO;

import java.util.List;

public class StealCardDialogController {

    private final GUIBridge bridge;
    private final Runnable closeDialog;
    private final Runnable afterAction;
    private final StackPane root;

    private List<StealTargetDTO> targets;
    private int selectedIndex = -1;
    private HBox targetRow;
    private Label confirmButton;
    private Label errorLabel;

    public StealCardDialogController(GUIBridge bridge, Runnable closeDialog, Runnable afterAction) {
        this.bridge = bridge;
        this.closeDialog = closeDialog;
        this.afterAction = afterAction;
        this.root = new StackPane();
        root.getStyleClass().add("dlg-backdrop");
        root.setAlignment(Pos.CENTER);
        build();
    }

    public StackPane getRoot() {
        return root;
    }

    private void build() {
        targets = bridge.getStealTargets();

        VBox modal = new VBox(0);
        modal.getStyleClass().addAll("dlg-modal", "dlg-modal-steal");
        modal.setPrefWidth(430);
        modal.setMinWidth(Region.USE_PREF_SIZE);
        modal.setMaxWidth(Region.USE_PREF_SIZE);
        modal.setMaxHeight(480);

        VBox header = new VBox(8);
        header.setAlignment(Pos.CENTER);
        header.getStyleClass().add("steal-header");
        Label icon = new Label("♙");
        icon.getStyleClass().add("steal-header-icon");
        Label title = new Label("Resource Theft");
        title.getStyleClass().add("steal-title");
        Label subtitle = new Label("Select one player bordering the Nimon Ungu's new location.");
        subtitle.getStyleClass().add("steal-subtitle");
        subtitle.setWrapText(true);
        subtitle.setMaxWidth(280);
        subtitle.setAlignment(Pos.CENTER);
        header.getChildren().addAll(icon, title, subtitle);

        targetRow = new HBox(12);
        targetRow.setAlignment(Pos.CENTER);
        targetRow.setPadding(new Insets(22, 24, 22, 24));
        populateTargets();

        errorLabel = new Label("");
        errorLabel.getStyleClass().add("dlg-error");
        errorLabel.setMinHeight(18);

        HBox footer = new HBox(12);
        footer.setAlignment(Pos.CENTER_RIGHT);
        footer.getStyleClass().add("dlg-footer");

        Label cancel = new Label("CANCEL");
        cancel.getStyleClass().add("dlg-btn-ghost");
        cancel.setOnMouseClicked(e -> skipSteal());

        confirmButton = new Label(targets.isEmpty() ? "CONTINUE" : "CONFIRM STEAL");
        confirmButton.getStyleClass().add(targets.isEmpty() ? "dlg-btn-primary" : "dlg-btn-primary-muted");
        confirmButton.setOnMouseClicked(e -> confirmSteal());
        footer.getChildren().addAll(cancel, spacer(), confirmButton);

        modal.getChildren().addAll(header, targetRow, errorLabel, footer);
        StackPane.setAlignment(modal, Pos.CENTER);
        root.getChildren().add(modal);
    }

    private void populateTargets() {
        targetRow.getChildren().clear();
        if (targets.isEmpty()) {
            VBox empty = new VBox(6);
            empty.setAlignment(Pos.CENTER);
            empty.getStyleClass().add("steal-empty-card");
            Label title = new Label("Tidak ada target valid");
            title.getStyleClass().add("steal-empty-title");
            Label desc = new Label("Lanjutkan ke fase Trade & Build.");
            desc.getStyleClass().add("steal-empty-desc");
            empty.getChildren().addAll(title, desc);
            targetRow.getChildren().add(empty);
            return;
        }
        for (int i = 0; i < targets.size(); i++) {
            targetRow.getChildren().add(buildTargetCard(targets.get(i), i));
        }
    }

    private VBox buildTargetCard(StealTargetDTO target, int listIndex) {
        VBox card = new VBox(8);
        card.setAlignment(Pos.CENTER);
        card.setPrefSize(132, 148);
        card.getStyleClass().add("steal-target-card");
        if (listIndex == selectedIndex) card.getStyleClass().add("steal-target-card-selected");
        card.setOnMouseClicked(e -> selectTarget(listIndex));

        StackPane avatar = new StackPane();
        avatar.getStyleClass().add("steal-avatar");
        Circle colorDot = new Circle(18);
        colorDot.setFill(Color.web(target.playerColor()));
        Label initial = new Label(target.playerName().substring(0, 1).toUpperCase());
        initial.getStyleClass().add("steal-avatar-letter");
        avatar.getChildren().addAll(colorDot, initial);

        Label name = new Label(target.playerName());
        name.getStyleClass().add("steal-target-name");
        Label res = new Label(target.resourceTotal() + " Resource\nCards");
        res.getStyleClass().add("steal-target-resource");
        res.setAlignment(Pos.CENTER);
        card.getChildren().addAll(avatar, name, res);
        return card;
    }

    private void selectTarget(int index) {
        selectedIndex = index;
        confirmButton.getStyleClass().setAll("dlg-btn-primary");
        errorLabel.setText("");
        populateTargets();
    }

    private void confirmSteal() {
        if (!targets.isEmpty() && selectedIndex < 0) {
            errorLabel.setText("Pilih target dulu sebelum confirm steal.");
            return;
        }
        int playerIndex = targets.isEmpty() ? -1 : targets.get(selectedIndex).playerIndex();
        try {
            bridge.stealResourceFrom(playerIndex);
            closeDialog.run();
            afterAction.run();
        } catch (RuntimeException ex) {
            errorLabel.setText(ex.getMessage());
        }
    }

    private void skipSteal() {
        try {
            bridge.stealResourceFrom(-1);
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
