package org.banana_republic.gui.board;

import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.text.TextAlignment;
import javafx.scene.text.FontPosture;

import org.banana_republic.gui.dto.GameStateDTO;
import org.banana_republic.gui.dto.HarborRenderDTO;
import org.banana_republic.gui.dto.IntersectionRenderDTO;
import org.banana_republic.gui.dto.PathRenderDTO;
import org.banana_republic.gui.dto.TileRenderDTO;

// Menggunakan Canvas daripada banyak Node JavaFX
// untuk mengurangi lag saat render board dengan puluhan intersection dan path.
// Semua drawing dilakukan ulang setiap kali redraw() dipanggil.
public class BoardCanvas extends Canvas {

    private static final double HEX_SIZE    = 46.0;
    private static final double CANVAS_W    = 560.0;
    private static final double CANVAS_H    = 580.0;
    private static final double CENTER_X    = CANVAS_W / 2.0;
    private static final double CENTER_Y    = CANVAS_H / 2.0 + 10;

    // Warna terrain — sesuaikan dengan palet visual game
    private static final Color COLOR_FOREST  = Color.rgb(34,  139, 74);
    private static final Color COLOR_HILL    = Color.rgb(196, 120, 54);
    private static final Color COLOR_FARM    = Color.rgb(224, 195, 60);
    private static final Color COLOR_MOUNTAIN= Color.rgb(140, 140, 155);
    private static final Color COLOR_BANANA  = Color.rgb(255, 220, 50);
    private static final Color COLOR_DESERT  = Color.rgb(210, 190, 140);
    private static final Color COLOR_SEA     = Color.rgb(30,  90,  160);

    private static final Color COLOR_TOKEN_NORMAL = Color.rgb(245, 235, 210);
    // Token 6 dan 8 berwarna merah sesuai spesifikasi
    private static final Color COLOR_TOKEN_HOT    = Color.rgb(220, 60,  50);
    private static final Color COLOR_TOKEN_BG     = Color.rgb(245, 235, 210, 0.92);

    private static final Color COLOR_PATH_EMPTY   = Color.rgb(255, 255, 255, 0.12);
    private static final Color COLOR_INTERSECTION  = Color.rgb(255, 255, 255, 0.18);
    private static final Color COLOR_ROBBER        = Color.rgb(80,  30,  120);

    private final HexLayout layout;
    private GameStateDTO state;

    public BoardCanvas() {
        super(CANVAS_W, CANVAS_H);
        layout = new HexLayout(HEX_SIZE, CENTER_X, CENTER_Y);
    }

    // Dipanggil oleh GameController setiap kali state berubah.
    public void redraw(GameStateDTO newState) {
        this.state = newState;
        render();
    }

    private void render() {
        GraphicsContext gc = getGraphicsContext2D();
        gc.clearRect(0, 0, CANVAS_W, CANVAS_H);

        if (state == null) return;

        drawSeaBackground(gc);
        drawTiles(gc);
        drawPaths(gc);
        drawIntersections(gc);
        drawHarbors(gc);
    }

    // ── Sea background ──────────────────────────────────────────────────

    private void drawSeaBackground(GraphicsContext gc) {
        gc.setFill(COLOR_SEA);
        gc.fillRoundRect(0, 0, CANVAS_W, CANVAS_H, 24, 24);
    }

    // ── Tiles ───────────────────────────────────────────────────────────

    private void drawTiles(GraphicsContext gc) {
        for (TileRenderDTO tile : state.tiles()) {
            drawTile(gc, tile);
        }
    }

    private void drawTile(GraphicsContext gc, TileRenderDTO tile) {
        double px = tile.px();
        double py = tile.py();
        double[] xs = layout.hexCornersX(px, py);
        double[] ys = layout.hexCornersY(px, py);

        // Fill terrain
        gc.setFill(terrainColor(tile.terrain()));
        gc.fillPolygon(xs, ys, 6);

        // Outline
        gc.setStroke(Color.rgb(0, 0, 0, 0.25));
        gc.setLineWidth(1.2);
        gc.strokePolygon(xs, ys, 6);

        // Token angka
        if (tile.token() > 0 && !tile.hasRobber()) {
            drawToken(gc, px, py, tile.token());
        }

        // Robber
        if (tile.hasRobber()) {
            drawRobber(gc, px, py);
        }

        // Label terrain kecil di pojok atas hex (untuk debugging / readability)
        drawTerrainIcon(gc, px, py, tile.terrain());
    }

    private void drawToken(GraphicsContext gc, double px, double py, int token) {
        double r = 16;
        gc.setFill(COLOR_TOKEN_BG);
        gc.fillOval(px - r, py - r, r * 2, r * 2);
        gc.setStroke(Color.rgb(160, 130, 80, 0.5));
        gc.setLineWidth(1.0);
        gc.strokeOval(px - r, py - r, r * 2, r * 2);

        boolean isHot = (token == 6 || token == 8);
        gc.setFill(isHot ? COLOR_TOKEN_HOT : Color.rgb(50, 35, 15));
        gc.setFont(Font.font("Exo2", FontWeight.BOLD, isHot ? 15 : 14));
        gc.setTextAlign(TextAlignment.CENTER);
        gc.fillText(String.valueOf(token), px, py + 5);

        // Titik probabilitas di bawah angka (seperti Catan asli)
        drawProbabilityDots(gc, px, py + 11, token, isHot);
    }

    private void drawProbabilityDots(GraphicsContext gc, double cx, double cy, int token, boolean isHot) {
        int dots = probabilityDots(token);
        double dotR = 1.8;
        double spacing = 5.0;
        double startX = cx - (dots - 1) * spacing / 2.0;
        gc.setFill(isHot ? COLOR_TOKEN_HOT : Color.rgb(80, 60, 30));
        for (int i = 0; i < dots; i++) {
            gc.fillOval(startX + i * spacing - dotR, cy - dotR, dotR * 2, dotR * 2);
        }
    }

    private int probabilityDots(int token) {
        return switch (token) {
            case 2, 12 -> 1;
            case 3, 11 -> 2;
            case 4, 10 -> 3;
            case 5, 9  -> 4;
            case 6, 8  -> 5;
            default    -> 0;
        };
    }

    private void drawRobber(GraphicsContext gc, double px, double py) {
        double r = 14;
        gc.setFill(COLOR_ROBBER);
        gc.fillOval(px - r, py - r * 1.4, r * 2, r * 2.4);
        gc.setFill(Color.rgb(220, 200, 255));
        gc.setFont(Font.font("System", FontWeight.BOLD, 16));
        gc.setTextAlign(TextAlignment.CENTER);
        gc.fillText("👾", px, py + 6);
    }

    private void drawTerrainIcon(GraphicsContext gc, double px, double py, String terrain) {
        String icon = switch (terrain) {
            case "FOREST"   -> "🪵";
            case "HILL"     -> "🧱";
            case "FARM"     -> "🌾";
            case "MOUNTAIN" -> "⛏";
            case "BANANA"   -> "🍌";
            case "DESERT"   -> "";
            default         -> "";
        };
        if (icon.isEmpty()) return;
        gc.setFont(Font.font("System", 13));
        gc.setTextAlign(TextAlignment.CENTER);
        // Posisikan ikon sedikit di atas center agar tidak menabrak token
        gc.fillText(icon, px, py - HEX_SIZE * 0.52);
    }

    // ── Paths ───────────────────────────────────────────────────────────

    private void drawPaths(GraphicsContext gc) {
        for (PathRenderDTO path : state.paths()) {
            drawPath(gc, path);
        }
    }

    private void drawPath(GraphicsContext gc, PathRenderDTO path) {
        if (path.ownerColor() != null) {
            // Pipa milik pemain — tebal dan berwarna
            gc.setStroke(Color.web(path.ownerColor()));
            gc.setLineWidth(5.0);
        } else {
            // Path kosong — samar sebagai hit area visual
            gc.setStroke(COLOR_PATH_EMPTY);
            gc.setLineWidth(2.0);
        }
        gc.setLineDashes(path.ownerColor() != null ? 0 : 4, 4);
        gc.strokeLine(path.x1(), path.y1(), path.x2(), path.y2());
        gc.setLineDashes(0);
    }

    // ── Intersections ───────────────────────────────────────────────────

    private void drawIntersections(GraphicsContext gc) {
        for (IntersectionRenderDTO inter : state.intersections()) {
            drawIntersection(gc, inter);
        }
    }

    private void drawIntersection(GraphicsContext gc, IntersectionRenderDTO inter) {
        double px = inter.px();
        double py = inter.py();

        if (inter.buildingType() == null) {
            // Intersection kosong — lingkaran kecil sebagai visual hint
            gc.setFill(COLOR_INTERSECTION);
            gc.fillOval(px - 4, py - 4, 8, 8);
            return;
        }

        // Ada bangunan
        Color ownerCol = Color.web(inter.ownerColor());
        boolean isLab = "LABORATORIUM".equals(inter.buildingType());
        double r = isLab ? 11 : 8;

        gc.setFill(ownerCol);
        if (isLab) {
            // Lab digambar sebagai persegi (upgrade dari pos pantau)
            gc.fillRect(px - r, py - r, r * 2, r * 2);
            gc.setStroke(Color.WHITE);
            gc.setLineWidth(1.5);
            gc.strokeRect(px - r, py - r, r * 2, r * 2);
        } else {
            // Pos pantau digambar sebagai lingkaran
            gc.fillOval(px - r, py - r, r * 2, r * 2);
            gc.setStroke(Color.WHITE);
            gc.setLineWidth(1.5);
            gc.strokeOval(px - r, py - r, r * 2, r * 2);
        }
    }

    // ── Harbors ─────────────────────────────────────────────────────────

    private void drawHarbors(GraphicsContext gc) {
        for (HarborRenderDTO harbor : state.harbors()) {
            drawHarborLabel(gc, harbor);
        }
    }

    private void drawHarborLabel(GraphicsContext gc, HarborRenderDTO harbor) {
        double px = harbor.px();
        double py = harbor.py();
        String label = harbor.label();

        // Latar kecil agar label terbaca di atas lautan
        double tw = label.length() * 6.5 + 10;
        double th = 18;
        gc.setFill(Color.rgb(15, 40, 80, 0.82));
        gc.fillRoundRect(px - tw / 2, py - th / 2, tw, th, 6, 6);

        gc.setFill(Color.rgb(220, 200, 100));
        gc.setFont(Font.font("Exo2", FontWeight.BOLD, 10));
        gc.setTextAlign(TextAlignment.CENTER);
        gc.fillText(label, px, py + 4);
    }

    // ── Helpers ──────────────────────────────────────────────────────────

    private Color terrainColor(String terrain) {
        return switch (terrain) {
            case "FOREST"   -> COLOR_FOREST;
            case "HILL"     -> COLOR_HILL;
            case "FARM"     -> COLOR_FARM;
            case "MOUNTAIN" -> COLOR_MOUNTAIN;
            case "BANANA"   -> COLOR_BANANA;
            case "DESERT"   -> COLOR_DESERT;
            default         -> Color.GRAY;
        };
    }

    // Ukuran Canvas untuk dipakai GameController saat positioning
    public static double canvasWidth()  { return CANVAS_W; }
    public static double canvasHeight() { return CANVAS_H; }

    // Layout diekspos agar overlay hit nodes bisa ditempatkan di koordinat sama
    public HexLayout getLayout() { return layout; }
}