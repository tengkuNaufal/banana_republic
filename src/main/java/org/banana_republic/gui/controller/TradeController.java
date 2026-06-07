package org.banana_republic.gui.controller;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

import org.banana_republic.gui.bridge.GUIBridge;
import org.banana_republic.gui.dto.TradeOfferDTO;
import org.banana_republic.gui.dto.TradePlayerDTO;
import org.banana_republic.gui.dto.TradeResultDTO;
import org.banana_republic.gui.dto.TradeStateDTO;

import javafx.animation.FadeTransition;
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
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Rectangle;
import javafx.util.Duration;

public class TradeController {

    private static final String[] RES_KEYS   = {"WOOD", "BRICK", "WHEAT", "IRON", "BANANA"};
    private static final String[] RES_LABELS = {"WOOD", "BRICK", "WHEAT", "ORE",  "BANANA"};

    private final GUIBridge                 bridge;
    private final Consumer<TradeResultDTO>  onClose;

    private final StackPane overlay;

    // Ringkasan trade yang berhasil — diteruskan ke onClose saat dismiss(true) agar
    // GameController bisa menganimasikan perpindahan kartu. null = trade tidak terjadi.
    private TradeResultDTO pendingResult;

    // ── Tab state ─────────────────────────────────────────────────────────
    private boolean isDomestic = true;
    private Label   tabDomestic;
    private Label   tabMaritime;
    private VBox    tabContent;

    // ── Domestic offer state ──────────────────────────────────────────────
    private final Map<String, Integer> giveAmounts    = new LinkedHashMap<>();
    private final Map<String, Integer> receiveAmounts = new LinkedHashMap<>();
    private String selectedTarget = null;

    // ── Maritime selection state ──────────────────────────────────────────
    // giveAmounts reused for maritime give (one resource at its rate)
    private String maritimeReceiveKey = null; // which resource player wants to receive

    // ── Live UI refs ──────────────────────────────────────────────────────
    // Domestic give steppers
    private final Map<String, Label>     giveValLabels   = new LinkedHashMap<>();
    private final Map<String, StackPane> givePlusLabels  = new LinkedHashMap<>();
    private final Map<String, StackPane> giveMinusLabels = new LinkedHashMap<>();
    // Domestic receive section — rebuilt on target change
    private VBox                         receiveSection;
    // Receive card refs — needed so we can apply blocked style without rebuilding
    private final Map<String, VBox>      receiveCardRefs     = new LinkedHashMap<>();
    private final Map<String, StackPane> receivePlusRefs     = new LinkedHashMap<>();
    private final Map<String, Label>     receiveConflictRefs = new LinkedHashMap<>();
    // Player chips
    private final List<HBox>             playerChips     = new ArrayList<>();
    // Maritime receive cards
    private final List<VBox>             maritimeRxCards = new ArrayList<>();
    // Footer buttons
    private Label                        submitBtn;
    // Running total label
    private Label                        giveTotalLabel;

    private TradeStateDTO tradeState;

    // ── Banner image views (crossfade on tab switch) ───────────────────────
    private ImageView bannerDomestic;
    private ImageView bannerMaritime;

    public TradeController(GUIBridge bridge, Consumer<TradeResultDTO> onClose) {
        this.bridge     = bridge;
        this.onClose    = onClose;
        this.tradeState = bridge.getTradeState();

        for (String key : RES_KEYS) {
            giveAmounts.put(key, 0);
            receiveAmounts.put(key, 0);
        }

        overlay = new StackPane();
        overlay.getStyleClass().add("td-overlay");
        overlay.getStylesheets().addAll(
            getClass().getResource("/css/theme.css").toExternalForm(),
            getClass().getResource("/css/trade.css").toExternalForm()
        );
        overlay.setOnMouseClicked(e -> {
            if (e.getTarget() == overlay) dismiss(false);
        });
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
        card.setPrefWidth(540);
        card.setMaxWidth(540);

        // Cap the card so it never exceeds the visible screen height.
        // Header + tabBar + banner + 2 separators + footer ~= 280 px fixed.
        // The remaining space is given to the scrollable tab content.
        double screenH = javafx.stage.Screen.getPrimary().getVisualBounds().getHeight();
        card.setMaxHeight(screenH - 60);

        ScrollPane scroll = buildTabContentWrapper();
        // Let the ScrollPane fill whatever space is left between banner and footer
        VBox.setVgrow(scroll, Priority.ALWAYS);

        card.getChildren().addAll(
            buildHeader(),
            buildTabBar(),
            buildBanner(),
            buildTabSeparator(),
            scroll,
            buildTabSeparator(),
            buildFooter()
        );
        return card;
    }

    // ── Header ────────────────────────────────────────────────────────────

    private HBox buildHeader() {
        // Logo — graceful fallback if asset missing
        var logoUrl = getClass().getResource("/assets/images/gro_trade_authority.png");
        HBox logoBox = new HBox();
        if (logoUrl != null) {
            ImageView logo = new ImageView(new Image(logoUrl.toExternalForm(), 108, 61, false, true));
            logo.setFitWidth(108);
            logo.setFitHeight(61);
            logoBox.getChildren().add(logo);
            logoBox.setPadding(new Insets(0, 12, 0, 0));
            logoBox.setAlignment(Pos.CENTER_LEFT);
        }

        Label title = new Label("Trade Resources");
        title.getStyleClass().add("td-title");

        Label close = new Label("×");
        close.getStyleClass().add("td-close");
        close.setOnMouseClicked(e -> dismiss(false));

        HBox header = new HBox();
        header.setAlignment(Pos.CENTER_LEFT);
        header.setPadding(new Insets(14, 20, 10, 20));
        HBox.setHgrow(title, Priority.ALWAYS);
        header.getChildren().addAll(logoBox, title, close);
        return header;
    }

    // ── Banner (crossfades between domestic/maritime images on tab switch) ─

    private StackPane buildBanner() {
        bannerDomestic = loadBannerImage("domestic_banner.png");
        bannerMaritime = loadBannerImage("maritime_banner.png");

        // Maritime starts invisible — domestic is active first
        bannerMaritime.setOpacity(0);

        // Clip to card width so image never bleeds outside rounded card
        Rectangle clip = new Rectangle(540, 140);
        clip.setArcWidth(0);
        clip.setArcHeight(0);

        StackPane banner = new StackPane(bannerDomestic, bannerMaritime);
        banner.setPrefSize(540, 140);
        banner.setMaxSize(540, 140);
        banner.setClip(clip);
        return banner;
    }

    private ImageView loadBannerImage(String filename) {
        var url = getClass().getResource("/assets/images/" + filename);
        ImageView iv = new ImageView();
        iv.setFitWidth(540);
        iv.setFitHeight(140);
        iv.setPreserveRatio(false);
        iv.setSmooth(true);
        if (url != null) iv.setImage(new Image(url.toExternalForm(), 540, 140, false, true));
        return iv;
    }

    private void crossfadeBanner(boolean toDomestic) {
        ImageView fadeIn  = toDomestic ? bannerDomestic : bannerMaritime;
        ImageView fadeOut = toDomestic ? bannerMaritime : bannerDomestic;

        FadeTransition out = new FadeTransition(Duration.millis(220), fadeOut);
        out.setToValue(0);

        FadeTransition in = new FadeTransition(Duration.millis(220), fadeIn);
        in.setToValue(1);

        out.play();
        in.play();
    }

    // ── Tab bar ───────────────────────────────────────────────────────────

    private HBox buildTabBar() {
        tabDomestic = new Label("Domestic Trade");
        tabMaritime = new Label("Maritime Trade");
        applyTabStyle(tabDomestic, true);
        applyTabStyle(tabMaritime, false);
        tabDomestic.setOnMouseClicked(e -> switchTab(true));
        tabMaritime.setOnMouseClicked(e -> switchTab(false));

        HBox bar = new HBox(24, tabDomestic, tabMaritime);
        bar.setPadding(new Insets(0, 20, 0, 20));
        bar.setAlignment(Pos.CENTER_LEFT);
        return bar;
    }

    private void applyTabStyle(Label tab, boolean active) {
        tab.getStyleClass().setAll(active ? "td-tab-active" : "td-tab");
    }

    private void switchTab(boolean domestic) {
        isDomestic = domestic;
        applyTabStyle(tabDomestic, domestic);
        applyTabStyle(tabMaritime, !domestic);
        crossfadeBanner(domestic);
        resetAllAmounts();
        rebuildTabContent();
        refreshFooter();
    }

    // ── Tab content ───────────────────────────────────────────────────────

    private ScrollPane buildTabContentWrapper() {
        tabContent = new VBox(0);
        rebuildTabContent();

        ScrollPane scroll = new ScrollPane(tabContent);
        scroll.setFitToWidth(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroll.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        // Transparent background so td-card styling shows through
        scroll.setStyle("-fx-background-color: transparent; -fx-background: transparent;");
        scroll.getStyleClass().add("td-scroll");
        return scroll;
    }

    private void rebuildTabContent() {
        tabContent.getChildren().clear();
        tabContent.getChildren().add(isDomestic ? buildDomesticContent() : buildMaritimeContent());
    }

    // ── Domestic Tab ──────────────────────────────────────────────────────

    private VBox buildDomesticContent() {
        VBox content = new VBox(16);
        content.setPadding(new Insets(18, 16, 18, 16));

        // Give section with running total
        VBox giveSection = buildDomesticGiveSection();

        // Receive section — stored as field so it can be rebuilt when target changes
        receiveSection = buildDomesticReceiveSection();

        content.getChildren().addAll(giveSection, receiveSection, buildOfferToSection());
        return content;
    }

    private VBox buildDomesticGiveSection() {
        Label lbl = new Label("I WANT TO GIVE");
        lbl.getStyleClass().add("td-section-label");

        HBox cards = new HBox(6);
        cards.setAlignment(Pos.CENTER_LEFT);

        giveValLabels.clear();
        givePlusLabels.clear();
        giveMinusLabels.clear();

        for (int i = 0; i < RES_KEYS.length; i++) {
            String key  = RES_KEYS[i];
            String name = RES_LABELS[i];
            int    max  = tradeState.activeResources().getOrDefault(key, 0);
            cards.getChildren().add(buildGiveCard(key, name, max));
        }

        // Running total display
        giveTotalLabel = new Label("Giving: 0 cards");
        giveTotalLabel.getStyleClass().add("td-total-label");

        HBox headerRow = new HBox();
        headerRow.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(lbl, Priority.ALWAYS);

        // Reset button
        Label resetBtn = new Label("RESET");
        resetBtn.getStyleClass().add("td-reset-btn");
        resetBtn.setOnMouseClicked(e -> {
            resetAllAmounts();
            rebuildTabContent();
            refreshFooter();
        });

        headerRow.getChildren().addAll(lbl, giveTotalLabel, resetBtn);
        return new VBox(8, headerRow, cards);
    }

    private VBox buildGiveCard(String key, String name, int max) {
        Label nameL = new Label(name);
        nameL.getStyleClass().add("td-res-name");

        Label holdL = new Label("Hold: " + tradeState.activeResources().getOrDefault(key, 0));
        holdL.getStyleClass().add("td-res-count");

        Label valL = new Label("0");
        valL.getStyleClass().add("td-stepper-val");
        giveValLabels.put(key, valL);

        StackPane minus = makeArrow("◀", false);
        StackPane plus  = makeArrow("▶", max > 0);
        giveMinusLabels.put(key, minus);
        givePlusLabels.put(key, plus);

        minus.setOnMouseClicked(e -> {
            int cur = giveAmounts.get(key);
            if (cur <= 0) return;
            giveAmounts.put(key, cur - 1);
            valL.setText(String.valueOf(cur - 1));
            updateStepperStyles(minus, plus, cur - 1, max);
            onGiveChanged();
        });
        plus.setOnMouseClicked(e -> {
            int cur = giveAmounts.get(key);
            if (cur >= max) return;
            giveAmounts.put(key, cur + 1);
            valL.setText(String.valueOf(cur + 1));
            updateStepperStyles(minus, plus, cur + 1, max);
            onGiveChanged();
        });

        HBox stepperRow = new HBox(4, minus, valL, plus);
        stepperRow.setAlignment(Pos.CENTER);
        stepperRow.setMaxWidth(80);

        nameL.setMaxWidth(76);
        holdL.setMaxWidth(76);

        VBox card = new VBox(4, resImage(key), nameL, holdL, stepperRow);
        card.setAlignment(Pos.CENTER);
        card.getStyleClass().add("td-res-card");
        card.setPrefWidth(80);
        card.setMaxWidth(80);
        if (max <= 0) card.setOpacity(0.38);
        return card;
    }

    // Receive section — rebuilt whenever selectedTarget changes so max is capped correctly.
    private VBox buildDomesticReceiveSection() {
        Label lbl = new Label("I WANT TO RECEIVE");
        lbl.getStyleClass().add("td-section-label");

        HBox cards = new HBox(6);
        cards.setAlignment(Pos.CENTER_LEFT);

        // Clear stale refs before rebuilding
        receiveCardRefs.clear();
        receivePlusRefs.clear();
        receiveConflictRefs.clear();

        for (int i = 0; i < RES_KEYS.length; i++) {
            String key  = RES_KEYS[i];
            String name = RES_LABELS[i];
            int    max  = getTargetMax(key);
            int    cur  = receiveAmounts.getOrDefault(key, 0);
            if (cur > max) { cur = max; receiveAmounts.put(key, cur); }
            cards.getChildren().add(buildReceiveCard(key, name, max, cur));
        }

        String hint = selectedTarget == null
            ? "Select a player below to set amounts"
            : "Capped to " + selectedTarget + "'s inventory";
        Label hintL = new Label(hint);
        hintL.getStyleClass().add("td-receive-hint");

        return new VBox(8, lbl, cards, hintL);
    }

    private VBox buildReceiveCard(String key, String name, int max, int currentVal) {
        Label nameL = new Label(name);
        nameL.getStyleClass().add("td-res-name");

        Label valL = new Label(String.valueOf(currentVal));
        valL.getStyleClass().add("td-stepper-val");

        StackPane minus = makeArrow("◀", currentVal > 0);
        StackPane plus  = makeArrow("▶", max > 0 && currentVal < max);

        // Conflict hint label — hidden until this card is blocked by give side
        Label conflictLbl = new Label("Already\nin Give");
        conflictLbl.getStyleClass().add("td-conflict-hint");
        conflictLbl.setVisible(false);
        conflictLbl.setManaged(false);

        minus.setOnMouseClicked(e -> {
            int cur = receiveAmounts.get(key);
            if (cur <= 0) return;
            receiveAmounts.put(key, cur - 1);
            valL.setText(String.valueOf(cur - 1));
            updateStepperStyles(minus, plus, cur - 1, max);
            refreshFooter();
        });
        plus.setOnMouseClicked(e -> {
            int cur = receiveAmounts.get(key);
            if (cur >= max) return;
            // Blocked silently before — now the card visually explains it, so still block
            if (giveAmounts.getOrDefault(key, 0) > 0) return;
            receiveAmounts.put(key, cur + 1);
            valL.setText(String.valueOf(cur + 1));
            updateStepperStyles(minus, plus, cur + 1, max);
            refreshFooter();
        });

        HBox stepperRow = new HBox(4, minus, valL, plus);
        stepperRow.setAlignment(Pos.CENTER);
        stepperRow.setMaxWidth(80);

        nameL.setMaxWidth(76);
        conflictLbl.setPrefWidth(74);
        conflictLbl.setMaxWidth(80);

        VBox card = new VBox(4, resImage(key), nameL, stepperRow, conflictLbl);
        card.setAlignment(Pos.CENTER);
        card.getStyleClass().add("td-res-card");
        card.setPrefWidth(80);
        card.setMaxWidth(80);
        if (max <= 0) card.setOpacity(0.38);

        // Register refs for live conflict refresh
        receiveCardRefs.put(key, card);
        receivePlusRefs.put(key, plus);
        receiveConflictRefs.put(key, conflictLbl);

        return card;
    }

    // Returns how many of `key` the currently selected target has.
    // Returns 0 if no target is selected.
    private int getTargetMax(String key) {
        if (selectedTarget == null) return 0;
        return tradeState.allPlayers().stream()
            .filter(p -> p.name().equals(selectedTarget))
            .findFirst()
            .map(p -> p.resources().getOrDefault(key, 0))
            .orElse(0);
    }

    // Called when give amounts change — re-evaluate eligible chips and receive conflicts live
    private void onGiveChanged() {
        refreshGiveTotal();
        refreshReceiveConflicts();
        refreshEligibilityLive();
        refreshFooter();
    }

    // For each receive card: if the same key has giveAmount > 0, apply blocked state.
    // Also auto-resets receive amount to 0 and disables the + arrow.
    private void refreshReceiveConflicts() {
        for (String key : RES_KEYS) {
            VBox      card        = receiveCardRefs.get(key);
            StackPane plus        = receivePlusRefs.get(key);
            Label     conflictLbl = receiveConflictRefs.get(key);
            if (card == null) continue;   // receive section not yet built

            boolean isBlocked = giveAmounts.getOrDefault(key, 0) > 0;
            int     max       = getTargetMax(key);

            if (isBlocked) {
                // Auto-reset the receive amount if it was > 0
                if (receiveAmounts.getOrDefault(key, 0) > 0) {
                    receiveAmounts.put(key, 0);
                    // Update the val label (child index 2 → stepperRow → child 1)
                    updateReceiveValLabel(card, "0");
                }
                card.getStyleClass().setAll("td-res-card-blocked");
                card.setOpacity(1.0);
                if (plus != null) refreshArrow(plus, false);
                if (conflictLbl != null) {
                    conflictLbl.setVisible(true);
                    conflictLbl.setManaged(true);
                }
            } else {
                // Restore normal style — respect original disabled state (max <= 0)
                card.getStyleClass().setAll("td-res-card");
                card.setOpacity(max <= 0 ? 0.38 : 1.0);
                int cur = receiveAmounts.getOrDefault(key, 0);
                if (plus != null) refreshArrow(plus, max > 0 && cur < max);
                if (conflictLbl != null) {
                    conflictLbl.setVisible(false);
                    conflictLbl.setManaged(false);
                }
            }
        }
    }

    // Walks the card's VBox children to find and update the value Label inside the stepper row.
    // Card structure: [imageNode, nameLabel, stepperRow(minus, valLabel, plus), conflictLabel]
    private void updateReceiveValLabel(VBox card, String text) {
        // stepperRow is at index 2
        if (card.getChildren().size() < 3) return;
        if (card.getChildren().get(2) instanceof HBox stepperRow) {
            if (stepperRow.getChildren().size() >= 2
                    && stepperRow.getChildren().get(1) instanceof Label valL) {
                valL.setText(text);
            }
        }
    }

    private void refreshGiveTotal() {
        if (giveTotalLabel == null) return;
        int total = giveAmounts.values().stream().mapToInt(Integer::intValue).sum();
        giveTotalLabel.setText(total > 0 ? "Giving: " + total : "");
    }

    // Re-evaluate which chips are eligible based on current receiveAmounts + target inventory.
    // Spec: only show players who have enough of what's being requested.
    private void refreshEligibilityLive() {
        for (HBox chip : playerChips) {
            String pname = (String) chip.getUserData();
            TradePlayerDTO player = tradeState.allPlayers().stream()
                .filter(p -> p.name().equals(pname)).findFirst().orElse(null);
            if (player == null) continue;

            boolean eligible = isPlayerEligible(player);
            boolean selected = pname.equals(selectedTarget);

            if (!eligible) {
                // Deselect if previously selected and now ineligible
                if (selected) {
                    selectedTarget = null;
                    // Rebuild receive section since target cleared
                    rebuildReceiveSection();
                }
                chip.getStyleClass().setAll("td-player-chip-disabled");
                chip.setStyle("");
                chip.setOnMouseClicked(null);
                chip.setCursor(javafx.scene.Cursor.DEFAULT);
            } else {
                chip.getStyleClass().setAll(selected ? "td-player-chip-selected" : "td-player-chip");
                chip.setStyle(selected ? "-fx-border-color: " + player.color() + ";" : "");
                chip.setOnMouseClicked(e -> {
                    selectedTarget = pname;
                    refreshChipStyles();
                    rebuildReceiveSection();
                    refreshFooter();
                });
                chip.setCursor(javafx.scene.Cursor.HAND);
            }
        }
    }

    // A player is eligible if they have at least 1 of any resource the active player wants to give.
    // (They just need to be able to fulfill some trade — exact amounts checked on receive side.)
    private boolean isPlayerEligible(TradePlayerDTO player) {
        // Eligible if they have any resources at all (active player decides what to ask)
        // Per spec: UI shows players who have enough of what's being *requested*
        // Since receive amounts may be 0 initially, fall back to: has any resource
        boolean anyReceiveSet = receiveAmounts.values().stream().anyMatch(v -> v > 0);
        if (!anyReceiveSet) {
            return player.resources().values().stream().anyMatch(v -> v > 0);
        }
        // Check each resource the active player wants to receive
        for (String key : RES_KEYS) {
            int want = receiveAmounts.getOrDefault(key, 0);
            if (want > 0 && player.resources().getOrDefault(key, 0) < want) return false;
        }
        return true;
    }

    private void rebuildReceiveSection() {
        if (receiveSection == null) return;
        VBox parent = (VBox) receiveSection.getParent();
        if (parent == null) return;
        int idx = parent.getChildren().indexOf(receiveSection);
        if (idx < 0) return;
        receiveSection = buildDomesticReceiveSection();
        parent.getChildren().set(idx, receiveSection);
    }

    // ── OFFER TO section ──────────────────────────────────────────────────

    private VBox buildOfferToSection() {
        Label lbl = new Label("OFFER TO");
        lbl.getStyleClass().add("td-offer-label");

        HBox chips = new HBox(10);
        chips.setAlignment(Pos.CENTER_LEFT);
        playerChips.clear();

        for (TradePlayerDTO p : tradeState.allPlayers()) {
            HBox chip = buildPlayerChip(p);
            chips.getChildren().add(chip);
            playerChips.add(chip);
        }

        return new VBox(10, lbl, chips);
    }

    private HBox buildPlayerChip(TradePlayerDTO player) {
        Circle dot = new Circle(7);
        dot.setFill(Color.web(player.color()));

        Label nameLbl = new Label(player.name());
        nameLbl.getStyleClass().add("td-chip-name");

        int resTotal = player.resources().values().stream().mapToInt(Integer::intValue).sum();
        Label resLbl = new Label(resTotal + " res");
        resLbl.getStyleClass().add("td-chip-res");

        VBox nameCol = new VBox(1, nameLbl, resLbl);
        nameCol.setAlignment(Pos.CENTER_LEFT);

        HBox chip = new HBox(8, dot, nameCol);
        chip.setAlignment(Pos.CENTER_LEFT);
        chip.getStyleClass().add(player.eligible() ? "td-player-chip" : "td-player-chip-disabled");
        chip.setUserData(player.name());

        if (player.eligible()) {
            chip.setOnMouseClicked(e -> {
                selectedTarget = player.name();
                refreshChipStyles();
                rebuildReceiveSection();
                refreshFooter();
            });
            chip.setCursor(javafx.scene.Cursor.HAND);
        }
        return chip;
    }

    private void refreshChipStyles() {
        for (HBox chip : playerChips) {
            String pname = (String) chip.getUserData();
            boolean selected = pname.equals(selectedTarget);
            TradePlayerDTO player = tradeState.allPlayers().stream()
                .filter(p -> p.name().equals(pname)).findFirst().orElse(null);
            if (player == null) continue;

            boolean eligible = isPlayerEligible(player);
            if (!eligible) {
                chip.getStyleClass().setAll("td-player-chip-disabled");
                chip.setStyle("");
            } else if (selected) {
                chip.getStyleClass().setAll("td-player-chip-selected");
                chip.setStyle("-fx-border-color: " + player.color() + ";");
            } else {
                chip.getStyleClass().setAll("td-player-chip");
                chip.setStyle("");
            }
        }
    }

    // ── Maritime Tab ──────────────────────────────────────────────────────

    private VBox buildMaritimeContent() {
        VBox content = new VBox(20);
        content.setPadding(new Insets(18, 16, 18, 16));

        Label info = new Label(
            "Trade with the bank. Click a resource to give (at its rate), " +
            "then select what you want to receive.");
        info.getStyleClass().add("td-maritime-info");
        info.setWrapText(true);

        content.getChildren().addAll(info, buildMaritimeGiveSection(), buildMaritimeReceiveSection());
        return content;
    }

    // Give: click a card to select it — gives exactly `rate` of that resource
    private VBox buildMaritimeGiveSection() {
        Label lbl = new Label("I WANT TO GIVE");
        lbl.getStyleClass().add("td-section-label");

        HBox cards = new HBox(6);
        cards.setAlignment(Pos.CENTER_LEFT);

        Map<String, Integer> rates = tradeState.maritimeRates();

        for (int i = 0; i < RES_KEYS.length; i++) {
            String key  = RES_KEYS[i];
            String name = RES_LABELS[i];
            int    rate = rates.getOrDefault(key, 4);
            int    have = tradeState.activeResources().getOrDefault(key, 0);
            boolean canAfford = have >= rate;

            Label nameL = new Label(name);
            nameL.getStyleClass().add("td-res-name");
            nameL.setMaxWidth(76);

            Label rateBadge = new Label(rate + ":1");
            rateBadge.getStyleClass().add(rate <= 2 ? "td-rate-badge-special" : "td-rate-badge");

            Label holdL = new Label("Hold: " + have);
            holdL.getStyleClass().add("td-res-count");
            holdL.setMaxWidth(76);

            VBox card = new VBox(4, resImage(key), nameL, rateBadge, holdL);
            card.setAlignment(Pos.CENTER);
            card.setPrefWidth(80);
            card.setMaxWidth(80);
            card.setUserData(key);
            card.getStyleClass().add("td-res-card");
            if (!canAfford) {
                card.setOpacity(0.38);
                card.setMouseTransparent(true); // #5: fully disable pointer events
            } else {
                card.setOnMouseClicked(e -> {
                    // Clear all give amounts; set this one to rate
                    for (String k : RES_KEYS) giveAmounts.put(k, 0);
                    giveAmounts.put(key, rate);
                    // Update selection highlight on siblings
                    for (var node : cards.getChildren()) {
                        if (node instanceof VBox vc) {
                            boolean sel = key.equals(vc.getUserData());
                            vc.getStyleClass().setAll(sel ? "td-res-card-active" : "td-res-card");
                        }
                    }
                    // #8: if current maritime receive is same type as give, clear it
                    if (key.equals(maritimeReceiveKey)) {
                        maritimeReceiveKey = null;
                        refreshMaritimeReceiveCards();
                    }
                    refreshFooter();
                });
                card.setCursor(javafx.scene.Cursor.HAND);
            }
            cards.getChildren().add(card);
        }
        return new VBox(8, lbl, cards);
    }

    // Receive: click to select ONE resource — always receives exactly 1
    // No steppers. Excludes same type as give (#8).
    private VBox buildMaritimeReceiveSection() {
        Label lbl = new Label("I WANT TO RECEIVE (1 card)");
        lbl.getStyleClass().add("td-section-label");

        HBox cards = new HBox(6);
        cards.setAlignment(Pos.CENTER_LEFT);
        maritimeRxCards.clear();

        for (int i = 0; i < RES_KEYS.length; i++) {
            String key  = RES_KEYS[i];
            String name = RES_LABELS[i];

            Label nameL = new Label(name);
            nameL.getStyleClass().add("td-res-name");
            nameL.setMaxWidth(76);

            VBox card = new VBox(4, resImage(key), nameL);
            card.setAlignment(Pos.CENTER);
            card.setPrefWidth(80);
            card.setMaxWidth(80);
            card.setMinHeight(52);
            card.setUserData(key);
            maritimeRxCards.add(card);

            updateMaritimeRxCardStyle(card, key);

            card.setOnMouseClicked(e -> {
                // #8: cannot receive same type as give
                String giveKey = getCurrentMaritimeGiveKey();
                if (key.equals(giveKey)) return;
                maritimeReceiveKey = key;
                refreshMaritimeReceiveCards();
                refreshFooter();
            });
            card.setCursor(javafx.scene.Cursor.HAND);
            cards.getChildren().add(card);
        }
        return new VBox(8, lbl, cards);
    }

    private void refreshMaritimeReceiveCards() {
        for (VBox card : maritimeRxCards) {
            String key = (String) card.getUserData();
            updateMaritimeRxCardStyle(card, key);
        }
    }

    private void updateMaritimeRxCardStyle(VBox card, String key) {
        String giveKey = getCurrentMaritimeGiveKey();
        boolean isSameAsGive = key.equals(giveKey);
        boolean isSelected   = key.equals(maritimeReceiveKey);

        if (isSameAsGive) {
            card.getStyleClass().setAll("td-res-card");
            card.setOpacity(0.25);
            card.setMouseTransparent(true);
        } else if (isSelected) {
            card.getStyleClass().setAll("td-res-card-active");
            card.setOpacity(1.0);
            card.setMouseTransparent(false);
        } else {
            card.getStyleClass().setAll("td-res-card");
            card.setOpacity(1.0);
            card.setMouseTransparent(false);
        }
    }

    private String getCurrentMaritimeGiveKey() {
        for (String key : RES_KEYS) {
            if (giveAmounts.getOrDefault(key, 0) > 0) return key;
        }
        return null;
    }

    // ── Footer ────────────────────────────────────────────────────────────

    private HBox buildFooter() {
        Label cancelBtn = new Label("CANCEL");
        cancelBtn.getStyleClass().add("td-btn-cancel");
        cancelBtn.setOnMouseClicked(e -> dismiss(false));

        submitBtn = new Label(isDomestic ? "SUBMIT OFFER" : "TRADE NOW");
        submitBtn.getStyleClass().add("td-btn-submit-disabled");
        submitBtn.setOnMouseClicked(e -> {
            if (!isSubmittable()) return;
            if (isDomestic) {
                submitOffer(selectedTarget);
            } else {
                submitMaritime();
            }
        });

        HBox footer = new HBox(10, cancelBtn, submitBtn);
        footer.setAlignment(Pos.CENTER_RIGHT);
        footer.setPadding(new Insets(14, 20, 18, 20));
        return footer;
    }

    private void refreshFooter() {
        if (submitBtn == null) return;
        boolean ok = isSubmittable();
        submitBtn.getStyleClass().setAll(ok ? "td-btn-submit" : "td-btn-submit-disabled");
        submitBtn.setText(isDomestic ? "SUBMIT OFFER" : "TRADE NOW");
    }

    // ── Validation ────────────────────────────────────────────────────────

    // True if give and receive are both non-zero and no same-type overlap (#1)
    private boolean isOfferValid() {
        boolean hasGive    = giveAmounts.values().stream().anyMatch(v -> v > 0);
        boolean hasReceive = isDomestic
            ? receiveAmounts.values().stream().anyMatch(v -> v > 0)
            : maritimeReceiveKey != null;
        if (!hasGive || !hasReceive) return false;
        // #1: same-type check for domestic
        if (isDomestic) {
            for (String key : RES_KEYS) {
                if (giveAmounts.getOrDefault(key, 0) > 0
                        && receiveAmounts.getOrDefault(key, 0) > 0) return false;
            }
        }
        return true;
    }

    // Submittable = offer valid + target selected (domestic) or give+receive selected (maritime)
    private boolean isSubmittable() {
        if (!isOfferValid()) return false;
        if (isDomestic) return selectedTarget != null;
        // Maritime: give key selected and receive key selected and they differ (#8)
        String giveKey = getCurrentMaritimeGiveKey();
        return giveKey != null && maritimeReceiveKey != null && !giveKey.equals(maritimeReceiveKey);
    }

    // ── Submit ────────────────────────────────────────────────────────────

    private void submitOffer(String target) {
        Map<String, Integer> offered   = new LinkedHashMap<>(giveAmounts);
        Map<String, Integer> requested = new LinkedHashMap<>(receiveAmounts);
        TradeOfferDTO offer = new TradeOfferDTO(offered, requested, target);
        TradePlayerDTO targetPlayer = tradeState.allPlayers().stream()
            .filter(p -> p.name().equals(target))
            .findFirst()
            .orElse(null);
        if (targetPlayer != null && targetPlayer.bot()) {
            showResponseDialog(offer, target);
            return;
        }
        showPassDeviceThen(target, offer);
    }

    // Shows a brief "pass device to [target]" banner, then auto-transitions
    // to TradeResponseController. No button click required — moves automatically.
    private void showPassDeviceThen(String targetName, TradeOfferDTO offer) {
        VBox card = (VBox) overlay.getChildren().get(0);
        card.getChildren().clear();

        // Pass-device banner
        Label icon = new Label("📱");
        icon.setStyle("-fx-font-size: 36px;");

        Label passLbl = new Label("Pass device to");
        passLbl.setStyle("-fx-font-family: 'Exo2'; -fx-font-size: 13px; -fx-text-fill: #7A93B8;");

        Label nameLbl = new Label(targetName);
        nameLbl.setStyle("-fx-font-family: 'Exo2'; -fx-font-size: 22px; -fx-font-weight: 700; " +
            "-fx-text-fill: #E8EDF5;");

        Label waitLbl = new Label("Moving automatically…");
        waitLbl.setStyle("-fx-font-family: 'Exo2'; -fx-font-size: 11px; -fx-text-fill: #3A5070;");

        VBox banner = new VBox(10, icon, passLbl, nameLbl, waitLbl);
        banner.setAlignment(Pos.CENTER);
        banner.setPadding(new Insets(48, 40, 48, 40));
        banner.getStyleClass().add("td-card");
        banner.setPrefWidth(360);
        banner.setMaxWidth(360);

        overlay.getChildren().setAll(banner);

        // After 1.8 s, swap overlay content to TradeResponseController
        javafx.animation.PauseTransition pause = new javafx.animation.PauseTransition(
            javafx.util.Duration.millis(1800));
        pause.setOnFinished(e -> showResponseDialog(offer, targetName));
        pause.play();
    }

    private void showResponseDialog(TradeOfferDTO offer, String targetName) {
        TradePlayerDTO targetPlayer = tradeState.allPlayers().stream()
            .filter(p -> p.name().equals(targetName))
            .findFirst()
            .orElse(null);
        if (targetPlayer == null) { dismiss(false); return; }

        if (targetPlayer.bot()) {
            boolean accepted = bridge.checkEligibility(targetName, offer);
            if (accepted) {
                handleResponseAction("ACCEPT", offer);
            } else {
                handleResponseAction("REJECT", offer);
            }
            return;
        }

        TradeResponseController responseCtrl = new TradeResponseController(
            bridge, offer, targetPlayer,
            tradeState.activeResources(),          // ← active player's inventory for counter max
            action -> handleResponseAction(action, offer),
            counterOffer -> handleCounterOffer(counterOffer)
        );

        overlay.getChildren().setAll(responseCtrl.getOverlay());
    }

    // acceptedOffer harus berorientasi dari sudut pandang pemain aktif:
    // offered = yang diberikan pemain aktif, requested = yang diterima pemain aktif.
    private void handleResponseAction(String action, TradeOfferDTO acceptedOffer) {
        switch (action) {
            case "ACCEPT" -> {
                // Eksekusi trade ke backend SAAT diterima (sebelumnya tak pernah dijalankan
                // sehingga resource tidak berubah meski UI menampilkan sukses).
                boolean ok = bridge.submitTrade(acceptedOffer);
                if (ok) {
                    // acceptedOffer berorientasi dari sudut pandang pemain aktif:
                    // offered = diberikan pemain aktif, requested = diterima pemain aktif.
                    pendingResult = new TradeResultDTO(
                        new LinkedHashMap<>(acceptedOffer.offered()),
                        new LinkedHashMap<>(acceptedOffer.requested()),
                        false,
                        acceptedOffer.targetPlayer());
                }
                showResultBanner(ok ? "✅" : "⚠️",
                    ok ? "Trade Accepted!" : "Trade Failed",
                    () -> dismiss(ok));
            }
            case "REJECT" -> {
                showResultBanner("❌", "Offer Rejected", () -> dismiss(false));
            }
        }
    }

    // Membalik orientasi offer (give ⇄ want). Dipakai saat pemain aktif menerima
    // counter-offer dari lawan, agar eksekusi trade-nya benar dari sisi pemain aktif.
    private TradeOfferDTO reverseOffer(TradeOfferDTO o) {
        return new TradeOfferDTO(
            new LinkedHashMap<>(o.requested()),
            new LinkedHashMap<>(o.offered()),
            o.targetPlayer());
    }

    // Counter-offer: show pass-device back to active player,
    // then rebuild the trade form pre-filled with the counter-offer details.
    private void handleCounterOffer(TradeOfferDTO counterOffer) {
        showPassDeviceBackThen(counterOffer);
    }

    private void showPassDeviceBackThen(TradeOfferDTO counterOffer) {
        Label icon = new Label("📱");
        icon.setStyle("-fx-font-size: 36px;");

        Label passLbl = new Label("Pass device back to");
        passLbl.setStyle("-fx-font-family: 'Exo2'; -fx-font-size: 13px; -fx-text-fill: #7A93B8;");

        Label nameLbl = new Label("Active Player");
        nameLbl.setStyle("-fx-font-family: 'Exo2'; -fx-font-size: 22px; -fx-font-weight: 700; " +
            "-fx-text-fill: #E8EDF5;");

        Label subLbl = new Label("Counter-offer incoming…");
        subLbl.setStyle("-fx-font-family: 'Exo2'; -fx-font-size: 11px; -fx-text-fill: #3A5070;");

        VBox banner = new VBox(10, icon, passLbl, nameLbl, subLbl);
        banner.setAlignment(Pos.CENTER);
        banner.setPadding(new Insets(48, 40, 48, 40));
        banner.getStyleClass().add("td-card");
        banner.setPrefWidth(360);
        banner.setMaxWidth(360);

        overlay.getChildren().setAll(banner);

        javafx.animation.PauseTransition pause = new javafx.animation.PauseTransition(
            javafx.util.Duration.millis(1800));
        pause.setOnFinished(e -> {
            // Active player responds to the counter — reuse TradeResponseController
            String counterTarget = counterOffer.targetPlayer();
            TradePlayerDTO counterPlayerDTO = tradeState.allPlayers().stream()
                .filter(p -> p.name().equals(counterTarget))
                .findFirst()
                .orElse(null);
            if (counterPlayerDTO == null) { dismiss(false); return; }

            TradeResponseController activeResponse = new TradeResponseController(
                bridge, counterOffer, counterPlayerDTO,
                tradeState.activeResources(),       // ← correct inventory for counter max
                action -> handleResponseAction(action, reverseOffer(counterOffer)),
                nextCounter -> handleCounterOffer(nextCounter)
            );
            overlay.getChildren().setAll(activeResponse.getOverlay());
        });
        pause.play();
    }

    private void showResultBanner(String icon, String message, Runnable onDone) {
        Label iconLbl = new Label(icon);
        iconLbl.setStyle("-fx-font-size: 36px;");
        Label msgLbl = new Label(message);
        msgLbl.setStyle("-fx-font-family: 'Exo2'; -fx-font-size: 18px; " +
            "-fx-font-weight: 700; -fx-text-fill: #E8EDF5;");

        VBox banner = new VBox(12, iconLbl, msgLbl);
        banner.setAlignment(Pos.CENTER);
        banner.setPadding(new Insets(48, 40, 48, 40));
        banner.getStyleClass().add("td-card");
        banner.setPrefWidth(320);
        banner.setMaxWidth(320);

        overlay.getChildren().setAll(banner);

        javafx.animation.PauseTransition pause = new javafx.animation.PauseTransition(
            javafx.util.Duration.millis(1200));
        pause.setOnFinished(e -> onDone.run());
        pause.play();
    }

    private void submitMaritime() {
        String giveKey = getCurrentMaritimeGiveKey();
        Map<String, Integer> offered   = Map.of(giveKey, giveAmounts.get(giveKey));
        Map<String, Integer> requested = Map.of(maritimeReceiveKey, 1);
        boolean ok = bridge.submitTrade(new TradeOfferDTO(offered, requested, null));
        if (ok) {
            pendingResult = new TradeResultDTO(
                new LinkedHashMap<>(offered), new LinkedHashMap<>(requested), true, null);
        }
        dismiss(ok);
    }

    // ── Helpers ───────────────────────────────────────────────────────────

    private void resetAllAmounts() {
        for (String key : RES_KEYS) {
            giveAmounts.put(key, 0);
            receiveAmounts.put(key, 0);
        }
        maritimeReceiveKey = null;
        selectedTarget     = null;
    }

    // Maps resource key to its card image filename.
    // Returns a fixed-size ImageView, or empty region if asset missing.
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
        ImageView iv = new ImageView(new Image(url.toExternalForm(), 36, 51, true, true));
        iv.setFitWidth(36);
        iv.setFitHeight(51);
        return iv;
    }

    // Builds a StackPane stepper arrow — no Button/CSS, pure shapes.
    // symbol: "◀" or "▶", active controls color and cursor.
    private StackPane makeArrow(String symbol, boolean active) {
        Rectangle bg = new Rectangle(22, 22);
        bg.setArcWidth(5);
        bg.setArcHeight(5);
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
        sp.setPrefSize(22, 22);
        sp.setMinSize(22, 22);
        sp.setMaxSize(22, 22);
        sp.setCursor(active
            ? javafx.scene.Cursor.HAND
            : javafx.scene.Cursor.DEFAULT);
        return sp;
    }

    private void updateStepperStyles(StackPane minus, StackPane plus, int cur, int max) {
        refreshArrow(minus, cur > 0);
        refreshArrow(plus, cur < max);
    }

    private void refreshArrow(StackPane arrow, boolean active) {
        Rectangle bg = (Rectangle) arrow.getChildren().get(0);
        Label lbl    = (Label)     arrow.getChildren().get(1);
        bg.setFill(active
            ? javafx.scene.paint.Color.rgb(232, 196, 42, 0.15)
            : javafx.scene.paint.Color.rgb(10, 20, 34));
        bg.setStroke(active
            ? javafx.scene.paint.Color.rgb(232, 196, 42, 0.6)
            : javafx.scene.paint.Color.rgb(26, 41, 64));
        lbl.setStyle("-fx-font-size: 10px; -fx-font-weight: 900; -fx-text-fill: "
            + (active ? "#E8C42A" : "#1E3050") + "; -fx-background-color: transparent;");
        arrow.setCursor(active
            ? javafx.scene.Cursor.HAND
            : javafx.scene.Cursor.DEFAULT);
    }

    private Region buildTabSeparator() {
        Region sep = new Region();
        sep.getStyleClass().add("td-separator");
        sep.setMaxWidth(Double.MAX_VALUE);
        return sep;
    }

    private void dismiss(boolean submitted) {
        TradeResultDTO result = submitted ? pendingResult : null;
        FadeTransition ft = new FadeTransition(Duration.millis(140), overlay);
        ft.setToValue(0);
        ft.setOnFinished(e -> onClose.accept(result));
        ft.play();
    }
}
