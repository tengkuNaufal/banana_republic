package org.banana_republic.gui.controller;

import javafx.animation.FadeTransition;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.util.Duration;

import org.banana_republic.gui.bridge.GUIBridge;
import org.banana_republic.gui.dto.TradeOfferDTO;
import org.banana_republic.gui.dto.TradeResponseDTO;
import org.banana_republic.gui.dto.TradePlayerDTO;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Consumer;

// Dialog respons trade untuk pemain non-aktif.
// Overlay ini dikunci (tidak bisa ditutup sembarangan) — pemain harus Accept, Reject, atau Counter.
// Jika Counter dipilih, controller memanggil onCounter dengan offer baru,
// lalu TradeController menampilkan "pass device back" ke pemain aktif.
public class TradeResponseController {

    private static final String[] RES_KEYS   = {"WOOD", "BRICK", "WHEAT", "IRON", "BANANA"};
    private static final String[] RES_LABELS = {"WOOD", "BRICK", "WHEAT", "ORE",  "BANANA"};

    private final GUIBridge            bridge;
    private final TradeOfferDTO        incomingOffer;
    private final TradePlayerDTO       targetPlayer;
    private final Consumer<String>     onDone;    // called with "ACCEPT", "REJECT", or "COUNTER"
    private final Consumer<TradeOfferDTO> onCounter; // called with counter-offer if COUNTER chosen

    private final StackPane overlay;

    // Counter-offer stepper state
    private final Map<String, Integer> counterOffer   = new LinkedHashMap<>();
    private final Map<String, Integer> counterRequest = new LinkedHashMap<>();
    private boolean isCounterMode = false;

    // Live refs for counter mode steppers
    private VBox counterSection;

    public TradeResponseController(
            GUIBridge bridge,
            TradeOfferDTO incomingOffer,
            TradePlayerDTO targetPlayer,
            Consumer<String> onDone,
            Consumer<TradeOfferDTO> onCounter) {
        this.bridge        = bridge;
        this.incomingOffer = incomingOffer;
        this.targetPlayer  = targetPlayer;
        this.onDone        = onDone;
        this.onCounter     = onCounter;

        for (String k : RES_KEYS) {
            counterOffer.put(k, 0);
            counterRequest.put(k, 0);
        }

        overlay = new StackPane();
        overlay.getStylesheets().addAll(
            getClass().getResource("/css/theme.css").toExternalForm(),
            getClass().getResource("/css/trade.css").toExternalForm()
        );
        // Locked — clicking the backdrop does nothing
        overlay.setStyle("-fx-background-color: rgba(0,0,0,0.72);");
        overlay.getChildren().add(buildCard());

        overlay.setOpacity(0);
        FadeTransition ft = new FadeTransition(Duration.millis(180), overlay);
        ft.setToValue(1.0);
        ft.play();
    }

    public StackPane getOverlay() { return overlay; }

    // ── Card ──────────────────────────────────────────────────────────────

    private VBox buildCard() {
        VBox card = new VBox(0);
        card.getStyleClass().add("td-card");
        card.setPrefWidth(500);
        card.setMaxWidth(500);

        card.getChildren().addAll(
            buildHeader(),
            buildSeparator(),
            buildOfferSummary(),
            buildSeparator(),
            buildCounterSection(),
            buildSeparator(),
            buildFooter()
        );
        return card;
    }

    // ── Header: who sent the offer ────────────────────────────────────────

    private HBox buildHeader() {
        // The "active player" name is the one who sent the offer — we don't have their name
        // directly in TradeOfferDTO, but targetPlayer is the responder.
        // Label says "Offer from [active player]" — we derive it from targetPlayer context.
        Label title = new Label("Incoming Trade Offer");
        title.getStyleClass().add("td-title");

        // Responder identity badge
        Circle dot = new Circle(6);
        dot.setFill(Color.web(targetPlayer.color()));
        Label responderLbl = new Label("Responding as: " + targetPlayer.name());
        responderLbl.setStyle("-fx-font-family: 'Exo2'; -fx-font-size: 11px; -fx-text-fill: #7A93B8;");

        HBox responderRow = new HBox(6, dot, responderLbl);
        responderRow.setAlignment(Pos.CENTER_LEFT);

        VBox titleCol = new VBox(4, title, responderRow);
        titleCol.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(titleCol, Priority.ALWAYS);

        // No close button — this dialog is locked until a choice is made
        Label lockedLbl = new Label("🔒");
        lockedLbl.setStyle("-fx-font-size: 14px; -fx-opacity: 0.4;");

        HBox header = new HBox();
        header.setAlignment(Pos.CENTER_LEFT);
        header.setPadding(new Insets(18, 20, 14, 20));
        header.getChildren().addAll(titleCol, lockedLbl);
        return header;
    }

    // ── Offer summary: what the active player wants to give and receive ───

    private VBox buildOfferSummary() {
        VBox section = new VBox(12);
        section.setPadding(new Insets(16, 20, 16, 20));

        Label theyGiveLabel = new Label("THEY OFFER YOU");
        theyGiveLabel.getStyleClass().add("td-section-label");

        HBox theyGiveRow = buildResourceRow(incomingOffer.offered(), Color.rgb(100, 220, 100));

        Label theyWantLabel = new Label("IN EXCHANGE FOR");
        theyWantLabel.getStyleClass().add("td-section-label");

        HBox theyWantRow = buildResourceRow(incomingOffer.requested(), Color.rgb(220, 150, 80));

        section.getChildren().addAll(theyGiveLabel, theyGiveRow, theyWantLabel, theyWantRow);
        return section;
    }

    private HBox buildResourceRow(Map<String, Integer> amounts, Color accentColor) {
        HBox row = new HBox(8);
        row.setAlignment(Pos.CENTER_LEFT);

        boolean anyNonZero = amounts.values().stream().anyMatch(v -> v > 0);
        if (!anyNonZero) {
            Label none = new Label("— nothing —");
            none.setStyle("-fx-font-family: 'Exo2'; -fx-font-size: 11px; -fx-text-fill: #3A5070;");
            row.getChildren().add(none);
            return row;
        }

        for (int i = 0; i < RES_KEYS.length; i++) {
            String key = RES_KEYS[i];
            int amt = amounts.getOrDefault(key, 0);
            if (amt <= 0) continue;

            VBox chip = new VBox(2);
            chip.setAlignment(Pos.CENTER);
            chip.setStyle(String.format(
                "-fx-background-color: #0D1E38; -fx-background-radius: 6; " +
                "-fx-border-color: %s; -fx-border-width: 1.5; -fx-border-radius: 6; " +
                "-fx-padding: 6 10 6 10;",
                toHexCss(accentColor)));

            Label amtLbl = new Label("×" + amt);
            amtLbl.setStyle("-fx-font-family: 'Exo2'; -fx-font-size: 14px; -fx-font-weight: 700; " +
                "-fx-text-fill: #E8EDF5;");
            Label nameLbl = new Label(RES_LABELS[i]);
            nameLbl.setStyle("-fx-font-family: 'Exo2'; -fx-font-size: 9px; -fx-text-fill: #7A93B8;");

            chip.getChildren().addAll(amtLbl, nameLbl);
            row.getChildren().add(chip);
        }
        return row;
    }

    // ── Counter section — hidden until COUNTER is toggled ─────────────────

    private VBox buildCounterSection() {
        counterSection = new VBox(0);
        counterSection.setVisible(false);
        counterSection.setManaged(false);
        // Populated when counter mode is activated
        return counterSection;
    }

    private void activateCounterMode() {
        isCounterMode = true;
        counterSection.setVisible(true);
        counterSection.setManaged(true);
        counterSection.getChildren().clear();
        counterSection.getChildren().add(buildCounterForm());
    }

    private VBox buildCounterForm() {
        VBox form = new VBox(14);
        form.setPadding(new Insets(16, 20, 4, 20));

        Label title = new Label("YOUR COUNTER-OFFER");
        title.getStyleClass().add("td-section-label");

        Label iGiveLabel = new Label("I WILL GIVE");
        iGiveLabel.getStyleClass().add("td-section-label");
        HBox iGiveRow = buildCounterStepperRow(counterOffer,
            targetPlayer.resources(), true);

        Label iWantLabel = new Label("I WANT INSTEAD");
        iWantLabel.getStyleClass().add("td-section-label");
        // For counter-request max: use active player's inventory
        // We don't have it directly here — use incomingOffer.offered() as upper bound hint
        HBox iWantRow = buildCounterStepperRow(counterRequest,
            incomingOffer.offered(), false);

        form.getChildren().addAll(title, iGiveLabel, iGiveRow, iWantLabel, iWantRow);
        return form;
    }

    private HBox buildCounterStepperRow(Map<String, Integer> amounts,
                                         Map<String, Integer> maxAmounts,
                                         boolean useTargetInventory) {
        HBox row = new HBox(8);
        row.setAlignment(Pos.CENTER_LEFT);
        for (int i = 0; i < RES_KEYS.length; i++) {
            String key  = RES_KEYS[i];
            String name = RES_LABELS[i];
            int max = useTargetInventory
                ? targetPlayer.resources().getOrDefault(key, 0)
                : maxAmounts.values().stream().mapToInt(v -> v).sum(); // generous cap
            max = Math.min(max, 9); // safety cap

            Label valL  = new Label("0");
            valL.getStyleClass().add("td-stepper-val");
            Label minus = new Label("−");
            Label plus  = new Label("+");
            minus.getStyleClass().add("td-stepper-disabled");
            plus.getStyleClass().add(max > 0 ? "td-stepper" : "td-stepper-disabled");

            int finalMax = max;
            minus.setOnMouseClicked(e -> {
                int cur = amounts.get(key);
                if (cur <= 0) return;
                amounts.put(key, cur - 1);
                valL.setText(String.valueOf(cur - 1));
                minus.getStyleClass().setAll(cur - 1 <= 0 ? "td-stepper-disabled" : "td-stepper");
                plus.getStyleClass().setAll(cur - 1 >= finalMax ? "td-stepper-disabled" : "td-stepper");
            });
            plus.setOnMouseClicked(e -> {
                int cur = amounts.get(key);
                if (cur >= finalMax) return;
                amounts.put(key, cur + 1);
                valL.setText(String.valueOf(cur + 1));
                minus.getStyleClass().setAll(cur + 1 <= 0 ? "td-stepper-disabled" : "td-stepper");
                plus.getStyleClass().setAll(cur + 1 >= finalMax ? "td-stepper-disabled" : "td-stepper");
            });

            minus.setMinWidth(24);
            plus.setMinWidth(24);
            minus.setAlignment(Pos.CENTER);
            plus.setAlignment(Pos.CENTER);

            HBox stepperRow = new HBox(4, minus, valL, plus);
            stepperRow.setAlignment(Pos.CENTER);

            Label nameL = new Label(name);
            nameL.getStyleClass().add("td-res-name");

            VBox card = new VBox(4, nameL, stepperRow);
            card.setAlignment(Pos.CENTER);
            card.getStyleClass().add("td-res-card");
            card.setPrefWidth(80);
            if (finalMax <= 0) card.setOpacity(0.35);
            row.getChildren().add(card);
        }
        return row;
    }

    // ── Footer ────────────────────────────────────────────────────────────

    private HBox buildFooter() {
        HBox footer = new HBox(10);
        footer.setAlignment(Pos.CENTER_RIGHT);
        footer.setPadding(new Insets(14, 20, 18, 20));

        Label btnReject  = actionBtn("REJECT",  "#3A5070", "#0D1E38", false);
        Label btnCounter = actionBtn("COUNTER", "#7A93B8", "#0D1820", false);
        Label btnAccept  = actionBtn("ACCEPT",  "#0B1A2E", "#E8C42A", true);

        btnReject.setOnMouseClicked(e -> resolve("REJECT"));
        btnAccept.setOnMouseClicked(e -> resolve("ACCEPT"));
        btnCounter.setOnMouseClicked(e -> {
            if (!isCounterMode) {
                activateCounterMode();
                btnCounter.setText("SEND COUNTER");
            } else {
                // Validate counter has something in both directions
                boolean hasGive = counterOffer.values().stream().anyMatch(v -> v > 0);
                boolean hasWant = counterRequest.values().stream().anyMatch(v -> v > 0);
                if (!hasGive || !hasWant) return;
                resolveCounter();
            }
        });

        footer.getChildren().addAll(btnReject, btnCounter, btnAccept);
        return footer;
    }

    private Label actionBtn(String text, String textColor, String bgColor, boolean primary) {
        Label btn = new Label(text);
        btn.setStyle(String.format(
            "-fx-font-family: 'Exo2'; -fx-font-size: 12px; -fx-font-weight: 700; " +
            "-fx-text-fill: %s; -fx-background-color: %s; " +
            "-fx-background-radius: 4; -fx-padding: 10 20 10 20; -fx-cursor: hand;%s",
            textColor, bgColor,
            primary ? " -fx-effect: dropshadow(gaussian,rgba(232,196,42,0.4),10,0.3,0,2);" : ""));
        return btn;
    }

    // ── Resolution ────────────────────────────────────────────────────────

    private void resolve(String action) {
        TradeResponseDTO response = new TradeResponseDTO(action, null, null);
        bridge.respondToOffer(response);
        fadeOutThen(() -> onDone.accept(action));
    }

    private void resolveCounter() {
        TradeResponseDTO response = new TradeResponseDTO(
            "COUNTER",
            new LinkedHashMap<>(counterOffer),
            new LinkedHashMap<>(counterRequest)
        );
        bridge.respondToOffer(response);
        // Build reversed offer to pass back to active player
        TradeOfferDTO counterBack = new TradeOfferDTO(
            new LinkedHashMap<>(counterOffer),
            new LinkedHashMap<>(counterRequest),
            targetPlayer.name()
        );
        fadeOutThen(() -> onCounter.accept(counterBack));
    }

    private void fadeOutThen(Runnable callback) {
        FadeTransition ft = new FadeTransition(Duration.millis(140), overlay);
        ft.setToValue(0);
        ft.setOnFinished(e -> callback.run());
        ft.play();
    }

    // ── Util ──────────────────────────────────────────────────────────────

    private Region buildSeparator() {
        Region sep = new Region();
        sep.getStyleClass().add("td-separator");
        sep.setMaxWidth(Double.MAX_VALUE);
        return sep;
    }

    private String toHexCss(Color c) {
        return String.format("rgba(%d,%d,%d,%.2f)",
            (int)(c.getRed()*255), (int)(c.getGreen()*255),
            (int)(c.getBlue()*255), c.getOpacity());
    }
}