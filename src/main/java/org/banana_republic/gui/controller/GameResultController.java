package org.banana_republic.gui.controller;

import javafx.animation.FadeTransition;
import javafx.geometry.HPos;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.util.Duration;

import org.banana_republic.gui.bridge.GUIBridge;
import org.banana_republic.gui.dto.GameResultDTO;
import org.banana_republic.gui.dto.PlayerResultDTO;
import org.banana_republic.gui.scene.SceneManager;

// Layar Game Result — ditampilkan setelah seorang pemain memenangkan permainan.
// Menampilkan pemenang, total durasi main, dan rincian Poin Prestasi per pemain.
public class GameResultController {

    private static final int W = 1100;
    private static final int H = 700;

    // Judul kolom rincian + pengali VP-nya (aturan game, tetap).
    private static final String[] COLS = {
        "POS PANTAU", "LABORATORIUM", "KARTU SPESIAL", "POIN RAHASIA"
    };

    private final GUIBridge bridge;
    private final StackPane root;

    public GameResultController(GUIBridge bridge) {
        this.bridge = bridge;
        root = new StackPane();
        root.setPrefSize(W, H);
        root.getStyleClass().add("gr-root");
        root.getStylesheets().addAll(
            getClass().getResource("/css/theme.css").toExternalForm(),
            getClass().getResource("/css/gameresult.css").toExternalForm()
        );
        build();
        playFadeIn();
    }

    public StackPane getRoot() { return root; }

    // ── Build ─────────────────────────────────────────────────────────────

    private void build() {
        GameResultDTO data = bridge.getGameResult();

        VBox panel = new VBox(0);
        panel.getStyleClass().add("gr-panel");
        panel.setAlignment(Pos.TOP_CENTER);
        panel.setMaxSize(720, Region.USE_PREF_SIZE);

        panel.getChildren().addAll(
            buildTitle(data),
            spacer(24),
            buildPlayTimeBox(data),
            spacer(28),
            buildBreakdown(data),
            spacer(28),
            buildFooter()
        );

        root.getChildren().add(panel);
        StackPane.setAlignment(panel, Pos.CENTER);
    }

    // ── Title ─────────────────────────────────────────────────────────────

    private Label buildTitle(GameResultDTO data) {
        Label title = new Label(data.winnerName() + " has founded the Banana Republic!");
        title.getStyleClass().add("gr-title");
        title.setWrapText(true);
        title.setMaxWidth(640);
        title.setAlignment(Pos.CENTER);
        return title;
    }

    // ── Total play time ───────────────────────────────────────────────────

    private VBox buildPlayTimeBox(GameResultDTO data) {
        Label caption = new Label("TOTAL PLAY TIME");
        caption.getStyleClass().add("gr-time-caption");

        Label value = new Label(formatDuration(data.totalPlayTimeSeconds()));
        value.getStyleClass().add("gr-time-value");

        VBox box = new VBox(6, caption, value);
        box.setAlignment(Pos.CENTER);
        box.getStyleClass().add("gr-time-box");
        return box;
    }

    // ── Final point breakdown table ───────────────────────────────────────

    private VBox buildBreakdown(GameResultDTO data) {
        Label header = new Label("FINAL POINT BREAKDOWN");
        header.getStyleClass().add("gr-section-title");
        VBox.setMargin(header, new Insets(0, 0, 10, 0));

        GridPane grid = new GridPane();
        grid.getStyleClass().add("gr-grid");
        grid.setHgap(0);
        grid.setVgap(0);

        // Lebar kolom: PLAYER lebar, 4 kolom angka rata, TOTAL menonjol.
        ColumnConstraints playerCol = new ColumnConstraints();
        playerCol.setPercentWidth(28);
        playerCol.setHalignment(HPos.LEFT);
        grid.getColumnConstraints().add(playerCol);
        for (int i = 0; i < COLS.length; i++) {
            ColumnConstraints c = new ColumnConstraints();
            c.setPercentWidth(15);
            c.setHalignment(HPos.CENTER);
            grid.getColumnConstraints().add(c);
        }
        ColumnConstraints totalCol = new ColumnConstraints();
        totalCol.setPercentWidth(12);
        totalCol.setHalignment(HPos.CENTER);
        grid.getColumnConstraints().add(totalCol);

        // Baris header
        grid.add(headerCell("PLAYER", HPos.LEFT), 0, 0);
        for (int i = 0; i < COLS.length; i++) {
            grid.add(headerCell(COLS[i], HPos.CENTER), i + 1, 0);
        }
        grid.add(headerCell("TOTAL", HPos.CENTER), COLS.length + 1, 0);

        // Baris data
        int row = 1;
        for (PlayerResultDTO p : data.results()) {
            addPlayerRow(grid, row, p);
            row++;
        }

        Label note = new Label(
            "Pos Pantau: 1 VP   |   Laboratorium: 2 VP   |   Kartu Spesial: 2 VP   |   Poin Rahasia: 1 VP"
        );
        note.getStyleClass().add("gr-note");
        note.setMaxWidth(Double.MAX_VALUE);
        note.setAlignment(Pos.CENTER_RIGHT);
        VBox.setMargin(note, new Insets(12, 0, 0, 0));

        VBox box = new VBox(0, header, grid, note);
        box.setFillWidth(true);
        return box;
    }

    private void addPlayerRow(GridPane grid, int row, PlayerResultDTO p) {
        boolean winner = p.isWinner();

        // Sel nama: dot warna + nama (+ trophy & "(Winner)" untuk pemenang).
        Circle dot = new Circle(5, Color.web(p.color()));
        Label name = new Label(p.name() + (winner ? "  (Winner)" : ""));
        name.getStyleClass().add(winner ? "gr-player-winner" : "gr-player-name");
        HBox nameCell = new HBox(8);
        nameCell.setAlignment(Pos.CENTER_LEFT);
        if (winner) {
            Label trophy = new Label("🏆"); // 🏆
            trophy.getStyleClass().add("gr-row-trophy");
            nameCell.getChildren().add(trophy);
        }
        nameCell.getChildren().addAll(dot, name);
        styleRowCell(nameCell, winner, row);
        grid.add(nameCell, 0, row);

        int[] counts = {
            p.watchPostCount(), p.labCount(), p.specialCardCount(), p.secretPointCount()
        };
        for (int i = 0; i < counts.length; i++) {
            grid.add(numberCell(String.valueOf(counts[i]), winner, row, false), i + 1, row);
        }
        grid.add(numberCell(String.valueOf(p.totalPoints()), winner, row, true), counts.length + 1, row);
    }

    // ── Cell builders ─────────────────────────────────────────────────────

    private Label headerCell(String text, HPos align) {
        Label l = new Label(text);
        l.getStyleClass().add("gr-col-header");
        l.setMaxWidth(Double.MAX_VALUE);
        l.setAlignment(align == HPos.LEFT ? Pos.CENTER_LEFT : Pos.CENTER);
        l.setPadding(new Insets(10, 10, 10, 10));
        return l;
    }

    private Label numberCell(String text, boolean winner, int row, boolean total) {
        Label l = new Label(text);
        l.getStyleClass().add(total ? (winner ? "gr-total-winner" : "gr-total") : "gr-cell");
        l.setMaxWidth(Double.MAX_VALUE);
        l.setAlignment(Pos.CENTER);
        styleRowCell(l, winner, row);
        return l;
    }

    // Latar baris: pemenang disorot emas; baris lain bergaris-bawah tipis.
    private void styleRowCell(Region cell, boolean winner, int row) {
        cell.getStyleClass().add(winner ? "gr-row-winner" : "gr-row");
        cell.setPadding(new Insets(12, 10, 12, 10));
    }

    // ── Footer buttons ────────────────────────────────────────────────────

    private HBox buildFooter() {
        Label viewBoard = new Label("VIEW FINAL BOARD");
        viewBoard.getStyleClass().add("gr-btn-secondary");
        viewBoard.setOnMouseClicked(e -> SceneManager.getInstance().showGame());

        Label mainMenu = new Label("MAIN MENU");
        mainMenu.getStyleClass().add("gr-btn-primary");
        mainMenu.setOnMouseClicked(e -> SceneManager.getInstance().showMainMenu());

        HBox footer = new HBox(14, viewBoard, mainMenu);
        footer.setAlignment(Pos.CENTER_RIGHT);
        return footer;
    }

    // ── Helpers ───────────────────────────────────────────────────────────

    private String formatDuration(int totalSeconds) {
        int h = totalSeconds / 3600;
        int m = (totalSeconds % 3600) / 60;
        int s = totalSeconds % 60;
        return String.format("%02d:%02d:%02d", h, m, s);
    }

    private void playFadeIn() {
        root.setOpacity(0);
        FadeTransition fade = new FadeTransition(Duration.millis(420), root);
        fade.setFromValue(0);
        fade.setToValue(1.0);
        fade.play();
    }

    private Region spacer(double height) {
        Region r = new Region();
        r.setMinHeight(height);
        r.setPrefHeight(height);
        return r;
    }
}
