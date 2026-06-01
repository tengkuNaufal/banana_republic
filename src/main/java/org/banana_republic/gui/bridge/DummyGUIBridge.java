package org.banana_republic.gui.bridge;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.Stack;

import org.banana_republic.board.map.StandardMapGenerator;
import org.banana_republic.card.CardDeck;
import org.banana_republic.card.ExperimentCard;
import org.banana_republic.core.GameEngine;
import org.banana_republic.core.GameStorage;
import org.banana_republic.core.external.GameLoader;
import org.banana_republic.core.external.PluginLoader;
import org.banana_republic.core.external.SaveManager;
import org.banana_republic.gui.board.HexLayout;
import org.banana_republic.gui.dto.ActivePlayerDTO;
import org.banana_republic.gui.dto.GameResultDTO;
import org.banana_republic.gui.dto.GameStateDTO;
import org.banana_republic.gui.dto.HarborRenderDTO;
import org.banana_republic.gui.dto.IntersectionRenderDTO;
import org.banana_republic.gui.dto.LobbyConfigDTO;
import org.banana_republic.gui.dto.LobbyStateDTO;
import org.banana_republic.gui.dto.PathRenderDTO;
import org.banana_republic.gui.dto.PlayerResultDTO;
import org.banana_republic.gui.dto.PlayerSlotDTO;
import org.banana_republic.gui.dto.PlayerSummaryDTO;
import org.banana_republic.gui.dto.PluginStatusDTO;
import org.banana_republic.gui.dto.SecretCardDTO;
import org.banana_republic.gui.dto.TileRenderDTO;
import org.banana_republic.gui.dto.TurnTransitionDTO;
import org.banana_republic.gui.dto.VictoryDeclarationDTO;
import org.banana_republic.player.Player;
import org.banana_republic.player.PlayerState;
import org.banana_republic.resource.BankStorage;

// Implementasi dummy GUIBridge — mengembalikan fake data.
// Digunakan selama pengembangan GUI sebelum backend siap.
// Menyimulasikan siklus fase sederhana
public class DummyGUIBridge implements GUIBridge {

    private static final String[] COLORS = {
        "#E84C2A", "#2A7FE8", "#E8C42A", "#2AE87F"
    };

    private static final HexLayout LAYOUT = new HexLayout(46.0, 280.0, 300.0);

    private String phase = "ROLL_DICE";
    private long timerStartMillis = -1;
    private static final int TIMER_DURATION_SEC = 90;

    // Untuk simulasi TurnTransition
    private int    turnNumber         = 1;
    private String previousPlayerName = "Gro";
    private int    nextPlayerIndex    = 0;

    private static final String[] DUMMY_NAMES  = {"Kebin", "Stewart", "Gro"};
    private static final String[] DUMMY_COLORS = {"#E84C2A", "#2A7FE8", "#E8C42A"};
    private final List<PluginStatusDTO> loadedPlugins = new ArrayList<>();
    private GameEngine settingsEngine = createSettingsEngine();
    private final SaveManager saveManager = new SaveManager();
    private final GameLoader gameLoader = new GameLoader();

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
        System.out.println("[DummyGUIBridge] startGame: " + config.players().size() + " players");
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

    @Override
    public String getTurnPhase() {
        return phase;
    }

    @Override
    public int getRemainingTimerSeconds() {
        if (timerStartMillis < 0) return TIMER_DURATION_SEC;
        long elapsedSec = (System.currentTimeMillis() - timerStartMillis) / 1000;
        return (int) Math.max(0, TIMER_DURATION_SEC - elapsedSec);
    }

    @Override
    public int rollDice(int d1, int d2) {
        System.out.println("[DummyGUIBridge] rollDice manual: " + d1 + "+" + d2);
        phase = "TRADE_BUILD";
        timerStartMillis = System.currentTimeMillis();
        return d1 + d2;
    }

    @Override
    public int rollDice() {
        int d1 = 1 + (int)(Math.random() * 6);
        int d2 = 1 + (int)(Math.random() * 6);
        return rollDice(d1, d2);
    }

    @Override
    public void endTurn() {
        System.out.println("[DummyGUIBridge] endTurn");
        previousPlayerName = DUMMY_NAMES[nextPlayerIndex % DUMMY_NAMES.length];
        nextPlayerIndex    = (nextPlayerIndex + 1) % DUMMY_NAMES.length;
        turnNumber++;
        phase = "ROLL_DICE";
        timerStartMillis = -1;
    }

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

    @Override
    public TurnTransitionDTO getTurnTransition() {
        String nextName  = DUMMY_NAMES[nextPlayerIndex % DUMMY_NAMES.length];
        String nextColor = DUMMY_COLORS[nextPlayerIndex % DUMMY_COLORS.length];
        return new TurnTransitionDTO(previousPlayerName, nextName, nextColor, turnNumber);
    }

    @Override
    public List<PluginStatusDTO> getLoadedPlugins() {
        return List.copyOf(loadedPlugins);
    }

    @Override
    public PluginStatusDTO loadExperimentCardPlugin(String jarPath) {
        if (jarPath == null || jarPath.isBlank()) {
            throw new IllegalArgumentException("Plugin path must not be blank");
        }

        Path path = Path.of(jarPath);
        List<ExperimentCard> cards = PluginLoader.loadJar(path);
        PluginStatusDTO status = new PluginStatusDTO(
            path.getFileName().toString(),
            path.toAbsolutePath().toString(),
            cards.size(),
            "Loaded"
        );
        loadedPlugins.add(status);
        return status;
    }

    @Override
    public String saveCurrentGame(String filePath) {
        if (filePath == null || filePath.isBlank()) {
            throw new IllegalArgumentException("Save path must not be blank");
        }

        Path path = Path.of(filePath).toAbsolutePath();
        try {
            saveManager.save(settingsEngine, path);
        } catch (IOException e) {
            throw new IllegalStateException("Failed to save current game", e);
        }
        return path.toString();
    }

    @Override
    public String loadSavedGame(String filePath) {
        if (filePath == null || filePath.isBlank()) {
            throw new IllegalArgumentException("Save path must not be blank");
        }

        Path path = Path.of(filePath).toAbsolutePath();
        try {
            settingsEngine = gameLoader.loadEngine(path);
        } catch (IOException e) {
            throw new IllegalStateException("Failed to load saved game", e);
        }
        return path.toString();
    }

    @Override
    public VictoryDeclarationDTO getVictoryDeclaration() {
        List<SecretCardDTO> secrets = List.of(
            new SecretCardDTO("Kartu Penjaga",              "Knight Card",        "KNIGHT",        0),
            new SecretCardDTO("Kartu Inovasi",              "Progress Card",      "PROGRESS",      0),
            new SecretCardDTO("Kartu Poin Prestasi Rahasia","Victory Point Card", "VICTORY_POINT", 2)
        );
        return new VictoryDeclarationDTO("Kebin", 10, 8, 2, secrets);
    }

    @Override
    public void declareVictory() {
        System.out.println("[DummyGUIBridge] declareVictory");
        phase = "GAME_OVER";
    }

    @Override
    public GameResultDTO getGameResult() {
        List<PlayerResultDTO> results = List.of(
            new PlayerResultDTO("Kebin",   "#E84C2A", 4, 2, 1, 0, 10, true),
            new PlayerResultDTO("Stewart", "#2A7FE8", 3, 2, 0, 0, 7,  false),
            new PlayerResultDTO("Gro",     "#E8C42A", 2, 1, 1, 1, 6,  false),
            new PlayerResultDTO("Toto",    "#2AE87F", 2, 0, 1, 1, 4,  false)
        );
        return new GameResultDTO("Kebin", 6135, results); // 6135 s = 01:42:15
    }

    private GameEngine createSettingsEngine() {
        List<Player> players = List.of(
            new PlayerState("Kebin"),
            new PlayerState("Stewart"),
            new PlayerState("Gro")
        );
        Stack<ExperimentCard> deckCards = new Stack<>();
        CardDeck<ExperimentCard> deck = new CardDeck<>(deckCards, deckCards.size());
        GameStorage storage = new GameStorage(
            players,
            new StandardMapGenerator().generateBoard(),
            new BankStorage(),
            deck
        );
        return new GameEngine(storage);
    }

    // ── Tiles ─────────────────────────────────────────────────────────────

    private List<TileRenderDTO> buildTiles() {
        int[][] raw = {
            { 0, -2, 0,  6, 0}, { 1, -2, 3,  3, 0}, { 2, -2, 1, 11, 0},
            {-1, -1, 1, 10, 0}, { 0, -1, 2,  9, 0}, { 1, -1, 1,  4, 0},
            { 2, -1, 4,  5, 0}, {-2,  0, 1, 12, 0}, {-1,  0, 2, 11, 0},
            { 0,  0, 5,  7, 1}, { 1,  0, 0,  4, 0}, { 2,  0, 3,  8, 0},
            {-2,  1, 3,  3, 0}, {-1,  1, 4,  8, 0}, { 0,  1, 0, 10, 0},
            { 1,  1, 1,  9, 0}, {-2,  2, 1,  5, 0}, {-1,  2, 2,  2, 0},
            { 0,  2, 1,  6, 0},
        };
        String[] terrains = {"FARM","FOREST","HILL","MOUNTAIN","BANANA","DESERT"};
        List<TileRenderDTO> tiles = new ArrayList<>();
        for (int[] t : raw) {
            double[] pxy = LAYOUT.tileCenter(t[0], t[1]);
            tiles.add(new TileRenderDTO(t[0], t[1], terrains[t[2]], t[3], t[4]==1, pxy[0], pxy[1]));
        }
        return tiles;
    }

    private List<HarborRenderDTO> buildHarbors() {
        Object[][] raw = {
            { 0,-3,"3:1"   },{ 2,-3,"2:1 🌾"},{ 3,-2,"2:1 🧱"},
            { 3, 0,"3:1"   },{ 1, 2,"2:1 🪵"},{ -1, 3,"3:1"  },
            {-3, 3,"3:1"   },{-3, 1,"2:1 ⛏" },{-2,-1,"2:1 🍌"},
        };
        List<HarborRenderDTO> harbors = new ArrayList<>();
        for (Object[] h : raw) {
            double[] pos = LAYOUT.tileCenter((int)h[0], (int)h[1]);
            harbors.add(new HarborRenderDTO((String)h[2], pos[0], pos[1]));
        }
        return harbors;
    }

    private List<IntersectionRenderDTO> buildDummyIntersections(List<TileRenderDTO> tiles) {
        List<double[]> unique = new ArrayList<>();
        for (TileRenderDTO tile : tiles) {
            for (double[] corner : LAYOUT.hexCorners(tile.px(), tile.py())) {
                if (isNewPoint(unique, corner[0], corner[1])) unique.add(corner);
            }
        }
        List<IntersectionRenderDTO> result = new ArrayList<>();
        for (int i = 0; i < unique.size(); i++) {
            result.add(new IntersectionRenderDTO(i, unique.get(i)[0], unique.get(i)[1], null, null));
        }
        return result;
    }

    private List<PathRenderDTO> buildDummyPaths(List<TileRenderDTO> tiles) {
        List<double[][]> edges = new ArrayList<>();
        for (TileRenderDTO tile : tiles) {
            double[][] corners = LAYOUT.hexCorners(tile.px(), tile.py());
            for (int i = 0; i < 6; i++) {
                double[] a = corners[i], b = corners[(i+1)%6];
                if (isNewEdge(edges, a, b)) edges.add(new double[][]{a, b});
            }
        }
        List<PathRenderDTO> result = new ArrayList<>();
        for (int i = 0; i < edges.size(); i++) {
            double[] a = edges.get(i)[0], b = edges.get(i)[1];
            result.add(new PathRenderDTO(i, a[0], a[1], b[0], b[1], null));
        }
        return result;
    }

    private boolean isNewPoint(List<double[]> pts, double x, double y) {
        for (double[] p : pts)
            if (Math.abs(p[0]-x) < 1.0 && Math.abs(p[1]-y) < 1.0) return false;
        return true;
    }

    private boolean isNewEdge(List<double[][]> edges, double[] a, double[] b) {
        for (double[][] e : edges) {
            if ((close(e[0],a)&&close(e[1],b)) || (close(e[0],b)&&close(e[1],a))) return false;
        }
        return true;
    }

    private boolean close(double[] p, double[] q) {
        return Math.abs(p[0]-q[0]) < 1.0 && Math.abs(p[1]-q[1]) < 1.0;
    }

    private List<PlayerSummaryDTO> buildDummyPlayers() {
        return List.of(
            new PlayerSummaryDTO("Kebin",   "#E84C2A", 2, 2, 1, 2, 0, 7, 2, true),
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
            "Stewart traded 3 Bricks for 1 Ore.",
            "You built a Transport Pipe on the coast.",
            "Toto used a Guardian Card! The Purple Nimon moved."
        );
    }
}
