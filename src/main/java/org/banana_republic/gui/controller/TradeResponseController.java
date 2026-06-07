package org.banana_republic.gui.controller;

import javafx.animation.FadeTransition;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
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

    private final GUIBridge               bridge;
    private final TradeOfferDTO           incomingOffer;
    private final String                  senderName;   // nama pengirim offer (null = unknown)
    private final TradePlayerDTO          targetPlayer;
    // Inventory of the active player — used to cap "I WANT INSTEAD" per resource correctly.
    private final Map<String, Integer>    activeResources;
    private final Consumer<String>        onDone;
    private final Consumer<TradeOfferDTO> onCounter;

    private final StackPane overlay;

    // Counter-offer stepper state
    private final Map<String, Integer> counterOffer   = new LinkedHashMap<>();
    private final Map<String, Integer> counterRequest = new LinkedHashMap<>();
    private boolean isCounterMode = false;

    // Live refs for counter mode — needed to apply blocked style without rebuilding
    private VBox  counterSection;
    private Label btnCounter;
    private final Map<String, VBox>      giveCardRefs    = new LinkedHashMap<>();
    private final Map<String, VBox>      wantCardRefs    = new LinkedHashMap<>();
    private final Map<String, StackPane> givePlusRefs    = new LinkedHashMap<>();
    private final Map<String, StackPane> wantPlusRefs    = new LinkedHashMap<>();
    private final Map<String, Label>     giveConflictRefs = new LinkedHashMap<>();
    private final Map<String, Label>     wantConflictRefs = new LinkedHashMap<>();

    public TradeResponseController(
            GUIBridge bridge,
            TradeOfferDTO incomingOffer,
            TradePlayerDTO targetPlayer,
            Map<String, Integer> activeResources,
            Consumer<String> onDone,
            Consumer<TradeOfferDTO> onCounter) {
        this(bridge, incomingOffer, null, targetPlayer, activeResources, onDone, onCounter);
    }

    public TradeResponseController(
            GUIBridge bridge,
            TradeOfferDTO incomingOffer,
            String senderName,
            TradePlayerDTO targetPlayer,
            Map<String, Integer> activeResources,
            Consumer<String> onDone,
            Consumer<TradeOfferDTO> onCounter) {
        this.bridge          = bridge;
        this.incomingOffer   = incomingOffer;
        this.senderName      = senderName;
        this.targetPlayer    = targetPlayer;
        this.activeResources = activeResources != null ? activeResources : Map.of();
        this.onDone          = onDone;
        this.onCounter       = onCounter;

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
        card.setPrefWidth(600);
        card.setMaxWidth(600);

        // Bagian yang bisa di-scroll: header + offer + counter form
        VBox scrollBody = new VBox(0);
        scrollBody.setStyle("-fx-background-color: transparent;");
        scrollBody.getChildren().addAll(
            buildHeader(),
            buildSeparator(),
            buildOfferSummary(),
            buildSeparator(),
            buildCounterSection()
        );

        ScrollPane scroll = new ScrollPane(scrollBody);
        scroll.getStyleClass().add("td-scroll");
        scroll.setFitToWidth(true);
        scroll.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroll.setMaxHeight(520);
        VBox.setVgrow(scroll, Priority.ALWAYS);

        // Footer selalu terlihat di bawah, di luar scroll
        card.getChildren().addAll(scroll, buildSeparator(), buildFooter());
        return card;
    }

    // ── Header: who sent the offer ────────────────────────────────────────

    private HBox buildHeader() {
        Label title = new Label("Incoming Trade Offer");
        title.getStyleClass().add("td-title");

        VBox titleCol = new VBox(4);
        titleCol.setAlignment(Pos.CENTER_LEFT);
        titleCol.getChildren().add(title);

        // Tampilkan nama pengirim jika tersedia (misalnya, nama bot)
        if (senderName != null && !senderName.isBlank()) {
            Label fromLbl = new Label("Offer from: " + senderName);
            fromLbl.setStyle("-fx-font-family: 'Exo2'; -fx-font-size: 11px; -fx-font-weight: 700; -fx-text-fill: #E8C42A;");
            titleCol.getChildren().add(fromLbl);
        }

        // Responder identity badge
        Circle dot = new Circle(6);
        dot.setFill(Color.web(targetPlayer.color()));
        Label responderLbl = new Label("Responding as: " + targetPlayer.name());
        responderLbl.setStyle("-fx-font-family: 'Exo2'; -fx-font-size: 11px; -fx-text-fill: #7A93B8;");

        HBox responderRow = new HBox(6, dot, responderLbl);
        responderRow.setAlignment(Pos.CENTER_LEFT);
        titleCol.getChildren().add(responderRow);

        HBox.setHgrow(titleCol, Priority.ALWAYS);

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

        Label yourResLabel = new Label("YOUR RESOURCES");
        yourResLabel.getStyleClass().add("td-section-label");
        HBox yourResRow = buildResourceRow(targetPlayer.resources(), Color.rgb(100, 160, 230));

        section.getChildren().addAll(
            theyGiveLabel, theyGiveRow,
            theyWantLabel, theyWantRow,
            yourResLabel,  yourResRow
        );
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

            javafx.scene.Node img = resImage(key);

            Label amtLbl = new Label("×" + amt);
            amtLbl.setStyle("-fx-font-family: 'Exo2'; -fx-font-size: 13px; -fx-font-weight: 700; " +
                "-fx-text-fill: #E8EDF5;");
            Label nameLbl = new Label(RES_LABELS[i]);
            nameLbl.setStyle("-fx-font-family: 'Exo2'; -fx-font-size: 8px; -fx-font-weight: 600; " +
                "-fx-text-fill: #7A93B8;");

            VBox chip = new VBox(3, img, amtLbl, nameLbl);
            chip.setAlignment(Pos.CENTER);
            chip.setStyle(String.format(
                "-fx-background-color: #0D1E38; -fx-background-radius: 6; " +
                "-fx-border-color: %s; -fx-border-width: 1.5; -fx-border-radius: 6; " +
                "-fx-padding: 8 10 8 10;",
                toHexCss(accentColor)));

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
        // Clear stale refs
        giveCardRefs.clear(); wantCardRefs.clear();
        givePlusRefs.clear(); wantPlusRefs.clear();
        giveConflictRefs.clear(); wantConflictRefs.clear();

        VBox form = new VBox(12);
        form.setPadding(new Insets(14, 14, 4, 14));

        Label title = new Label("YOUR COUNTER-OFFER");
        title.getStyleClass().add("td-section-label");

        Label iGiveLabel = new Label("I WILL GIVE");
        iGiveLabel.getStyleClass().add("td-section-label");
        // true = this is the "give" row (uses target player inventory as max)
        HBox iGiveRow = buildCounterCardRow(counterOffer, targetPlayer.resources(), true);

        Label iWantLabel = new Label("I WANT INSTEAD");
        iWantLabel.getStyleClass().add("td-section-label");
        // false = this is the "want" row (uses active player inventory as max)
        HBox iWantRow = buildCounterCardRow(counterRequest, activeResources, false);

        form.getChildren().addAll(title, iGiveLabel, iGiveRow, iWantLabel, iWantRow);
        return form;
    }

    // Builds a row of resource cards with refs registered for live conflict detection.
    // isGiveRow = true  → registers into giveCardRefs / givePlusRefs / giveConflictRefs
    // isGiveRow = false → registers into wantCardRefs / wantPlusRefs / wantConflictRefs
    private HBox buildCounterCardRow(Map<String, Integer> amounts,
                                     Map<String, Integer> maxSource,
                                     boolean isGiveRow) {
        HBox row = new HBox(6);
        row.setAlignment(Pos.CENTER_LEFT);

        for (int i = 0; i < RES_KEYS.length; i++) {
            String key  = RES_KEYS[i];
            String name = RES_LABELS[i];
            int    max  = maxSource.getOrDefault(key, 0);

            Label nameL = new Label(name);
            nameL.getStyleClass().add("td-res-name");

            Label holdL = new Label("Hold: " + max);
            holdL.getStyleClass().add("td-res-count");

            Label valL = new Label("0");
            valL.getStyleClass().add("td-stepper-val");

            StackPane minus = makeArrow("◀", false);
            StackPane plus  = makeArrow("▶", max > 0);

            // Conflict hint label — shown when same resource appears on the other side
            Label conflictLbl = new Label(isGiveRow ? "Already\nin Want" : "Already\nin Give");
            conflictLbl.getStyleClass().add("td-conflict-hint");
            conflictLbl.setVisible(false);
            conflictLbl.setManaged(false);
            conflictLbl.setPrefWidth(74);

            int finalMax = max;
            minus.setOnMouseClicked(e -> {
                int cur = amounts.get(key);
                if (cur <= 0) return;
                amounts.put(key, cur - 1);
                valL.setText(String.valueOf(cur - 1));
                refreshArrow(minus, cur - 1 > 0);
                refreshArrow(plus,  cur - 1 < finalMax);
                refreshCounterBtn();
                refreshCounterConflicts();
            });
            plus.setOnMouseClicked(e -> {
                int cur = amounts.get(key);
                if (cur >= finalMax) return;
                // Block same-type overlap — mirroring TradeController behaviour
                Map<String, Integer> otherSide = isGiveRow ? counterRequest : counterOffer;
                if (otherSide.getOrDefault(key, 0) > 0) return;
                amounts.put(key, cur + 1);
                valL.setText(String.valueOf(cur + 1));
                refreshArrow(minus, cur + 1 > 0);
                refreshArrow(plus,  cur + 1 < finalMax);
                refreshCounterBtn();
                refreshCounterConflicts();
            });

            HBox stepperRow = new HBox(4, minus, valL, plus);
            stepperRow.setAlignment(Pos.CENTER);

            VBox card = new VBox(4, resImage(key), nameL, holdL, stepperRow, conflictLbl);
            card.setAlignment(Pos.CENTER);
            card.getStyleClass().add("td-res-card");
            card.setPrefWidth(78);
            if (max <= 0) card.setOpacity(0.38);

            // Register refs
            if (isGiveRow) {
                giveCardRefs.put(key, card);
                givePlusRefs.put(key, plus);
                giveConflictRefs.put(key, conflictLbl);
            } else {
                wantCardRefs.put(key, card);
                wantPlusRefs.put(key, plus);
                wantConflictRefs.put(key, conflictLbl);
            }

            row.getChildren().add(card);
        }
        return row;
    }

    // Applies blocked style to any card on either side that conflicts with the other side.
    // A conflict = same resource key has amount > 0 on both counterOffer and counterRequest.
    private void refreshCounterConflicts() {
        for (String key : RES_KEYS) {
            boolean giveHas = counterOffer.getOrDefault(key, 0) > 0;
            boolean wantHas = counterRequest.getOrDefault(key, 0) > 0;

            // A conflict only happens if both sides have > 0 — but the + guard above prevents
            // that from being set. So in practice this handles the visual state for the
            // OTHER side when you set one side first.
            applyCounterBlockState(
                wantCardRefs.get(key), wantPlusRefs.get(key), wantConflictRefs.get(key),
                giveHas,   // want side blocked when give has this key
                activeResources.getOrDefault(key, 0)
            );
            applyCounterBlockState(
                giveCardRefs.get(key), givePlusRefs.get(key), giveConflictRefs.get(key),
                wantHas,   // give side blocked when want has this key
                targetPlayer.resources().getOrDefault(key, 0)
            );
        }
    }

    private void applyCounterBlockState(VBox card, StackPane plus, Label conflictLbl,
                                         boolean blocked, int max) {
        if (card == null) return;
        if (blocked) {
            card.getStyleClass().setAll("td-res-card-blocked");
            card.setOpacity(1.0);
            if (plus != null) refreshArrow(plus, false);
            if (conflictLbl != null) { conflictLbl.setVisible(true); conflictLbl.setManaged(true); }
        } else {
            card.getStyleClass().setAll("td-res-card");
            card.setOpacity(max <= 0 ? 0.38 : 1.0);
            // Restore + state based on current amount and max
            // We need the amounts map — derive from card's val label
            if (plus != null) {
                int cur = getCurrentValFromCard(card);
                refreshArrow(plus, max > 0 && cur < max);
            }
            if (conflictLbl != null) { conflictLbl.setVisible(false); conflictLbl.setManaged(false); }
        }
    }

    // Reads the current value displayed in a card's stepper row.
    // Card structure: [imageNode, nameLabel, holdLabel, stepperRow(◀, valLabel, ▶), conflictLabel]
    private int getCurrentValFromCard(VBox card) {
        if (card.getChildren().size() < 4) return 0;
        if (card.getChildren().get(3) instanceof HBox stepperRow) {
            if (stepperRow.getChildren().size() >= 2
                    && stepperRow.getChildren().get(1) instanceof Label valL) {
                try { return Integer.parseInt(valL.getText()); } catch (NumberFormatException ex) { return 0; }
            }
        }
        return 0;
    }

    // ── Footer ────────────────────────────────────────────────────────────

    private HBox buildFooter() {
        HBox footer = new HBox(10);
        footer.setAlignment(Pos.CENTER_RIGHT);
        footer.setPadding(new Insets(14, 20, 18, 20));

        Label btnReject = actionBtn("REJECT",  "#3A5070", "#0D1E38", false);
        btnCounter      = actionBtn("COUNTER", "#7A93B8", "#0D1820", false);
        Label btnAccept = actionBtn("ACCEPT",  "#0B1A2E", "#E8C42A", true);

        btnReject.setOnMouseClicked(e -> resolve("REJECT"));
        btnAccept.setOnMouseClicked(e -> resolve("ACCEPT"));
        btnCounter.setOnMouseClicked(e -> {
            if (!isCounterMode) {
                activateCounterMode();
                btnCounter.setText("SEND COUNTER");
                refreshCounterBtn();
            } else {
                boolean hasGive = counterOffer.values().stream().anyMatch(v -> v > 0);
                boolean hasWant = counterRequest.values().stream().anyMatch(v -> v > 0);
                if (!hasGive || !hasWant) return;
                resolveCounter();
            }
        });

        footer.getChildren().addAll(btnReject, btnCounter, btnAccept);
        return footer;
    }

    // Enables/disables the SEND COUNTER button based on whether both sides have amounts.
    private void refreshCounterBtn() {
        if (btnCounter == null || !isCounterMode) return;
        boolean hasGive = counterOffer.values().stream().anyMatch(v -> v > 0);
        boolean hasWant = counterRequest.values().stream().anyMatch(v -> v > 0);
        boolean ok = hasGive && hasWant;
        btnCounter.setStyle(String.format(
            "-fx-font-family: 'Exo2'; -fx-font-size: 12px; -fx-font-weight: 700; " +
            "-fx-text-fill: %s; -fx-background-color: %s; " +
            "-fx-background-radius: 4; -fx-padding: 10 20 10 20; -fx-cursor: hand;",
            ok ? "#E8EDF5" : "#3A5070",
            ok ? "#1A3A6A" : "#0D1820"));
    }

    // ── Shared arrow helpers (same logic as TradeController) ──────────────

    private StackPane makeArrow(String symbol, boolean active) {
        javafx.scene.shape.Rectangle bg = new javafx.scene.shape.Rectangle(24, 20);
        bg.setArcWidth(4);
        bg.setArcHeight(4);
        bg.setFill(active
            ? javafx.scene.paint.Color.rgb(232, 196, 42, 0.15)
            : javafx.scene.paint.Color.rgb(10, 20, 34));
        bg.setStroke(active
            ? javafx.scene.paint.Color.rgb(232, 196, 42, 0.6)
            : javafx.scene.paint.Color.rgb(26, 41, 64));
        bg.setStrokeWidth(1.5);

        Label lbl = new Label(symbol);
        lbl.setStyle("-fx-font-size: 10px; -fx-font-weight: 900; -fx-text-fill: "
            + (active ? "#E8C42A" : "#1E3050") + "; -fx-background-color: transparent;");
        lbl.setMouseTransparent(true);

        StackPane sp = new StackPane(bg, lbl);
        sp.setPrefSize(24, 20);
        sp.setMinSize(24, 20);
        sp.setMaxSize(24, 20);
        sp.setCursor(active ? javafx.scene.Cursor.HAND : javafx.scene.Cursor.DEFAULT);
        return sp;
    }

    private void refreshArrow(StackPane arrow, boolean active) {
        javafx.scene.shape.Rectangle bg =
            (javafx.scene.shape.Rectangle) arrow.getChildren().get(0);
        Label lbl = (Label) arrow.getChildren().get(1);
        bg.setFill(active
            ? javafx.scene.paint.Color.rgb(232, 196, 42, 0.15)
            : javafx.scene.paint.Color.rgb(10, 20, 34));
        bg.setStroke(active
            ? javafx.scene.paint.Color.rgb(232, 196, 42, 0.6)
            : javafx.scene.paint.Color.rgb(26, 41, 64));
        lbl.setStyle("-fx-font-size: 10px; -fx-font-weight: 900; -fx-text-fill: "
            + (active ? "#E8C42A" : "#1E3050") + "; -fx-background-color: transparent;");
        arrow.setCursor(active ? javafx.scene.Cursor.HAND : javafx.scene.Cursor.DEFAULT);
    }

    // Maps resource key to card image — same as TradeController.
    private javafx.scene.Node resImage(String key) {
        String filename = switch (key.toUpperCase()) {
            case "WOOD"   -> "card_wood.png";
            case "BRICK"  -> "card_brick.png";
            case "WHEAT"  -> "card_wheat.png";
            case "IRON"   -> "card_iron.png";
            case "BANANA" -> "card_banana.png";
            default       -> null;
        };
        if (filename == null) return new javafx.scene.layout.Region();
        var url = getClass().getResource("/assets/images/" + filename);
        if (url == null) return new javafx.scene.layout.Region();
        javafx.scene.image.ImageView iv = new javafx.scene.image.ImageView(
            new javafx.scene.image.Image(url.toExternalForm(), 36, 51, true, true));
        iv.setFitWidth(36);
        iv.setFitHeight(51);
        return iv;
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