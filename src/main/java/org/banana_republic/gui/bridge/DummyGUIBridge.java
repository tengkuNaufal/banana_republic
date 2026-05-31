package org.banana_republic.gui.bridge;

import org.banana_republic.gui.board.HexLayout;
import org.banana_republic.gui.dto.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

// Implementasi dummy GUIBridge — mengembalikan fake data.
// Digunakan selama pengembangan GUI sebelum backend siap.
// getGameState() membangun board dari data yang sama dengan StandardMapGenerator
// agar layout yang dirender sesuai dengan state backend sesungguhnya.
public class DummyGUIBridge implements GUIBridge {

    private static final String[] COLORS = {
        "#E84C2A", "#2A7FE8", "#E8C42A", "#2AE87F"
    };

    // HexLayout dengan parameter sama seperti yang dipakai BoardCanvas
    private static final HexLayout LAYOUT = new HexLayout(46.0, 280.0, 300.0);

    @Override
    public LobbyStateDTO getLobbyState() {
        return new LobbyStateDTO(
            List.of(
                new PlayerSlotDTO(0, "El Presidente", COLORS[0], false, true),
                new PlayerSlotDTO(1, "",              COLORS[1], false, false),
                new PlayerSlotDTO(2, "",              COLORS[2], false, false),
                new PlayerSlotDTO(3, "",              COLORS[3], false, false)
            ),
            false, null, false, null
        );
    }

    @Override
    public void startGame(LobbyConfigDTO config) {
        System.out.println("[DummyGUIBridge] startGame called with "
            + config.players().size() + " players");
    }

    @Override
    public GameStateDTO getGameState() {
        List<TileRenderDTO>         tiles         = buildTiles();
        List<IntersectionRenderDTO> intersections = buildDummyIntersections(tiles);
        List<PathRenderDTO>         paths         = buildDummyPaths(tiles);
        List<HarborRenderDTO>       harbors       = buildHarbors();
        List<PlayerSummaryDTO>      players       = buildDummyPlayers();
        ActivePlayerDTO             active        = buildDummyActivePlayer();
        List<String>                logbook       = buildDummyLogbook();

        return new GameStateDTO(tiles, intersections, paths, harbors, players, active, logbook);
    }

    // ── Valid placement sets — indeks dummy untuk testing highlight ──────

    @Override
    public Set<Integer> getValidPipePaths() {
        return Set.of(0, 5, 10, 20, 30, 40, 50, 60, 70);
    }

    @Override
    public Set<Integer> getValidWatchPostIntersections() {
        return Set.of(0, 5, 10, 15, 20, 25, 30);
    }

    @Override
    public Set<Integer> getValidLabIntersections() {
        return Set.of(35, 40, 45);
    }

    @Override
    public void buildPipe(int pathIndex) {
        System.out.println("[DummyGUIBridge] buildPipe at path " + pathIndex);
    }

    @Override
    public void buildWatchPost(int intersectionIndex) {
        System.out.println("[DummyGUIBridge] buildWatchPost at intersection " + intersectionIndex);
    }

    @Override
    public void buildLab(int intersectionIndex) {
        System.out.println("[DummyGUIBridge] buildLab at intersection " + intersectionIndex);
    }

    // ── Tiles — identik dengan StandardMapGenerator ─────────────────────

    private List<TileRenderDTO> buildTiles() {
        // Data: {coordX, coordY, terrain, token, hasRobber}
        int[][] raw = {
            { 0, -2, 0,  6,  0}, // FARM
            { 1, -2, 3,  3,  0}, // MOUNTAIN
            { 2, -2, 1, 11,  0}, // FOREST
            {-1, -1, 1, 10,  0}, // FOREST
            { 0, -1, 2,  9,  0}, // HILL
            { 1, -1, 1,  4,  0}, // FOREST
            { 2, -1, 4,  5,  0}, // BANANA
            {-2,  0, 1, 12,  0}, // FOREST
            {-1,  0, 2, 11,  0}, // HILL
            { 0,  0, 5,  7,  1}, // DESERT (robber here)
            { 1,  0, 0,  4,  0}, // FARM
            { 2,  0, 3,  8,  0}, // MOUNTAIN
            {-2,  1, 3,  3,  0}, // MOUNTAIN
            {-1,  1, 4,  8,  0}, // BANANA
            { 0,  1, 0, 10,  0}, // FARM
            { 1,  1, 1,  9,  0}, // FOREST
            {-2,  2, 1,  5,  0}, // FOREST
            {-1,  2, 2,  2,  0}, // HILL
            { 0,  2, 1,  6,  0}, // FOREST
        };
        String[] terrains = {"FARM","FOREST","HILL","MOUNTAIN","BANANA","DESERT"};

        List<TileRenderDTO> tiles = new ArrayList<>();
        for (int[] t : raw) {
            int x = t[0], y = t[1];
            double[] pxy = LAYOUT.tileCenter(x, y);
            tiles.add(new TileRenderDTO(x, y, terrains[t[2]], t[3], t[4] == 1, pxy[0], pxy[1]));
        }
        return tiles;
    }

    // ── Harbors — posisi label diambil langsung dari koordinat sea-hex ───
    // Sea-hex coordinates dari StandardMapGenerator (HarborConfig pertama
    // setiap HarborConfig adalah hex laut fiktif di luar pulau).
    // Dengan tileCenter(seaX, seaY) label selalu jatuh di laut, tidak di atas terrain.

    private List<HarborRenderDTO> buildHarbors() {
        // {seaHexX, seaHexY, label}
        Object[][] raw = {
            { 0, -3, "3:1"    },   // laut di atas (0,-2)
            { 2, -3, "2:1 🌾" },   // laut di atas-kanan (1,-2)
            { 3, -2, "2:1 🧱" },   // laut di kanan (2,-1)
            { 3,  0, "3:1"    },   // laut di kanan (2,0)
            { 1,  2, "2:1 🪵" },   // laut di bawah-kanan (1,1)
            {-1,  3, "3:1"    },   // laut di bawah (-1,2)
            {-3,  3, "3:1"    },   // laut di bawah-kiri (-2,2)
            {-3,  1, "2:1 ⛏"  },  // laut di kiri (-2,1)
            {-2, -1, "2:1 🍌" },   // laut di kiri-atas (-1,-1)
        };

        List<HarborRenderDTO> harbors = new ArrayList<>();
        for (Object[] h : raw) {
            int sx = (int) h[0], sy = (int) h[1];
            String label = (String) h[2];
            double[] pos = LAYOUT.tileCenter(sx, sy);
            harbors.add(new HarborRenderDTO(label, pos[0], pos[1]));
        }
        return harbors;
    }

    // ── Dummy intersections (kosong, hanya posisi untuk visual hint) ─────

    private List<IntersectionRenderDTO> buildDummyIntersections(List<TileRenderDTO> tiles) {
        // Hitung posisi corner unik dari semua tile
        List<double[]> unique = new ArrayList<>();
        for (TileRenderDTO tile : tiles) {
            double[][] corners = LAYOUT.hexCorners(tile.px(), tile.py());
            for (double[] corner : corners) {
                if (isNewPoint(unique, corner[0], corner[1])) {
                    unique.add(corner);
                }
            }
        }

        List<IntersectionRenderDTO> result = new ArrayList<>();
        for (int i = 0; i < unique.size(); i++) {
            result.add(new IntersectionRenderDTO(i, unique.get(i)[0], unique.get(i)[1], null, null));
        }
        return result;
    }

    // ── Dummy paths (kosong, hanya garis antar corner) ──────────────────

    private List<PathRenderDTO> buildDummyPaths(List<TileRenderDTO> tiles) {
        List<double[][]> edges = new ArrayList<>();
        for (TileRenderDTO tile : tiles) {
            double[][] corners = LAYOUT.hexCorners(tile.px(), tile.py());
            for (int i = 0; i < 6; i++) {
                double[] a = corners[i];
                double[] b = corners[(i + 1) % 6];
                if (isNewEdge(edges, a, b)) {
                    edges.add(new double[][]{a, b});
                }
            }
        }

        List<PathRenderDTO> result = new ArrayList<>();
        for (int i = 0; i < edges.size(); i++) {
            double[] a = edges.get(i)[0];
            double[] b = edges.get(i)[1];
            result.add(new PathRenderDTO(i, a[0], a[1], b[0], b[1], null));
        }
        return result;
    }

    private boolean isNewPoint(List<double[]> pts, double x, double y) {
        for (double[] p : pts) {
            if (Math.abs(p[0] - x) < 1.0 && Math.abs(p[1] - y) < 1.0) return false;
        }
        return true;
    }

    private boolean isNewEdge(List<double[][]> edges, double[] a, double[] b) {
        for (double[][] e : edges) {
            boolean ab = close(e[0], a) && close(e[1], b);
            boolean ba = close(e[0], b) && close(e[1], a);
            if (ab || ba) return false;
        }
        return true;
    }

    private boolean close(double[] p, double[] q) {
        return Math.abs(p[0] - q[0]) < 1.0 && Math.abs(p[1] - q[1]) < 1.0;
    }

    // ── Dummy players ────────────────────────────────────────────────────

    private List<PlayerSummaryDTO> buildDummyPlayers() {
        return List.of(
            new PlayerSummaryDTO("Kebin",   "#E84C2A", 2, 2, 0, 2, 0, 7, 2, true),
            new PlayerSummaryDTO("Stewart", "#2A7FE8", 2, 2, 0, 2, 0, 4, 1, false),
            new PlayerSummaryDTO("Gro",     "#E8C42A", 2, 2, 0, 2, 0, 9, 3, false)
        );
    }

    private ActivePlayerDTO buildDummyActivePlayer() {
        return new ActivePlayerDTO(
            "Kebin", "#E84C2A",
            Map.of("WOOD", 4, "BRICK", 0, "WHEAT", 1, "IRON", 0, "BANANA", 2),
            2, 90
        );
    }

    private List<String> buildDummyLogbook() {
        return List.of(
            "Gro rolled an 8.",
            "Kebin received 2 Bananas and 1 Wood.",
            "Stewart traded 3 Bricks for 1 Ore at Gro's Trade Terminal.",
            "You built a Transport Pipe on the coast.",
            "Toto used a Guardian Card! The Purple Nimon moved."
        );
    }
}