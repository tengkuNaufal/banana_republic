package org.banana_republic.gui.board;

import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.image.Image;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.text.TextAlignment;

import org.banana_republic.gui.dto.GameStateDTO;
import org.banana_republic.gui.dto.HarborRenderDTO;
import org.banana_republic.gui.dto.IntersectionRenderDTO;
import org.banana_republic.gui.dto.PathRenderDTO;
import org.banana_republic.gui.dto.TileRenderDTO;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;

// Menggunakan Canvas daripada banyak Node JavaFX
// untuk mengurangi lag saat render board dengan puluhan intersection dan path.
// Semua drawing dilakukan ulang setiap kali redraw() dipanggil.
// Canvas hanya tahu cara menggambar — semua state interaksi dipegang GameController.
public class BoardCanvas extends Canvas {

    private static final double HEX_SIZE = 46.0;
    private static final double CANVAS_W = 560.0;
    private static final double CANVAS_H = 580.0;
    private static final double CENTER_X = CANVAS_W / 2.0;
    private static final double CENTER_Y = CANVAS_H / 2.0 + 10;

    // Fallback warna terrain — dipakai jika gambar tidak tersedia
    private static final Color COLOR_FOREST   = Color.rgb(34,  139, 74);
    private static final Color COLOR_HILL     = Color.rgb(196, 120, 54);
    private static final Color COLOR_FARM     = Color.rgb(224, 195, 60);
    private static final Color COLOR_MOUNTAIN = Color.rgb(140, 140, 155);
    private static final Color COLOR_BANANA   = Color.rgb(255, 220, 50);
    private static final Color COLOR_DESERT   = Color.rgb(210, 190, 140);
    private static final Color COLOR_SEA      = Color.rgb(30,  90,  160);

    private static final Color COLOR_TOKEN_NORMAL = Color.rgb(245, 235, 210);
    // Token 6 dan 8 berwarna merah sesuai spesifikasi
    private static final Color COLOR_TOKEN_HOT   = Color.rgb(220, 60,  50);
    private static final Color COLOR_TOKEN_BG    = Color.rgb(245, 235, 210, 0.92);

    private static final Color COLOR_PATH_EMPTY  = Color.rgb(255, 255, 255, 0.12);
    private static final Color COLOR_INTERSECTION = Color.rgb(255, 255, 255, 0.18);
    private static final Color COLOR_ROBBER       = Color.rgb(80,  30,  120);

    // Highlight — valid placement glow
    private static final Color COLOR_VALID        = Color.rgb(80, 220, 120, 0.55);
    private static final Color COLOR_VALID_HOVER  = Color.rgb(80, 220, 120, 1.0);
    private static final Color COLOR_ROBBER_VALID = Color.rgb(255, 222, 48, 0.28);
    private static final Color COLOR_ROBBER_HOVER = Color.rgb(255, 222, 48, 0.58);

    // Cache gambar terrain — dimuat sekali, fallback null jika tidak ada file
    private final Map<String, Image> terrainImages  = new HashMap<>();
    // Cache gambar bangunan per warna
    private final Map<String, Image> buildingImages = new HashMap<>();
    // Cache gambar pelabuhan per tipe: ANY, WOOD, BRICK, WHEAT, IRON, BANANA
    private final Map<String, Image> harborImages   = new HashMap<>();
    private Image robberImage = null;

    private final HexLayout layout;

    // State render saat ini — diset oleh redraw()
    private GameStateDTO state;
    private BuildMode    buildMode    = BuildMode.NONE;
    private Set<Integer> validIndices = Collections.emptySet();
    private Integer      hoveredIndex = null;

    public BoardCanvas() {
        super(CANVAS_W, CANVAS_H);
        layout = new HexLayout(HEX_SIZE, CENTER_X, CENTER_Y);
        loadImages();
    }

    // Memuat semua gambar dari resources. Tidak crash jika file tidak ada.
    private void loadImages() {
        loadTerrainImage("FOREST",   "/assets/images/terrain_forest.png");
        loadTerrainImage("HILL",     "/assets/images/terrain_hill.png");
        loadTerrainImage("FARM",     "/assets/images/terrain_farm.png");
        loadTerrainImage("MOUNTAIN", "/assets/images/terrain_mountain.png");
        loadTerrainImage("BANANA",   "/assets/images/terrain_banana.png");
        loadTerrainImage("DESERT",   "/assets/images/terrain_desert.png");

        // Bangunan per warna: green, red, blue, yellow
        String[] colors = {"green", "red", "blue", "yellow"};
        for (String c : colors) {
            buildingImages.put("post_"  + c, loadImage("/assets/images/building_watchpost_" + c + ".png"));
            buildingImages.put("lab_"   + c, loadImage("/assets/images/building_lab_"       + c + ".png"));
        }

        robberImage = loadImage("/assets/images/robber.png");

        String[] harborTypes = {"any", "banana", "brick", "iron", "wheat", "wood"};
        for (String t : harborTypes) {
            Image img = loadImage("/assets/images/harbor_" + t + ".png");
            if (img != null) harborImages.put(t.toUpperCase(), img);
        }
    }

    private void loadTerrainImage(String key, String path) {
        Image img = loadImage(path);
        if (img != null) terrainImages.put(key, img);
    }

    // Mengembalikan Image atau null jika resource tidak ditemukan.
    private Image loadImage(String path) {
        try {
            var url = getClass().getResource(path);
            if (url == null) return null;
            return new Image(url.toExternalForm(), false);
        } catch (Exception e) {
            return null;
        }
    }

    // Dipanggil GameController saat tidak ada build mode aktif (normal view).
    public void redraw(GameStateDTO newState) {
        redraw(newState, BuildMode.NONE, Collections.emptySet(), null);
    }

    // Dipanggil GameController setiap kali mode, hover, atau state berubah.
    public void redraw(GameStateDTO newState, BuildMode mode,
                       Set<Integer> validIdx, Integer hoveredIdx) {
        this.state        = newState;
        this.buildMode    = mode;
        this.validIndices = validIdx != null ? validIdx : Collections.emptySet();
        this.hoveredIndex = hoveredIdx;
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

    // ── Sea background ───────────────────────────────────────────────────

    private void drawSeaBackground(GraphicsContext gc) {
        gc.setFill(COLOR_SEA);
        gc.fillRoundRect(0, 0, CANVAS_W, CANVAS_H, 24, 24);
    }

    // ── Tiles ────────────────────────────────────────────────────────────

    private void drawTiles(GraphicsContext gc) {
        var tiles = state.tiles();
        for (int i = 0; i < tiles.size(); i++) drawTile(gc, tiles.get(i), i);
    }

    private void drawTile(GraphicsContext gc, TileRenderDTO tile, int index) {
        double px = tile.px(), py = tile.py();
        double[] xs = layout.hexCornersX(px, py);
        double[] ys = layout.hexCornersY(px, py);

        Image img = terrainImages.get(tile.terrain());
        if (img != null) {
            // Clip ke hex lalu gambar texture
            gc.save();
            gc.beginPath();
            gc.moveTo(xs[0], ys[0]);
            for (int i = 1; i < 6; i++) gc.lineTo(xs[i], ys[i]);
            gc.closePath();
            gc.clip();

            // Hitung bounding box hex untuk fit gambar
            double minX = xs[0], maxX = xs[0], minY = ys[0], maxY = ys[0];
            for (int i = 1; i < 6; i++) {
                if (xs[i] < minX) minX = xs[i];
                if (xs[i] > maxX) maxX = xs[i];
                if (ys[i] < minY) minY = ys[i];
                if (ys[i] > maxY) maxY = ys[i];
            }
            gc.drawImage(img, minX, minY, maxX - minX, maxY - minY);
            gc.restore();
        } else {
            // Fallback: warna solid
            gc.setFill(terrainColor(tile.terrain()));
            gc.fillPolygon(xs, ys, 6);
        }

        // Border hex
        gc.setStroke(Color.rgb(0, 0, 0, 0.30));
        gc.setLineWidth(1.2);
        gc.strokePolygon(xs, ys, 6);

        drawRobberMoveHighlight(gc, index, xs, ys);
        if (tile.token() > 0 && !tile.hasRobber() && !"DESERT".equals(tile.terrain())) {
            drawToken(gc, px, py, tile.token());
        }
        if (tile.hasRobber()) drawRobber(gc, px, py);
    }

    private void drawRobberMoveHighlight(GraphicsContext gc, int tileIndex, double[] xs, double[] ys) {
        if (buildMode != BuildMode.ROBBER || !validIndices.contains(tileIndex)) {
            return;
        }

        boolean hovered = hoveredIndex != null && hoveredIndex == tileIndex;
        gc.setFill(hovered ? COLOR_ROBBER_HOVER : COLOR_ROBBER_VALID);
        gc.fillPolygon(xs, ys, 6);
        gc.setStroke(hovered ? Color.WHITE : Color.rgb(255, 222, 48, 0.85));
        gc.setLineWidth(hovered ? 3.0 : 2.0);
        gc.strokePolygon(xs, ys, 6);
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
        drawProbabilityDots(gc, px, py + 11, token, isHot);
    }

    private void drawProbabilityDots(GraphicsContext gc, double cx, double cy,
                                     int token, boolean isHot) {
        int dots = probabilityDots(token);
        double dotR = 1.8, spacing = 5.0;
        double startX = cx - (dots - 1) * spacing / 2.0;
        gc.setFill(isHot ? COLOR_TOKEN_HOT : Color.rgb(80, 60, 30));
        for (int i = 0; i < dots; i++)
            gc.fillOval(startX + i * spacing - dotR, cy - dotR, dotR * 2, dotR * 2);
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
        if (robberImage != null) {
            double size = 28;
            gc.drawImage(robberImage, px - size / 2, py - size / 2, size, size);
        } else {
            // Fallback: bentuk ungu dengan label "R"
            double r = 14;
            gc.setFill(COLOR_ROBBER);
            gc.fillOval(px - r, py - r * 1.4, r * 2, r * 2.4);
            gc.setFill(Color.rgb(220, 200, 255));
            gc.setFont(Font.font("Exo2", FontWeight.BOLD, 13));
            gc.setTextAlign(TextAlignment.CENTER);
            gc.fillText("R", px, py + 5);
        }
    }

    // ── Paths ────────────────────────────────────────────────────────────

    private void drawPaths(GraphicsContext gc) {
        for (PathRenderDTO path : state.paths()) drawPath(gc, path);
    }

    private void drawPath(GraphicsContext gc, PathRenderDTO path) {
        boolean inBuildMode = buildMode == BuildMode.PIPE;
        boolean isValid     = inBuildMode && validIndices.contains(path.index());
        boolean isHovered   = isValid && hoveredIndex != null && hoveredIndex == path.index();

        if (path.ownerColor() != null) {
            // Pipa milik pemain — tebal dan berwarna
            gc.setStroke(Color.web(path.ownerColor()));
            gc.setLineWidth(5.0);
            gc.setLineDashes(0);
        } else if (isHovered) {
            gc.setStroke(COLOR_VALID_HOVER);
            gc.setLineWidth(5.0);
            gc.setLineDashes(0);
        } else if (isValid) {
            gc.setStroke(COLOR_VALID);
            gc.setLineWidth(4.0);
            gc.setLineDashes(0);
        } else {
            double alpha = inBuildMode ? 0.06 : 0.12;
            gc.setStroke(Color.rgb(255, 255, 255, alpha));
            gc.setLineWidth(2.0);
            gc.setLineDashes(4, 4);
        }
        gc.strokeLine(path.x1(), path.y1(), path.x2(), path.y2());
        gc.setLineDashes(0);
    }

    // ── Intersections ────────────────────────────────────────────────────

    private void drawIntersections(GraphicsContext gc) {
        for (IntersectionRenderDTO inter : state.intersections()) drawIntersection(gc, inter);
    }

    private void drawIntersection(GraphicsContext gc, IntersectionRenderDTO inter) {
        double px = inter.px(), py = inter.py();
        boolean inBuildMode = buildMode == BuildMode.WATCHPOST || buildMode == BuildMode.LAB;
        boolean isValid     = inBuildMode && validIndices.contains(inter.index());
        boolean isHovered   = isValid && hoveredIndex != null && hoveredIndex == inter.index();

        if (inter.buildingType() != null) {
            drawBuilding(gc, inter);
            return;
        }

        if (isHovered) {
            gc.setFill(COLOR_VALID_HOVER);
            gc.fillOval(px - 8, py - 8, 16, 16);
            gc.setStroke(Color.WHITE);
            gc.setLineWidth(1.5);
            gc.strokeOval(px - 8, py - 8, 16, 16);
        } else if (isValid) {
            gc.setFill(Color.TRANSPARENT);
            gc.setStroke(COLOR_VALID);
            gc.setLineWidth(2.0);
            gc.strokeOval(px - 6, py - 6, 12, 12);
            gc.setFill(Color.rgb(80, 220, 120, 0.25));
            gc.fillOval(px - 6, py - 6, 12, 12);
        } else {
            double alpha = inBuildMode ? 0.08 : 0.18;
            gc.setFill(Color.rgb(255, 255, 255, alpha));
            gc.fillOval(px - 4, py - 4, 8, 8);
        }
    }

    private void drawBuilding(GraphicsContext gc, IntersectionRenderDTO inter) {
        double px = inter.px(), py = inter.py();
        boolean isLab = "LABORATORIUM".equals(inter.buildingType());
        double size = isLab ? 24 : 20;

        // Tentukan kunci warna untuk lookup gambar
        String colorKey = colorNameFromHex(inter.ownerColor());
        String imgKey   = (isLab ? "lab_" : "post_") + colorKey;
        Image img = buildingImages.get(imgKey);

        if (img != null) {
            gc.drawImage(img, px - size / 2, py - size / 2, size, size);
        } else {
            // Fallback: bentuk berwarna
            Color ownerCol = Color.web(inter.ownerColor());
            gc.setFill(ownerCol);
            double r = isLab ? 11 : 8;
            if (isLab) {
                gc.fillRect(px - r, py - r, r * 2, r * 2);
                gc.setStroke(Color.WHITE);
                gc.setLineWidth(1.5);
                gc.strokeRect(px - r, py - r, r * 2, r * 2);
            } else {
                gc.fillOval(px - r, py - r, r * 2, r * 2);
                gc.setStroke(Color.WHITE);
                gc.setLineWidth(1.5);
                gc.strokeOval(px - r, py - r, r * 2, r * 2);
            }
        }
    }

    // Memetakan warna hex ke nama file gambar bangunan.
    // Diperluas sesuai warna pemain yang dipakai di game.
    // Maps ownerColor hex (assigned by LobbyController.COLOR_HEX) to building image filename suffix.
    // Must stay in sync with LobbyController.COLOR_HEX = {"#E84C2A","#2A7FE8","#E8C42A","#2AE87F"}.
    private String colorNameFromHex(String hexColor) {
        if (hexColor == null) return "green";
        return switch (hexColor.toLowerCase()) {
            case "#e84c2a" -> "red";
            case "#2a7fe8" -> "blue";
            case "#e8c42a" -> "yellow";
            case "#2ae87f" -> "green";
            default        -> "green";
        };
    }

    // ── Harbors ──────────────────────────────────────────────────────────

    private void drawHarbors(GraphicsContext gc) {
        for (HarborRenderDTO harbor : state.harbors()) drawHarbor(gc, harbor);
    }

    private void drawHarbor(GraphicsContext gc, HarborRenderDTO harbor) {
        double size = 32;
        double half = size / 2.0;
        double px   = clamp(harbor.px(), half + 8, CANVAS_W - half - 8);
        double py   = clamp(harbor.py(), half + 14, CANVAS_H - half - 18);

        drawHarborConnections(gc, harbor, px, py);

        // Derive image key and display rate from HarborType enum name.
        // e.g. "WOOD_2_1" → key="WOOD", rate="2:1"
        //      "GENERIC_3_1" → key="ANY", rate="3:1"
        String label    = harbor.label();          // e.g. "WOOD_2_1"
        String imgKey   = harborImageKey(label);
        String rateText = label.contains("3_1") ? "3:1" : "2:1";

        Image img = harborImages.get(imgKey);
        if (img != null) {
            gc.drawImage(img, px - half, py - half - 6, size, size);
        } else {
            // Fallback: plain dark circle
            gc.setFill(Color.rgb(15, 40, 80, 0.85));
            gc.fillOval(px - half, py - half - 6, size, size);
        }

        // Rate pill centered just below the icon
        double pillW = rateText.length() * 6.0 + 8;
        double pillH = 14;
        double pillX = px - pillW / 2.0;
        double pillY = py + half - 6;

        gc.setFill(Color.rgb(8, 20, 42, 0.88));
        gc.fillRoundRect(pillX, pillY, pillW, pillH, 5, 5);

        gc.setFill(Color.rgb(220, 200, 100));
        gc.setFont(Font.font("Exo2", FontWeight.BOLD, 9));
        gc.setTextAlign(TextAlignment.CENTER);
        gc.fillText(rateText, px, pillY + pillH - 3);
    }

    // Maps HarborType enum name → harbor image cache key.
    private void drawHarborConnections(GraphicsContext gc, HarborRenderDTO harbor, double harborX, double harborY) {
        if (harbor.accessPoints() == null || harbor.accessPoints().isEmpty()) return;

        gc.save();
        gc.setStroke(Color.rgb(245, 225, 150, 0.9));
        gc.setLineWidth(2.0);
        gc.setLineDashes(7, 5);
        for (double[] access : harbor.accessPoints()) {
            if (access == null || access.length < 2) continue;
            gc.strokeLine(harborX, harborY, access[0], access[1]);
        }
        gc.setLineDashes(0);

        for (double[] access : harbor.accessPoints()) {
            if (access == null || access.length < 2) continue;
            gc.setFill(Color.rgb(245, 225, 150, 0.85));
            gc.fillOval(access[0] - 5, access[1] - 5, 10, 10);
            gc.setStroke(Color.rgb(8, 20, 42, 0.9));
            gc.setLineWidth(1.5);
            gc.strokeOval(access[0] - 5, access[1] - 5, 10, 10);
        }
        gc.restore();
    }

    private String harborImageKey(String enumName) {
        if (enumName == null) return "ANY";
        return switch (enumName) {
            case "WOOD_2_1"    -> "WOOD";
            case "BRICK_2_1"   -> "BRICK";
            case "WHEAT_2_1"   -> "WHEAT";
            case "ORE_2_1"     -> "IRON";
            case "BANANA_2_1"  -> "BANANA";
            default            -> "ANY";   // GENERIC_3_1
        };
    }

    // ── Helpers ───────────────────────────────────────────────────────────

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

    public static double canvasWidth()  { return CANVAS_W; }
    public static double canvasHeight() { return CANVAS_H; }
    public HexLayout getLayout()        { return layout; }

    private double clamp(double value, double min, double max) {
        return Math.max(min, Math.min(max, value));
    }
}
