package org.banana_republic.gui.bridge;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.Stack;

import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import org.banana_republic.audio.AudioEngine;
import org.banana_republic.audio.SfxEvent;
import org.banana_republic.board.Board;
import org.banana_republic.board.HexCoordinate;
import org.banana_republic.board.Intersection;
import org.banana_republic.board.Path;
import org.banana_republic.board.Tile;
import org.banana_republic.board.building.Building;
import org.banana_republic.board.building.BuildingType;
import org.banana_republic.board.building.Laboratorium;
import org.banana_republic.board.harbor.Harbor;
import org.banana_republic.board.harbor.HarborType;
import org.banana_republic.board.map.StandardMapGenerator;
import org.banana_republic.card.CardDeck;
import org.banana_republic.card.ExperimentCard;
import org.banana_republic.card.KnightCard;
import org.banana_republic.card.MonopolyCard;
import org.banana_republic.card.RoadBuildingCard;
import org.banana_republic.card.VictoryPointCard;
import org.banana_republic.core.BotTradeOfferException;
import org.banana_republic.core.GameEngine;
import org.banana_republic.core.GameStorage;
import org.banana_republic.core.PlayerStrategy;
import org.banana_republic.core.TurnPhase;
import org.banana_republic.core.external.BotPluginLoader;
import org.banana_republic.core.external.GameLoader;
import org.banana_republic.core.external.MapPluginLoader;
import org.banana_republic.core.external.PluginLoader;
import org.banana_republic.core.external.SaveManager;
import org.banana_republic.core.resource.ScoreManager;
import org.banana_republic.gui.board.HexLayout;
import org.banana_republic.gui.dto.ActivePlayerDTO;
import org.banana_republic.gui.dto.BotTradeOfferDTO;
import org.banana_republic.gui.dto.DiscardStateDTO;
import org.banana_republic.gui.dto.ExperimentCardDTO;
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
import org.banana_republic.gui.dto.StealTargetDTO;
import org.banana_republic.gui.dto.TileRenderDTO;
import org.banana_republic.gui.dto.TradeOfferDTO;
import org.banana_republic.gui.dto.TradePlayerDTO;
import org.banana_republic.gui.dto.TradeResponseDTO;
import org.banana_republic.gui.dto.TradeStateDTO;
import org.banana_republic.gui.dto.TurnTransitionDTO;
import org.banana_republic.gui.dto.VictoryDeclarationDTO;
import org.banana_republic.player.Player;
import org.banana_republic.player.PlayerState;
import org.banana_republic.resource.Bank;
import org.banana_republic.resource.BankStorage;
import org.banana_republic.resource.ResourceBundle;
import org.banana_republic.resource.ResourceType;
import org.banana_republic.utils.CardDeckEmptyException;

// Implementasi GUIBridge yang menggerakkan GameEngine sungguhan (tanpa data dummy).
//
// Geometri papan (titik intersection & garis path) dihitung langsung dari hex flat-top
// HexLayout — identik dengan cara BoardCanvas menggambar tile — lalu tiap titik/garis
// dipetakan ke objek backend (Intersection/Path) lewat tile.getIntersection(Corner)/
// tile.getPath(Side). Index yang dipakai GUI = index geometris internal di sini, jadi
// rendering dan klik build selalu konsisten satu sama lain.
public class RealGUIBridge implements GUIBridge {

    private static final HexLayout LAYOUT = new HexLayout(46.0, 280.0, 300.0);
    private static final double WELD = 6.0; // toleransi piksel untuk dedup titik/garis
    private static final double HARBOR_SEA_OFFSET = LAYOUT.size * 1.75;
    private static final int HAND_LIMIT = 7;
    private static final List<ResourceType> RES_ORDER = List.of(
        ResourceType.WOOD, ResourceType.BRICK, ResourceType.WHEAT, ResourceType.IRON, ResourceType.BANANA);

    // Harus sinkron dengan LobbyController.COLOR_HEX dan BoardCanvas.colorNameFromHex.
    private static final Map<Integer, String> colorIndexTable = Map.of(
        0, "#E84C2A",
        1, "#2A7FE8",
        2, "#E8C42A",
        3, "#2AE87F"
    );

    private GameEngine engine;

    // Geometri papan + pemetaan ke objek backend (paralel, index = index GUI).
    private final List<double[]> geomInterPos = new ArrayList<>();
    private final List<Intersection> geomInter = new ArrayList<>();
    private final List<double[][]> geomPathPos = new ArrayList<>();
    private final List<Path> geomPath = new ArrayList<>();
    private final Map<Intersection, double[]> interPosByObj = new HashMap<>();

    private final List<String> logbook = new ArrayList<>();
    private int turnNumber = 1;
    private String previousPlayerName = "";
    private long gameStartMillis = -1;
    private HexCoordinate pendingRobberCoord;
    private BotTradeOfferException pendingBotTradeOffer;
    private Intersection pendingSetupIntersection; // SETUP: post sudah dipilih, menunggu pipa
    // Kartu yang menunggu pemilihan di papan oleh pemain.
    private KnightCard pendingKnightCard;              // Kartu Penjaga: menunggu pilih petak + korban
    private RoadBuildingCard pendingRoadCard;          // Kartu Pembangunan Jalan: menunggu pilih 2 jalur
    private final List<Integer> pendingRoadPaths = new ArrayList<>(); // index jalur yang sudah dipilih
    private final List<Player> discardQueue = new ArrayList<>();           // pemain yang wajib buang (>7)
    private final Map<Player, ResourceBundle> discardChoices = new LinkedHashMap<>();

    private final List<PluginStatusDTO> loadedPlugins = new ArrayList<>();
    private final SaveManager saveManager = new SaveManager();
    private final GameLoader gameLoader = new GameLoader();
    private String botPluginPath = null;

    public void setGameEngine(GameEngine gameEngine) {
        this.engine = gameEngine;
        buildGeometry();
    }

    // ── Lobby ─────────────────────────────────────────────────────────────

    @Override
    public LobbyStateDTO getLobbyState() {
        List<PlayerSlotDTO> players = new ArrayList<>();
        players.add(new PlayerSlotDTO(0, "El Presidente", colorIndexTable.get(0), false, true));
        players.add(new PlayerSlotDTO(1, "Lil Bah", colorIndexTable.get(1), false, true));
        players.add(new PlayerSlotDTO(2, "Dimas", colorIndexTable.get(2), false, true));
        players.add(new PlayerSlotDTO(3, "", colorIndexTable.get(3), false, false));
        return new LobbyStateDTO(players, false, null, false, null);
    }

    @Override
    public void startGame(LobbyConfigDTO config) {
        List<Player> playerList = new ArrayList<>();
        List<PlayerSlotDTO> botSlots = new ArrayList<>();   // slot bot (paralel dengan botPlayers)
        List<Player> botPlayers = new ArrayList<>();         // pemain backend untuk tiap slot bot
        for (PlayerSlotDTO slot : config.players()) {
            if (slot.name() == null || slot.name().isBlank()) {
                continue;
            }
            PlayerState player = new PlayerState(slot.name().trim());
            playerList.add(player);
            if (slot.isBot()) {
                botSlots.add(slot);
                botPlayers.add(player);
            }
        }
        while (playerList.size() < 2) {
            playerList.add(new PlayerState("Player " + (playerList.size() + 1)));
        }

        Board board;
        String mapLog;
        if (config.mapPluginPath() == null){
            board = new StandardMapGenerator().generateBoard();
            mapLog = "Map standar digunakan.";
        }
        else{
            try{
                java.nio.file.Path jarPath = java.nio.file.Path.of(config.mapPluginPath());
                String className = MapPluginLoader.getMapGeneratorClassName(jarPath);
                board = MapPluginLoader.load(jarPath, className).generateBoard();
                mapLog = "Map plugin digunakan: " + jarPath.getFileName() + ".";
            }
            catch (Exception e){
                e.printStackTrace();
                board = new StandardMapGenerator().generateBoard();
                mapLog = "Gagal memuat map plugin: " + e.getMessage() + ". Map standar digunakan.";
            }
        }

        this.engine = new GameEngine(
            new GameStorage(playerList, board, new BankStorage(), buildDeck()));
        // Habisnya timer ditangani GUI (di JavaFX thread) lewat End Turn + Transisi Turn,
        // bukan auto-end di thread timer backend (mencegah race & melewati transisi).
        engine.getTurnManager().setOnTimeout(() -> {});
        buildGeometry();

        logbook.clear();
        turnNumber = 1;
        gameStartMillis = System.currentTimeMillis();
        previousPlayerName = playerList.get(0).getName();
        pendingSetupIntersection = null;
        registerBots(config, botSlots, botPlayers);

        // Fase SETUP interaktif — pemain memilih sendiri lokasi Pos Pantau & Pipa awal.
        engine.beginSetup(0);
        addLog(mapLog);
        addLog("SETUP: " + current().getName() + ", pilih lokasi Pos Pantau lalu Pipa awal.");
    }

    private void registerBots(LobbyConfigDTO config, List<PlayerSlotDTO> botSlots, List<Player> botPlayers) {
        if (config.botPluginPath() == null || botSlots.isEmpty()) {
            return;
        }

        List<PlayerStrategy> strategies;
        try {
            strategies = BotPluginLoader.loadFromJar(java.nio.file.Path.of(config.botPluginPath()));
        } catch (RuntimeException ex) {
            addLog("Gagal memuat plugin bot: " + ex.getMessage());
            return;
        }
        this.botPluginPath = config.botPluginPath();
        if (strategies.isEmpty()) {
            addLog("Plugin bot tidak berisi strategi yang valid.");
            return;
        }

        Map<String, PlayerStrategy> byName = new LinkedHashMap<>();
        for (PlayerStrategy strategy : strategies) {
            byName.put(strategy.getClass().getSimpleName(), strategy);
        }

        Map<Integer, String> selection = config.botStrategyNames();
        for (int i = 0; i < botSlots.size(); i++) {
            PlayerSlotDTO slot = botSlots.get(i);
            Player player = botPlayers.get(i);
            String chosen = (selection != null) ? selection.get(slot.index()) : null;
            PlayerStrategy template = (chosen != null && byName.containsKey(chosen))
                ? byName.get(chosen)
                : strategies.get(0);
            // Tiap bot dapat instance sendiri agar strategi yang menyimpan state tidak saling tumpang tindih.
            engine.registerBotStrategy(player, newStrategyInstance(template));
            addLog(slot.name().trim() + " dikendalikan bot (" + template.getClass().getSimpleName() + ").");
        }
    }

    private PlayerStrategy newStrategyInstance(PlayerStrategy template) {
        try {
            return template.getClass().getDeclaredConstructor().newInstance();
        } catch (ReflectiveOperationException ex) {
            return template; // fallback: pakai ulang instance (aman untuk strategi stateless)
        }
    }

    private void restoreDiscardQueueIfNeeded() {
        if (engine.getPhase() != TurnPhase.DISCARD) return;
        List<Player> all = allPlayers();
        int activeIdx = Math.max(0, all.indexOf(engine.getCurrentPlayer()));
        for (int k = 0; k < all.size(); k++) {
            Player p = all.get((activeIdx + k) % all.size());
            if (totalResources(p) > HAND_LIMIT) {
                discardQueue.add(p);
            }
        }
        if (discardQueue.isEmpty()) {
            try {
                engine.applyDiscards(new LinkedHashMap<>());
            } catch (RuntimeException ignored) {}
        }
    }

    private void patchSaveWithBotInfo(java.nio.file.Path path) {
        try {
            JsonObject root = JsonParser.parseString(Files.readString(path, StandardCharsets.UTF_8)).getAsJsonObject();
            root.addProperty("turnNumber", turnNumber);
            if (botPluginPath != null) {
                root.addProperty("botPluginPath", botPluginPath);
                JsonObject strats = new JsonObject();
                for (Player player : engine.getState().getAllPlayers()) {
                    String name = engine.getBotStrategyName(player);
                    if (name != null) strats.addProperty(player.getName(), name);
                }
                if (strats.size() > 0) root.add("botStrategies", strats);
            }
            Files.writeString(path, new GsonBuilder().setPrettyPrinting().create().toJson(root), StandardCharsets.UTF_8);
        } catch (IOException e) {
            addLog("Peringatan: info tambahan tidak tersimpan (" + e.getMessage() + ").");
        }
    }

    private void reRegisterBotsFromSave(java.nio.file.Path path) {
        try {
            JsonObject root = JsonParser.parseString(Files.readString(path, StandardCharsets.UTF_8)).getAsJsonObject();
            if (root.has("turnNumber")) turnNumber = root.get("turnNumber").getAsInt();
            if (!root.has("botPluginPath") || !root.has("botStrategies")) return;
            String jarPath = root.get("botPluginPath").getAsString();
            if (jarPath == null || jarPath.isBlank()) return;
            java.nio.file.Path jarFile = java.nio.file.Path.of(jarPath);
            if (!Files.exists(jarFile)) {
                addLog("Plugin bot tidak ditemukan: " + jarFile.getFileName() + ". Bot tidak aktif.");
                return;
            }
            List<PlayerStrategy> strategies;
            try {
                strategies = BotPluginLoader.loadFromJar(jarFile);
            } catch (RuntimeException ex) {
                addLog("Gagal memuat plugin bot saat load: " + ex.getMessage());
                return;
            }
            Map<String, PlayerStrategy> byName = new LinkedHashMap<>();
            for (PlayerStrategy s : strategies) {
                byName.put(s.getClass().getSimpleName(), s);
            }
            JsonObject botStrategies = root.getAsJsonObject("botStrategies");
            for (Player player : engine.getState().getAllPlayers()) {
                JsonElement el = botStrategies.get(player.getName());
                if (el == null) continue;
                String stratName = el.getAsString();
                PlayerStrategy template = byName.get(stratName);
                if (template != null) {
                    engine.registerBotStrategy(player, newStrategyInstance(template));
                    addLog(player.getName() + " dipulihkan sebagai bot (" + stratName + ").");
                }
            }
            this.botPluginPath = jarPath;
        } catch (Exception e) {
            addLog("Bot strategies tidak dapat dipulihkan: " + e.getMessage());
        }
    }

    @Override
    public boolean isCurrentPlayerBot() {
        return engine != null && engine.isBotPlayer(engine.getCurrentPlayer());
    }

    @Override
    public void runBotSetupPlacement() {
        if (engine == null || engine.getPhase() != TurnPhase.SETUP) {
            return;
        }
        Player bot = current();
        try {
            engine.placeBotInitialSettlement();
            engine.updateStandings();
            addLog(bot.getName() + " (Bot) menempatkan Pos Pantau & Pipa awal.");
        } catch (RuntimeException ex) {
            addLog("Penempatan awal bot gagal: " + ex.getMessage());
        }
        pendingSetupIntersection = null;
        if (engine.getPhase() != TurnPhase.SETUP) {
            addLog("SETUP selesai. " + current().getName() + " mulai melempar dadu.");
        }
    }

    @Override
    public void runBotTurn() {
        if (engine == null) {
            return;
        }
        Player bot = current();
        if (!engine.isBotPlayer(bot) || engine.getPhase() != TurnPhase.ROLL_DICE) {
            return;
        }

        previousPlayerName = bot.getName();
        // Engine menjalankan giliran bot penuh: lempar dadu → (dadu 7: buang & pindah Nimon Ungu)
        // → loop aksi strategi → endTurn (yang memajukan ke pemain berikutnya).
        GameEngine.RobberStealEvent previousStealEvent = engine.getLastRobberStealEvent();
        try {
            engine.runBotTurnIfNeeded();
        } catch (BotTradeOfferException offer) {
            pendingBotTradeOffer = offer;
            addLog(bot.getName() + " (Bot) menawarkan perdagangan ke " + offer.getTargetPlayer().getName() + ".");
            return;
        }
        turnNumber++;

        addBotStealLog(bot, previousStealEvent);
        addLog(bot.getName() + " (Bot) menyelesaikan giliran (dadu " + engine.getLastRoll() + ").");
        if (engine.isGameOver()) {
            Player winner = engine.getWinner();
            if (winner != null) {
                addLog(winner.getName() + " memenangkan permainan!");
            }
        }
    }

    private void addBotStealLog(Player bot, GameEngine.RobberStealEvent previousStealEvent) {
        GameEngine.RobberStealEvent event = engine.getLastRobberStealEvent();
        if (event == null || event == previousStealEvent || event.actor() != bot) {
            return;
        }

        if (event.victim() != null && event.stolenResource() != null) {
            addLog(bot.getName() + " (Bot) mencuri 1 " + event.stolenResource()
                    + " dari " + event.victim().getName() + ".");
        } else {
            addLog(bot.getName() + " (Bot) memindahkan Nimon Ungu tanpa pencurian.");
        }
    }

    // ── Geometri papan ────────────────────────────────────────────────────

    // Bangun titik intersection & garis path flat-top (dedup) lalu petakan ke objek
    // backend. Urutan slot Tile.Corner/Tile.Side di backend belum tentu sama dengan
    // urutan sudut HexLayout.hexCorners, jadi transform dihedral (rotasi + refleksi)
    // corner→slot dipilih otomatis: yang memetakan 54 titik geometris ke 54 objek
    // Intersection backend secara bijektif. Side diturunkan dari pasangan corner-nya.
    private void buildGeometry() {
        geomInterPos.clear();
        geomInter.clear();
        geomPathPos.clear();
        geomPath.clear();
        if (engine == null) return;

        List<Tile> icTile = new ArrayList<>();      // tile penyumbang tiap titik
        List<Integer> icCorner = new ArrayList<>(); // index hexCorner tiap titik
        List<Tile> pcTile = new ArrayList<>();      // tile penyumbang tiap garis
        List<Integer> pcEdge = new ArrayList<>();   // index sisi geometris tiap garis

        for (Tile tile : engine.getState().getBoard().getTiles()) {
            HexCoordinate hc = tile.getHexCoordinate();
            double[] center = LAYOUT.tileCenter(hc.x, hc.y);
            double[][] corners = LAYOUT.hexCorners(center[0], center[1]);
            for (int i = 0; i < 6; i++) {
                int gi = findOrAddPoint(corners[i]);
                if (gi == icTile.size()) {
                    icTile.add(tile);
                    icCorner.add(i);
                }
                int pe = findOrAddEdge(corners[i], corners[(i + 1) % 6]);
                if (pe == pcTile.size()) {
                    pcTile.add(tile);
                    pcEdge.add(i);
                }
            }
        }

        int bestR = 0;
        int bestDir = 1;
        int bestDistinct = -1;
        for (int dir = 1; dir >= -1; dir -= 2) {
            for (int r = 0; r < 6; r++) {
                Set<Intersection> seen = new HashSet<>();
                for (int k = 0; k < icTile.size(); k++) {
                    seen.add(icTile.get(k).getIntersection(
                        Tile.Corner.values()[cornerSlot(icCorner.get(k), r, dir)]));
                }
                if (seen.size() > bestDistinct) {
                    bestDistinct = seen.size();
                    bestR = r;
                    bestDir = dir;
                }
            }
        }

        for (int k = 0; k < icTile.size(); k++) {
            geomInter.add(icTile.get(k).getIntersection(
                Tile.Corner.values()[cornerSlot(icCorner.get(k), bestR, bestDir)]));
        }
        for (int k = 0; k < pcTile.size(); k++) {
            int i = pcEdge.get(k);
            int a = cornerSlot(i, bestR, bestDir);
            int b = cornerSlot((i + 1) % 6, bestR, bestDir);
            int side = (b == (a + 1) % 6) ? a : b; // Side s menghubungkan Corner s & s+1
            geomPath.add(pcTile.get(k).getPath(Tile.Side.values()[side]));
        }

        interPosByObj.clear();
        for (int i = 0; i < geomInter.size(); i++) {
            interPosByObj.put(geomInter.get(i), geomInterPos.get(i));
        }
    }

    private int cornerSlot(int i, int r, int dir) {
        return ((dir * i + r) % 6 + 6) % 6;
    }

    private int findOrAddPoint(double[] p) {
        for (int i = 0; i < geomInterPos.size(); i++) {
            if (samePoint(geomInterPos.get(i), p)) return i;
        }
        geomInterPos.add(new double[]{p[0], p[1]});
        return geomInterPos.size() - 1;
    }

    private int findOrAddEdge(double[] a, double[] b) {
        for (int i = 0; i < geomPathPos.size(); i++) {
            double[][] e = geomPathPos.get(i);
            if ((samePoint(e[0], a) && samePoint(e[1], b)) || (samePoint(e[0], b) && samePoint(e[1], a))) {
                return i;
            }
        }
        geomPathPos.add(new double[][]{{a[0], a[1]}, {b[0], b[1]}});
        return geomPathPos.size() - 1;
    }

    private boolean samePoint(double[] p, double[] q) {
        return Math.abs(p[0] - q[0]) < WELD && Math.abs(p[1] - q[1]) < WELD;
    }

    // ── Game state ────────────────────────────────────────────────────────

    @Override
    public GameStateDTO getGameState() {
        Board board = engine.getState().getBoard();

        List<TileRenderDTO> tiles = new ArrayList<>();
        for (Tile tile : board.getTiles()) {
            int x = tile.getHexCoordinate().x;
            int y = tile.getHexCoordinate().y;
            double[] pxy = LAYOUT.tileCenter(x, y);
            String terrain = tile.getType().name();
            int token = "DESERT".equals(terrain) ? 0 : tile.getToken();
            tiles.add(new TileRenderDTO(
                x, y, terrain, token, tile.hasRobber(), pxy[0], pxy[1]));
        }

        List<IntersectionRenderDTO> intersections = new ArrayList<>();
        for (int i = 0; i < geomInter.size(); i++) {
            double[] p = geomInterPos.get(i);
            Building b = geomInter.get(i).getBuilding();
            String type = null;
            String owner = null;
            if (b != null) {
                type = (b instanceof Laboratorium) ? "LABORATORIUM" : "WATCHPOST";
                owner = getPlayerColor(b.getOwner());
            }
            intersections.add(new IntersectionRenderDTO(i, p[0], p[1], type, owner));
        }

        List<PathRenderDTO> paths = new ArrayList<>();
        for (int i = 0; i < geomPath.size(); i++) {
            double[][] e = geomPathPos.get(i);
            Path path = geomPath.get(i);
            String owner = (path != null && path.getPipe() != null)
                ? getPlayerColor(path.getPipe().getOwner()) : null;
            paths.add(new PathRenderDTO(i, e[0][0], e[0][1], e[1][0], e[1][1], owner));
        }

        List<HarborRenderDTO> harbors = new ArrayList<>();
        for (Harbor harbor : board.getHarbors()) {
            // Posisi pelabuhan = rata-rata titik akses (di pesisir), digeser keluar ke laut.
            List<double[]> accessPoints = new ArrayList<>();
            double sx = 0, sy = 0;
            int n = 0;
            for (Intersection ap : harbor.getAccessPoints()) {
                double[] p = interPosByObj.get(ap);
                if (p != null) {
                    accessPoints.add(new double[]{p[0], p[1]});
                    sx += p[0];
                    sy += p[1];
                    n++;
                }
            }
            double px, py;
            if (n > 0) {
                double mx = sx / n, my = sy / n;
                double dx = mx - LAYOUT.cx, dy = my - LAYOUT.cy;
                double len = Math.hypot(dx, dy);
                double off = HARBOR_SEA_OFFSET;
                px = len > 1e-6 ? mx + dx / len * off : mx;
                py = len > 1e-6 ? my + dy / len * off : my;
            } else {
                double[] c = LAYOUT.tileCenter(harbor.getCoordinate().x, harbor.getCoordinate().y);
                px = c[0];
                py = c[1];
            }
            harbors.add(new HarborRenderDTO(harbor.getType().toString(), px, py, accessPoints));
        }

        List<PlayerSummaryDTO> players = new ArrayList<>();
        Player longestHolder = engine.getScoreManager().getLongestRoadHolder();
        Player largestHolder = engine.getScoreManager().getLargestArmyHolder();
        for (Player p : allPlayers()) {
            players.add(new PlayerSummaryDTO(
                p.getName(), getPlayerColor(p),
                engine.getScore(p),
                engine.getScoreManager().calculatePublicScore(p, board),
                countPipes(p),
                countBuildings(p, "Watch Post"),
                countBuildings(p, "Laboratorium"),
                totalResources(p),
                handOf(p).size(),
                p == current()));
        }

        Player active = current();
        ActivePlayerDTO activePlayer = new ActivePlayerDTO(
            active.getName(), getPlayerColor(active), resourceMap(active),
            handOf(active).size(), getRemainingTimerSeconds(),
            remainingSupply(active, BuildingType.TRANSPORT_PIPE),
            remainingSupply(active, BuildingType.WATCHPOST),
            remainingSupply(active, BuildingType.LABORATORY));

        String longestHolderName = longestHolder != null ? longestHolder.getName() : null;
        String largestHolderName = largestHolder != null ? largestHolder.getName() : null;
        return new GameStateDTO(tiles, intersections, paths, harbors, players, activePlayer,
            List.copyOf(logbook), longestHolderName, largestHolderName);
    }

    @Override
    public String getTurnPhase() {
        if (engine == null) return TurnPhase.ROLL_DICE.name();
        return engine.getPhase().name();
    }

    @Override
    public void pauseTimer() {
        if (engine == null) return;
        engine.getTurnManager().pauseTimer();
    }

    public void resumeTimer() {
        if (engine == null) return;
        engine.getTurnManager().resumeTimer();
    }

    public int getRemainingTimerSeconds() {
        if (engine == null) return 0;
        long millis = engine.getTurnManager().getRemainingTimeMillis();
        return (int) Math.max(0, millis / 1000);
    }

    // ── Dice & turn ───────────────────────────────────────────────────────

    @Override
    public int rollDice(int d1, int d2) {
        Map<Player, Map<String, Integer>> beforeResources = resourceSnapshot();
        int total = engine.rollDice(d1, d2);
        afterRoll(total, beforeResources);
        return total;
    }

    @Override
    public int rollDice() {
        Map<Player, Map<String, Integer>> beforeResources = resourceSnapshot();
        int total = engine.rollDice();
        afterRoll(total, beforeResources);
        return total;
    }

    private void afterRoll(int total, Map<Player, Map<String, Integer>> beforeResources) {
        AudioEngine.getInstance().playSfx(SfxEvent.DICE_ROLL);
        addLog(current().getName() + " melempar dadu " + total + ".");
        if (total == GameEngine.ROBBER_ROLL) {
            pendingRobberCoord = null;
            beginDiscardPhase();
        } else {
            addResourceDeltaLogs(beforeResources, "menerima produksi");
        }
    }

    // Susun antrian pemain yang WAJIB buang (>7 kartu), mulai dari pemain aktif searah giliran.
    // Pemain dengan <= 7 kartu tidak masuk antrian (tidak perlu dialog discard).
    private void beginDiscardPhase() {
        discardQueue.clear();
        discardChoices.clear();
        List<Player> all = allPlayers();
        int activeIdx = Math.max(0, all.indexOf(current()));
        for (int k = 0; k < all.size(); k++) {
            Player p = all.get((activeIdx + k) % all.size());
            if (totalResources(p) > HAND_LIMIT) {
                discardQueue.add(p);
            }
        }
        if (discardQueue.isEmpty()) {
            // Tidak ada yang perlu buang → langsung ke fase pindah Nimon Ungu.
            try {
                engine.applyDiscards(new LinkedHashMap<>());
            } catch (RuntimeException ignored) {
                // tetap lanjut
            }
            addLog("Dadu 7! Pindahkan Nimon Ungu.");
        } else {
            addLog("Dadu 7! " + discardQueue.size() + " pemain harus membuang setengah kartunya.");
        }
    }

    @Override
    public void endTurn() {
        previousPlayerName = current().getName();
        Player winner = engine.endTurn();
        turnNumber++;
        if (winner != null) {
            addLog(winner.getName() + " memenangkan permainan!");
        } else {
            addLog("Giliran berpindah ke " + current().getName() + ".");
        }
    }

    // ── Build validation ──────────────────────────────────────────────────

    @Override
    public Set<Integer> getValidPipePaths() {
        Set<Integer> valid = new HashSet<>();
        if (engine.getPhase() == TurnPhase.SETUP) {
            // SETUP: pipa hanya boleh menempel pada post yang baru dipilih.
            if (pendingSetupIntersection == null) return valid;
            for (int i = 0; i < geomPath.size(); i++) {
                Path p = geomPath.get(i);
                if (p != null && p.getPipe() == null && pendingSetupIntersection.getAdjPath().contains(p)) {
                    valid.add(i);
                }
            }
            return valid;
        }

        Player current = current();
        if (!canAffordPipe(current) || !hasRemaining(current, BuildingType.TRANSPORT_PIPE)) {
            return valid;
        }
        for (int i = 0; i < geomPath.size(); i++) {
            Path path = geomPath.get(i);
            if (path == null || path.getPipe() != null) continue;
            if (isConnectedToPlayerNetwork(path, current)) {
                valid.add(i);
            }
        }
        return valid;
    }

    @Override
    public Set<Integer> getValidWatchPostIntersections() {
        Set<Integer> valid = new HashSet<>();
        boolean setup = engine.getPhase() == TurnPhase.SETUP;
        if (setup && pendingSetupIntersection != null) {
            return valid; // sudah pilih post, sekarang giliran memilih pipa
        }
        Player current = current();
        if (!setup && (!canAffordWatchPost(current) || !hasRemaining(current, BuildingType.WATCHPOST))) {
            return valid;
        }
        for (int i = 0; i < geomInter.size(); i++) {
            Intersection inter = geomInter.get(i);
            if (inter.getBuilding() != null) continue;
            if (hasAdjacentBuilding(inter)) continue;
            if (!setup && !hasConnectedPipe(inter, current)) continue; // konektivitas hanya di luar SETUP
            valid.add(i);
        }
        return valid;
    }

    @Override
    public Set<Integer> getValidLabIntersections() {
        Set<Integer> valid = new HashSet<>();
        if (engine.getPhase() == TurnPhase.SETUP) return valid;
        Player current = current();
        if (!canAffordLab(current) || !hasRemaining(current, BuildingType.LABORATORY)) {
            return valid;
        }
        for (int i = 0; i < geomInter.size(); i++) {
            Building building = geomInter.get(i).getBuilding();
            if (building != null
                    && building.getOwner() == current
                    && "Watch Post".equals(building.getBuildingName())) {
                valid.add(i);
            }
        }
        return valid;
    }

    // ── Build actions ─────────────────────────────────────────────────────

    @Override
    public void buildPipe(int pathIndex) {
        if (pathIndex < 0 || pathIndex >= geomPath.size()) return;
        Path path = geomPath.get(pathIndex);
        if (path == null) return;

        if (engine.getPhase() == TurnPhase.SETUP) {
            if (pendingSetupIntersection == null) return;
            try {
                String placer = current().getName();
                Map<Player, Map<String, Integer>> beforeResources = resourceSnapshot();
                engine.placeInitialSettlement(pendingSetupIntersection, path);
                AudioEngine.getInstance().playSfx(SfxEvent.BUILD);
                addLog(placer + " menempatkan Pos Pantau & Pipa awal.");
                addResourceDeltaLogs(beforeResources, "menerima resource awal");
                pendingSetupIntersection = null;
                if (engine.getPhase() != TurnPhase.SETUP) {
                    addLog("SETUP selesai. " + current().getName() + " mulai melempar dadu.");
                } else {
                    addLog("SETUP: giliran " + current().getName() + ".");
                }
            } catch (RuntimeException ex) {
                addLog("Penempatan awal gagal: " + ex.getMessage());
            }
            return;
        }

        try {
            engine.buildPipe(path);
            engine.updateStandings();
            AudioEngine.getInstance().playSfx(SfxEvent.BUILD);
            addLog(current().getName() + " membangun Pipa Transportasi.");
        } catch (RuntimeException ex) {
            addLog("Gagal membangun Pipa: " + ex.getMessage());
        }
    }

    @Override
    public void buildWatchPost(int intersectionIndex) {
        if (intersectionIndex < 0 || intersectionIndex >= geomInter.size()) return;
        Intersection inter = geomInter.get(intersectionIndex);

        if (engine.getPhase() == TurnPhase.SETUP) {
            pendingSetupIntersection = inter;
            addLog(current().getName() + ": pilih jalur Pipa yang menempel pada Pos Pantau.");
            return;
        }

        try {
            engine.buildSettlement(inter);
            engine.updateStandings();
            AudioEngine.getInstance().playSfx(SfxEvent.BUILD);
            addLog(current().getName() + " membangun Pos Pantau.");
        } catch (RuntimeException ex) {
            addLog("Gagal membangun Pos Pantau: " + ex.getMessage());
        }
    }

    @Override
    public void buildLab(int intersectionIndex) {
        if (engine.getPhase() == TurnPhase.SETUP) return;
        if (intersectionIndex < 0 || intersectionIndex >= geomInter.size()) return;
        try {
            engine.upgradeToLab(geomInter.get(intersectionIndex));
            engine.updateStandings();
            AudioEngine.getInstance().playSfx(SfxEvent.BUILD);
            addLog(current().getName() + " meningkatkan Pos Pantau menjadi Laboratorium.");
        } catch (RuntimeException ex) {
            addLog("Gagal upgrade Laboratorium: " + ex.getMessage());
        }
    }

    // ── Experiment cards ──────────────────────────────────────────────────

    @Override
    public List<ExperimentCardDTO> getExperimentCards() {
        List<ExperimentCardDTO> result = new ArrayList<>();
        List<ExperimentCard> hand = handOf(current());
        for (int i = 0; i < hand.size(); i++) {
            ExperimentCard c = hand.get(i);
            boolean passive = c instanceof VictoryPointCard;
            boolean boughtThisTurn = engine.getTurnManager().wasBoughtThisTurn(c);
            boolean playable = !passive && !boughtThisTurn;
            result.add(new ExperimentCardDTO(
                i, c.getCardName(), categoryOf(c), c.getDescription(), playable, passive));
        }
        return result;
    }

    @Override
    public void playExperimentCard(int handIndex) {
        List<ExperimentCard> hand = handOf(current());
        if (handIndex < 0 || handIndex >= hand.size()) {
            throw new IndexOutOfBoundsException("Indeks kartu di luar tangan pemain aktif");
        }
        ExperimentCard card = hand.get(handIndex);
        if (card instanceof VictoryPointCard) {
            addLog(card.getCardName() + " bersifat pasif dan tetap tersembunyi hingga skoring.");
            return;
        }
        if (card instanceof KnightCard || card instanceof RoadBuildingCard) {
            beginExperimentCard(handIndex);
            return;
        }
        try {
            if (card instanceof MonopolyCard monopoly) {
                monopoly.setSelectedResource(chooseMonopolyResource());
            }
            engine.playCard(card);
            engine.updateStandings();
            addLog(current().getName() + " memainkan " + card.getCardName() + ".");
        } catch (RuntimeException ex) {
            addLog("Gagal memainkan kartu: " + ex.getMessage());
        }
    }
    
    @Override
    public String beginExperimentCard(int handIndex) {
        List<ExperimentCard> hand = handOf(current());
        if (handIndex < 0 || handIndex >= hand.size()) {
            throw new IndexOutOfBoundsException("Indeks kartu di luar tangan pemain aktif");
        }
        ExperimentCard card = hand.get(handIndex);
        if (card instanceof KnightCard knight) {
            pendingKnightCard = knight;
            pendingRobberCoord = null;
            return "KNIGHT";
        }
        if (card instanceof RoadBuildingCard road) {
            pendingRoadCard = road;
            pendingRoadPaths.clear();
            return "ROAD_BUILDING";
        }
        playExperimentCard(handIndex);
        return null;
    }

    @Override
    public void cancelExperimentCard() {
        if (pendingKnightCard != null) {
            pendingKnightCard = null;
            pendingRobberCoord = null;
        }
        pendingRoadCard = null;
        pendingRoadPaths.clear();
    }

    @Override
    public void setKnightTargetTile(int coordX, int coordY) {
        if (pendingKnightCard == null) return;
        Board board = engine.getState().getBoard();
        Tile target = board.getTile(new HexCoordinate(coordX, coordY));
        if (target == null || target == board.getRobberTile()) return;
        pendingRobberCoord = target.getHexCoordinate();
    }

    @Override
    public Set<Integer> getRoadBuildingValidPaths() {
        Set<Integer> valid = new HashSet<>();
        if (pendingRoadCard == null) return valid;
        Player current = current();
        for (int i = 0; i < geomPath.size(); i++) {
            Path path = geomPath.get(i);
            if (path == null || path.getPipe() != null) continue;
            if (pendingRoadPaths.contains(i)) continue;
            if (isConnectedToPlayerNetwork(path, current) || connectsToPendingRoadPath(path)) {
                valid.add(i);
            }
        }
        return valid;
    }

    @Override
    public int addRoadBuildingPath(int pathIndex) {
        if (pendingRoadCard == null) return 0;
        if (pathIndex < 0 || pathIndex >= geomPath.size()) return pendingRoadPaths.size();
        if (!getRoadBuildingValidPaths().contains(pathIndex)) return pendingRoadPaths.size();
        pendingRoadPaths.add(pathIndex);
        int chosen = pendingRoadPaths.size();
        if (chosen >= 2) {
            RoadBuildingCard card = pendingRoadCard;
            Path first  = geomPath.get(pendingRoadPaths.get(0));
            Path second = geomPath.get(pendingRoadPaths.get(1));
            pendingRoadCard = null;
            pendingRoadPaths.clear();
            card.setSelectedPath(first, second);
            try {
                engine.playCard(card);
                engine.updateStandings();
                AudioEngine.getInstance().playSfx(SfxEvent.BUILD);
                addLog(current().getName() + " memainkan " + card.getCardName() + ".");
            } catch (RuntimeException ex) {
                addLog("Gagal memainkan kartu: " + ex.getMessage());
            }
        }
        return chosen;
    }

    private boolean connectsToPendingRoadPath(Path path) {
        for (int idx : pendingRoadPaths) {
            Path chosen = geomPath.get(idx);
            if (chosen != null && sharesEndpoint(path, chosen)) return true;
        }
        return false;
    }

    private boolean sharesEndpoint(Path a, Path b) {
        Intersection a1 = a.getIntersectionA(), a2 = a.getIntersectionB();
        Intersection b1 = b.getIntersectionA(), b2 = b.getIntersectionB();
        return a1 == b1 || a1 == b2 || a2 == b1 || a2 == b2;
    }

    @Override
    public void buyExperimentCard() {
        try {
            engine.drawExperimentCard();
            engine.updateStandings();
            addLog(current().getName() + " membeli Kartu Temuan Dr. Neroifa.");
        } catch (CardDeckEmptyException ex) {
            addLog("Gagal membeli kartu: deck Kartu Temuan sudah habis.");
            throw new IllegalStateException("Deck Kartu Temuan sudah habis.");
        } catch (RuntimeException ex) {
            addLog("Gagal membeli kartu: " + ex.getMessage());
            throw ex;
        }
    }

    @Override
    public Map<String, Integer> getBankResources() {
        Map<String, Integer> map = new LinkedHashMap<>();
        Bank bank = engine.getState().getBank();
        for (ResourceType type : RES_ORDER) {
            map.put(type.name(), bank.getAvailable(type));
        }
        return map;
    }

    // ── Discard (dadu 7) ──────────────────────────────────────────────────

    @Override
    public DiscardStateDTO getDiscardState() {
        Player p = discardQueue.isEmpty() ? current() : discardQueue.get(0);
        int total = totalResources(p);
        int required = total > HAND_LIMIT ? total / 2 : 0;
        return new DiscardStateDTO(p.getName(), HAND_LIMIT, total, required, resourceMap(p));
    }

    @Override
    public void discardResources(Map<String, Integer> selectedResources) {
        if (discardQueue.isEmpty()) return;
        Player p = discardQueue.get(0);
        discardChoices.put(p, bundleFromMap(selectedResources));
        discardQueue.remove(0);
        int discarded = selectedResources.values().stream().mapToInt(v -> v == null ? 0 : v).sum();
        addLog(p.getName() + " membuang " + discarded + " sumber daya.");
        if (discardQueue.isEmpty()) {
            try {
                engine.applyDiscards(discardChoices);   // → fase ROBBER_MOVE
            } catch (RuntimeException ex) {
                addLog("Gagal memproses pembuangan: " + ex.getMessage());
            }
        }
    }

    // ── Robber / steal ────────────────────────────────────────────────────

    // Pemain yang melempar 7 (atau memainkan Kartu Penjaga) memilih sendiri petak tujuan.
    @Override
    public void moveRobber(int coordX, int coordY) {
        Board board = engine.getState().getBoard();
        Tile target = board.getTile(new HexCoordinate(coordX, coordY));
        if (target == null || target == board.getRobberTile()) {
            return; // bukan petak valid / tidak boleh tetap di petak yang sama
        }
        pendingRobberCoord = target.getHexCoordinate();
        addLog(current().getName() + " memindahkan Nimon Ungu.");
    }

    @Override
    public List<StealTargetDTO> getStealTargets() {
        // Berlaku untuk pemindahan Nimon Ungu setelah dadu 7 (fase ROBBER_MOVE) maupun saat
        // memainkan Kartu Penjaga (pendingKnightCard) di fase Trade & Build.
        boolean knightFlow = pendingKnightCard != null;
        if (pendingRobberCoord == null
                || (engine.getPhase() != TurnPhase.ROBBER_MOVE && !knightFlow)) {
            return Collections.emptyList();
        }
        List<StealTargetDTO> result = new ArrayList<>();
        for (Player victim : engine.getStealTargets(pendingRobberCoord)) {
            int idx = allPlayers().indexOf(victim);
            result.add(new StealTargetDTO(idx, victim.getName(), getPlayerColor(victim), totalResources(victim)));
        }
        return result;
    }

    @Override
    public void stealResourceFrom(int targetPlayerIndex) {
        if (pendingKnightCard != null) {
            resolveKnightSteal(targetPlayerIndex);
            return;
        }
        if (pendingRobberCoord == null) return;
        List<Player> all = allPlayers();
        // Korban dipilih pemain, tapi KARTU yang dicuri tetap acak (di backend resourceManager.steal).
        Player victim = (targetPlayerIndex >= 0 && targetPlayerIndex < all.size())
            ? all.get(targetPlayerIndex) : null;
        try {
            ResourceType stolen = engine.moveRobberAndSteal(pendingRobberCoord, victim);
            if (victim != null && stolen != null) {
                addLog(current().getName() + " mencuri 1 " + stolen + " dari " + victim.getName() + ".");
            } else {
                addLog("Nimon Ungu dipindahkan tanpa pencurian.");
            }
        } catch (RuntimeException ex) {
            addLog("Gagal mencuri: " + ex.getMessage());
        } finally {
            pendingRobberCoord = null;
        }
    }

    private void resolveKnightSteal(int targetPlayerIndex) {
        KnightCard knight = pendingKnightCard;
        HexCoordinate coord = pendingRobberCoord;
        pendingKnightCard = null;
        pendingRobberCoord = null;
        if (knight == null || coord == null) return;
        Tile tile = engine.getState().getBoard().getTile(coord);
        knight.setSelectedTile(tile);
        List<Player> all = allPlayers();
        Player victim = (targetPlayerIndex >= 0 && targetPlayerIndex < all.size())
            ? all.get(targetPlayerIndex) : null;
        try {
            engine.playCard(knight, victim != null ? victim : current());
            engine.updateStandings();
            if (victim != null) {
                addLog(current().getName() + " memainkan Kartu Penjaga dan mencuri 1 kartu dari " + victim.getName() + ".");
            } else {
                addLog(current().getName() + " memainkan Kartu Penjaga dan memindahkan Nimon Ungu.");
            }
        } catch (RuntimeException ex) {
            addLog("Gagal memainkan Kartu Penjaga: " + ex.getMessage());
        }
    }

    // ── Turn transition ───────────────────────────────────────────────────

    @Override
    public TurnTransitionDTO getTurnTransition() {
        Player next = current();
        return new TurnTransitionDTO(previousPlayerName, next.getName(), getPlayerColor(next), turnNumber);
    }

    // ── Trade ─────────────────────────────────────────────────────────────

    @Override
    public TradeStateDTO getTradeState() {
        List<TradePlayerDTO> others = new ArrayList<>();
        for (Player p : allPlayers()) {
            if (p == current()) continue;
            others.add(new TradePlayerDTO(
                p.getName(),
                getPlayerColor(p),
                resourceMap(p),
                totalResources(p) > 0,
                engine != null && engine.isBotPlayer(p)));
        }
        return new TradeStateDTO(resourceMap(current()), others, maritimeRates(current()));
    }

    @Override
    public boolean submitTrade(TradeOfferDTO offer) {
        try {
            if (offer.targetPlayer() == null || offer.targetPlayer().isBlank()) {
                ResourceType offered = firstNonZero(offer.offered());
                ResourceType requested = firstNonZero(offer.requested());
                if (offered == null || requested == null) return false;
                engine.maritimeTrade(offered, offer.offered().getOrDefault(offered.name(), 0), requested);
                addLog(current().getName() + " perdagangan bank: "
                    + offer.offered().getOrDefault(offered.name(), 0) + " " + offered
                    + " -> 1 " + requested + ".");
            } else {
                Player target = findPlayer(offer.targetPlayer());
                if (target == null) return false;
                engine.domesticTrade(target, toResourceMap(offer.offered()), toResourceMap(offer.requested()));
                addLog(current().getName() + " perdagangan dengan " + target.getName()
                    + ": beri " + resourceSummary(offer.offered())
                    + ", terima " + resourceSummary(offer.requested()) + ".");
            }
            return true;
        } catch (RuntimeException ex) {
            addLog("Perdagangan gagal: " + ex.getMessage());
            return false;
        }
    }

    @Override
    public boolean checkEligibility(String targetPlayerName, TradeOfferDTO offer) {
        Player target = findPlayer(targetPlayerName);
        if (target == null) return false;
        Map<ResourceType, Integer> offered = toResourceMap(offer.offered());
        Map<ResourceType, Integer> requested = toResourceMap(offer.requested());
        if (!isValidDomesticOffer(offered, requested)) return false;
        if (!canAfford(current(), offered) || !canAfford(target, requested)) return false;
        if (!engine.getEligibleTradeTargets(requested).contains(target)) return false;
        if (engine.isBotPlayer(target)) {
            return botAcceptsTrade(target, offered, requested);
        }
        return true;
    }

    @Override
    public boolean respondToOffer(TradeResponseDTO response) {
        // Mode hotseat: eksekusi terjadi langsung saat submitTrade, jadi respons cukup dikonfirmasi.
        if (response != null && response.action() != null && !response.action().isBlank()) {
            String action = response.action();
            if ("REJECT".equalsIgnoreCase(action)) {
                addLog("Penawaran perdagangan ditolak.");
            } else if ("ACCEPT".equalsIgnoreCase(action)) {
                addLog("Penawaran perdagangan diterima.");
            } else if ("COUNTER".equalsIgnoreCase(action)) {
                addLog("Counter offer perdagangan diajukan.");
            } else {
                addLog("Respons perdagangan: " + action + ".");
            }
        }
        return true;
    }

    @Override
    public BotTradeOfferDTO getPendingBotTradeOffer() {
        if (pendingBotTradeOffer == null) {
            return null;
        }
        Player bot = current();
        Player target = pendingBotTradeOffer.getTargetPlayer();
        return new BotTradeOfferDTO(
            bot.getName(),
            getPlayerColor(bot),
            target.getName(),
            getPlayerColor(target),
            stringResourceMap(pendingBotTradeOffer.getOfferedResources()),
            stringResourceMap(pendingBotTradeOffer.getRequestedResources())
        );
    }

    @Override
    public boolean respondToBotTradeOffer(boolean accepted) {
        if (pendingBotTradeOffer == null) {
            return false;
        }
        BotTradeOfferException offer = pendingBotTradeOffer;
        pendingBotTradeOffer = null;
        if (!accepted) {
            addLog(offer.getTargetPlayer().getName() + " menolak tawaran trade dari " + current().getName() + ".");
            return true;
        }

        try {
            engine.confirmBotDomesticTrade(
                offer.getTargetPlayer(),
                offer.getOfferedResources(),
                offer.getRequestedResources()
            );
            addLog(current().getName() + " melakukan perdagangan dengan " + offer.getTargetPlayer().getName() + ".");
            return true;
        } catch (RuntimeException ex) {
            addLog("Perdagangan bot gagal: " + ex.getMessage());
            return false;
        }
    }

    @Override
    public boolean respondToBotTradeCounter(TradeOfferDTO counterFromHuman) {
        if (pendingBotTradeOffer == null) return false;
        Player humanPlayer = findPlayer(counterFromHuman.targetPlayer());
        if (humanPlayer == null) { pendingBotTradeOffer = null; return false; }

        pendingBotTradeOffer = null;

        // counterFromHuman: offered = apa yang human beri ke bot, requested = apa yang human minta dari bot
        Map<ResourceType, Integer> botReceives = toResourceMap(counterFromHuman.offered());
        Map<ResourceType, Integer> botGives    = toResourceMap(counterFromHuman.requested());

        if (!canAfford(current(), botGives)) {
            addLog(current().getName() + " tidak punya cukup resource untuk counter dari " + humanPlayer.getName() + ".");
            return false;
        }
        if (!botAcceptsTrade(current(), botReceives, botGives)) {
            addLog(current().getName() + " menolak counter offer dari " + humanPlayer.getName() + ".");
            return false;
        }
        try {
            engine.confirmBotDomesticTrade(humanPlayer, botGives, botReceives);
            addLog(current().getName() + " menerima counter offer dari " + humanPlayer.getName() + ".");
            return true;
        } catch (RuntimeException ex) {
            addLog("Counter trade gagal: " + ex.getMessage());
            return false;
        }
    }

    @Override
    public void continueBotTurn() {
        if (engine == null || !engine.isBotPlayer(current()) || engine.getPhase() != TurnPhase.TRADE_BUILD) {
            return;
        }
        Player bot = current();
        try {
            engine.continueBotTurnIfNeeded();
            turnNumber++;
            addLog(bot.getName() + " (Bot) menyelesaikan giliran.");
        } catch (BotTradeOfferException offer) {
            pendingBotTradeOffer = offer;
            addLog(bot.getName() + " (Bot) menawarkan perdagangan ke " + offer.getTargetPlayer().getName() + ".");
        }
    }

    // ── Plugins & persistence ─────────────────────────────────────────────

    @Override
    public List<PluginStatusDTO> getLoadedPlugins() {
        return List.copyOf(loadedPlugins);
    }

    @Override
    public PluginStatusDTO loadExperimentCardPlugin(String jarPath) {
        if (jarPath == null || jarPath.isBlank()) {
            throw new IllegalArgumentException("Path plugin tidak boleh kosong");
        }
        java.nio.file.Path path = java.nio.file.Path.of(jarPath);
        List<ExperimentCard> cards;
        try {
            cards = PluginLoader.loadJar(path);
        } catch (RuntimeException ex) {
            addLog("Gagal memuat plugin kartu " + path.getFileName() + ": " + ex.getMessage());
            throw ex;
        }
        PluginStatusDTO status = new PluginStatusDTO(
            path.getFileName().toString(), path.toAbsolutePath().toString(), cards.size(), "Loaded");
        loadedPlugins.add(status);
        addLog("Plugin kartu dimuat: " + status.fileName() + " (" + status.loadedCardCount() + " kartu).");
        return status;
    }

    @Override
    public String saveCurrentGame(String filePath) {
        if (filePath == null || filePath.isBlank()) {
            throw new IllegalArgumentException("Path simpan tidak boleh kosong");
        }
        java.nio.file.Path path = java.nio.file.Path.of(filePath).toAbsolutePath();
        try {
            saveManager.save(engine, path);
            patchSaveWithBotInfo(path);
        } catch (IOException e) {
            addLog("Gagal menyimpan permainan ke " + path.getFileName() + ": " + e.getMessage());
            throw new IllegalStateException("Gagal menyimpan permainan", e);
        }
        addLog("Permainan disimpan ke " + path.getFileName() + ".");
        return path.toString();
    }

    @Override
    public String loadSavedGame(String filePath) {
        if (filePath == null || filePath.isBlank()) {
            throw new IllegalArgumentException("Path muat tidak boleh kosong");
        }
        java.nio.file.Path path = java.nio.file.Path.of(filePath).toAbsolutePath();
        try {
            engine = gameLoader.loadEngine(path);
        } catch (IOException e) {
            addLog("Gagal memuat permainan dari " + path.getFileName() + ": " + e.getMessage());
            throw new IllegalStateException("Gagal memuat permainan", e);
        }
        engine.getTurnManager().setOnTimeout(() -> {});
        buildGeometry();
        logbook.clear();
        pendingSetupIntersection = null;
        pendingBotTradeOffer = null;
        pendingRobberCoord = null;
        discardQueue.clear();
        discardChoices.clear();
        gameStartMillis = System.currentTimeMillis();
        previousPlayerName = engine.getCurrentPlayer().getName();
        turnNumber = 1;
        restoreDiscardQueueIfNeeded();
        reRegisterBotsFromSave(path);
        addLog("Permainan dimuat dari " + path.getFileName() + ".");
        return path.toString();
    }

    // ── Victory & result ──────────────────────────────────────────────────

    @Override
    public VictoryDeclarationDTO getVictoryDeclaration() {
        Player p = current();
        int total = engine.getScore(p);
        if (total < ScoreManager.WINNING_SCORE) {
            return null;
        }
        int publicPoints = engine.getScoreManager().calculatePublicScore(p, engine.getState().getBoard());
        int secretPoints = Math.max(0, total - publicPoints);
        List<SecretCardDTO> secrets = new ArrayList<>();
        for (ExperimentCard c : handOf(p)) {
            int vp = c instanceof VictoryPointCard ? 1 : 0;
            secrets.add(new SecretCardDTO(c.getCardName(), c.getDescription(), secretTypeOf(c), vp));
        }
        return new VictoryDeclarationDTO(p.getName(), total, publicPoints, secretPoints, secrets);
    }

    @Override
    public void declareVictory() {
        Player winner = current();
        engine.getState().declareWinner(winner);
        engine.getTurnManager().setPhase(TurnPhase.GAME_OVER);
        engine.getTurnManager().getTimer().shutdown();
        addLog(winner.getName() + " mendeklarasikan kemenangan!");
    }

    @Override
    public GameResultDTO getGameResult() {
        Player winner = engine.getWinner();
        if (winner == null) {
            winner = highestScorer();
        }
        List<PlayerResultDTO> results = new ArrayList<>();
        for (Player p : allPlayers()) {
            results.add(new PlayerResultDTO(
                p.getName(), getPlayerColor(p),
                countBuildings(p, "Watch Post"),
                countBuildings(p, "Laboratorium"),
                countSpecialCards(p),
                countSecretPoints(p),
                engine.getScore(p),
                p == winner));
        }
        int seconds = gameStartMillis < 0 ? 0 : (int) ((System.currentTimeMillis() - gameStartMillis) / 1000);
        return new GameResultDTO(winner != null ? winner.getName() : "-", seconds, results);
    }

    // ── Auto-pemilihan efek Kartu Penjaga (Knight) ────────────────────────

    private ResourceType chooseMonopolyResource() {
        ResourceType best = ResourceType.WOOD;
        int bestTotal = -1;
        for (ResourceType type : RES_ORDER) {
            int total = 0;
            for (Player p : allPlayers()) {
                if (p != current()) total += p.getResourceCount(type);
            }
            if (total > bestTotal) {
                bestTotal = total;
                best = type;
            }
        }
        return best;
    }

    // ── Placement helpers ─────────────────────────────────────────────────

    private boolean canAffordPipe(Player player) {
        return player.getResourceCount(ResourceType.WOOD) >= 1
            && player.getResourceCount(ResourceType.BRICK) >= 1;
    }

    private boolean canAffordWatchPost(Player player) {
        return player.getResourceCount(ResourceType.WOOD) >= 1
            && player.getResourceCount(ResourceType.BRICK) >= 1
            && player.getResourceCount(ResourceType.BANANA) >= 1
            && player.getResourceCount(ResourceType.WHEAT) >= 1;
    }

    private boolean canAffordLab(Player player) {
        return player.getResourceCount(ResourceType.IRON) >= 3
            && player.getResourceCount(ResourceType.WHEAT) >= 2;
    }

    private boolean hasRemaining(Player player, BuildingType type) {
        if (!(player instanceof PlayerState ps)) return true;
        return ps.getRemaining(type) > 0;
    }

    // Sisa stok bangunan tipe tertentu yang masih bisa dibangun pemain.
    private int remainingSupply(Player player, BuildingType type) {
        if (!(player instanceof PlayerState ps)) return 0;
        return ps.getRemaining(type);
    }

    private boolean hasAdjacentBuilding(Intersection intersection) {
        for (Intersection adj : intersection.getAdjIntersection()) {
            if (adj != null && adj.getBuilding() != null) return true;
        }
        return false;
    }

    private boolean hasConnectedPipe(Intersection intersection, Player player) {
        for (Path path : intersection.getAdjPath()) {
            if (path.getPipe() != null && path.getPipe().getOwner() == player) return true;
        }
        return false;
    }

    private boolean isConnectedToPlayerNetwork(Path path, Player player) {
        return isEndpointConnected(path.getIntersectionA(), player)
            || isEndpointConnected(path.getIntersectionB(), player);
    }

    private boolean isEndpointConnected(Intersection endpoint, Player player) {
        Building building = endpoint.getBuilding();
        if (building != null && building.getOwner() == player) return true;
        for (Path adj : endpoint.getAdjPath()) {
            if (adj.getPipe() != null && adj.getPipe().getOwner() == player) return true;
        }
        return false;
    }

    // ── Player / resource helpers ────────────────────────────────────────

    private Player current() {
        return engine.getCurrentPlayer();
    }

    private List<Player> allPlayers() {
        return engine.getState().getAllPlayers();
    }

    private String getPlayerColor(Player target) {
        if (target == null) return null;
        List<Player> all = allPlayers();
        for (int i = 0; i < all.size(); i++) {
            if (all.get(i) == target) {
                return colorIndexTable.getOrDefault(i, colorIndexTable.get(0));
            }
        }
        return colorIndexTable.get(0);
    }

    private List<ExperimentCard> handOf(Player p) {
        return p instanceof PlayerState ps ? ps.getCards() : Collections.emptyList();
    }

    private int totalResources(Player p) {
        int total = 0;
        for (ResourceType type : RES_ORDER) {
            total += p.getResourceCount(type);
        }
        return total;
    }

    private boolean botAcceptsTrade(
            Player bot,
            Map<ResourceType, Integer> offeredToBot,
            Map<ResourceType, Integer> requestedFromBot
    ) {
        Map<ResourceType, Integer> target = botTradeTarget(bot);
        int receivedValue = bundleValue(bot, offeredToBot, target, true);
        int lostValue = bundleValue(bot, requestedFromBot, target, false);
        String strategyName = engine.getBotStrategyName(bot);
        int acceptanceMargin = strategyName != null && strategyName.contains("Aggressive") ? 2 : 1;
        return receivedValue >= lostValue + acceptanceMargin;
    }

    private Map<ResourceType, Integer> botTradeTarget(Player bot) {
        String strategyName = engine.getBotStrategyName(bot);
        if (strategyName != null && strategyName.contains("Aggressive")) {
            return requirements(0, 0, 1, 1, 1);
        }

        if (hasUpgradeableWatchPost(bot)) {
            return requirements(0, 0, 2, 3, 0);
        }
        if (hasBuildableWatchPostSpot(bot)) {
            return requirements(1, 1, 1, 0, 1);
        }
        if (hasBuildablePipeSpot(bot)) {
            return requirements(1, 1, 0, 0, 0);
        }
        return requirements(0, 0, 1, 1, 1);
    }

    private int bundleValue(
            Player player,
            Map<ResourceType, Integer> bundle,
            Map<ResourceType, Integer> target,
            boolean receiving
    ) {
        int value = 0;
        for (Map.Entry<ResourceType, Integer> entry : bundle.entrySet()) {
            ResourceType resource = entry.getKey();
            int amount = entry.getValue();
            int currentCount = player.getResourceCount(resource);
            int requiredCount = target.getOrDefault(resource, 0);
            for (int i = 0; i < amount; i++) {
                int referenceCount = receiving ? currentCount + i : currentCount - i - 1;
                value += resourceUnitValue(referenceCount, requiredCount);
            }
        }
        return value;
    }

    private int resourceUnitValue(int countAfterUnit, int requiredCount) {
        if (countAfterUnit < requiredCount) {
            return 10 + (requiredCount - countAfterUnit);
        }
        if (countAfterUnit == requiredCount) {
            return 6;
        }
        if (countAfterUnit <= requiredCount + 2) {
            return 3;
        }
        return 1;
    }

    private boolean hasUpgradeableWatchPost(Player player) {
        for (Intersection inter : engine.getState().getBoard().getIntersections()) {
            Building building = inter.getBuilding();
            if (building != null
                    && building.getOwner() == player
                    && "Watch Post".equals(building.getBuildingName())) {
                return true;
            }
        }
        return false;
    }

    private boolean hasBuildableWatchPostSpot(Player player) {
        for (Intersection inter : engine.getState().getBoard().getIntersections()) {
            if (inter.getBuilding() == null
                    && !hasAdjacentBuilding(inter)
                    && hasConnectedPipe(inter, player)) {
                return true;
            }
        }
        return false;
    }

    private boolean hasBuildablePipeSpot(Player player) {
        for (Path path : engine.getState().getBoard().getPaths()) {
            if (path.getPipe() == null && isConnectedToPlayerNetwork(path, player)) {
                return true;
            }
        }
        return false;
    }

    private boolean isValidDomesticOffer(
            Map<ResourceType, Integer> offered,
            Map<ResourceType, Integer> requested
    ) {
        if (offered == null || requested == null || offered.isEmpty() || requested.isEmpty()) {
            return false;
        }
        for (ResourceType resource : offered.keySet()) {
            if (requested.containsKey(resource)) {
                return false;
            }
        }
        return true;
    }

    private boolean canAfford(Player player, Map<ResourceType, Integer> resources) {
        if (player == null || resources == null) {
            return false;
        }
        for (Map.Entry<ResourceType, Integer> entry : resources.entrySet()) {
            if (player.getResourceCount(entry.getKey()) < entry.getValue()) {
                return false;
            }
        }
        return true;
    }

    private Map<ResourceType, Integer> requirements(int wood, int brick, int wheat, int iron, int banana) {
        Map<ResourceType, Integer> map = new LinkedHashMap<>();
        putPositive(map, ResourceType.WOOD, wood);
        putPositive(map, ResourceType.BRICK, brick);
        putPositive(map, ResourceType.WHEAT, wheat);
        putPositive(map, ResourceType.IRON, iron);
        putPositive(map, ResourceType.BANANA, banana);
        return map;
    }

    private void putPositive(Map<ResourceType, Integer> map, ResourceType resource, int amount) {
        if (amount > 0) {
            map.put(resource, amount);
        }
    }

    private Map<String, Integer> resourceMap(Player p) {
        Map<String, Integer> map = new LinkedHashMap<>();
        for (ResourceType type : RES_ORDER) {
            map.put(type.name(), p.getResourceCount(type));
        }
        return map;
    }

    private Map<String, Integer> stringResourceMap(Map<ResourceType, Integer> resources) {
        Map<String, Integer> map = new LinkedHashMap<>();
        if (resources == null) {
            return map;
        }
        for (ResourceType type : RES_ORDER) {
            int amount = resources.getOrDefault(type, 0);
            if (amount > 0) {
                map.put(type.name(), amount);
            }
        }
        return map;
    }

    private Map<Player, Map<String, Integer>> resourceSnapshot() {
        Map<Player, Map<String, Integer>> snapshot = new LinkedHashMap<>();
        for (Player player : allPlayers()) {
            snapshot.put(player, resourceMap(player));
        }
        return snapshot;
    }

    private void addResourceDeltaLogs(Map<Player, Map<String, Integer>> before, String action) {
        if (before == null || before.isEmpty()) return;
        for (Player player : allPlayers()) {
            Map<String, Integer> previous = before.get(player);
            if (previous == null) continue;
            String delta = positiveResourceDelta(previous, resourceMap(player));
            if (!"-".equals(delta)) {
                addLog(player.getName() + " " + action + ": " + delta + ".");
            }
        }
    }

    private String positiveResourceDelta(Map<String, Integer> before, Map<String, Integer> after) {
        List<String> parts = new ArrayList<>();
        for (ResourceType type : RES_ORDER) {
            int delta = after.getOrDefault(type.name(), 0) - before.getOrDefault(type.name(), 0);
            if (delta > 0) {
                parts.add(delta + " " + type);
            }
        }
        return parts.isEmpty() ? "-" : String.join(", ", parts);
    }

    private int countBuildings(Player p, String buildingName) {
        int count = 0;
        for (Intersection inter : engine.getState().getBoard().getIntersections()) {
            Building b = inter.getBuilding();
            if (b != null && b.getOwner() == p && buildingName.equals(b.getBuildingName())) {
                count++;
            }
        }
        return count;
    }

    private int countPipes(Player p) {
        int count = 0;
        for (Path path : engine.getState().getBoard().getPaths()) {
            if (path.getPipe() != null && path.getPipe().getOwner() == p) count++;
        }
        return count;
    }

    private int countSpecialCards(Player p) {
        int count = 0;
        if (engine.getScoreManager().getLongestRoadHolder() == p) {
            count++;
        }
        if (engine.getScoreManager().getLargestArmyHolder() == p) {
            count++;
        }
        return count;
    }

    private int countSecretPoints(Player p) {
        int count = 0;
        for (ExperimentCard c : handOf(p)) {
            if (c instanceof VictoryPointCard) count++;
        }
        return count;
    }

    private Player highestScorer() {
        Player best = null;
        int bestScore = Integer.MIN_VALUE;
        for (Player p : allPlayers()) {
            int s = engine.getScore(p);
            if (s > bestScore) {
                bestScore = s;
                best = p;
            }
        }
        return best;
    }

    private Player findPlayer(String name) {
        for (Player p : allPlayers()) {
            if (p.getName().equals(name)) return p;
        }
        return null;
    }

    private Map<ResourceType, Integer> toResourceMap(Map<String, Integer> raw) {
        Map<ResourceType, Integer> map = new LinkedHashMap<>();
        if (raw == null) return map;
        for (Map.Entry<String, Integer> e : raw.entrySet()) {
            int v = e.getValue() == null ? 0 : e.getValue();
            if (v > 0) {
                map.put(ResourceType.valueOf(e.getKey()), v);
            }
        }
        return map;
    }

    private ResourceBundle bundleFromMap(Map<String, Integer> raw) {
        ResourceBundle.Builder builder = new ResourceBundle.Builder();
        if (raw != null) {
            for (Map.Entry<String, Integer> e : raw.entrySet()) {
                int v = e.getValue() == null ? 0 : e.getValue();
                if (v > 0) {
                    builder.add(ResourceType.valueOf(e.getKey()), v);
                }
            }
        }
        return builder.build();
    }

    private ResourceType firstNonZero(Map<String, Integer> raw) {
        if (raw == null) return null;
        for (ResourceType type : RES_ORDER) {
            if (raw.getOrDefault(type.name(), 0) > 0) return type;
        }
        return null;
    }

    private String resourceSummary(Map<String, Integer> raw) {
        if (raw == null || raw.isEmpty()) return "-";
        List<String> parts = new ArrayList<>();
        for (ResourceType type : RES_ORDER) {
            int amount = raw.getOrDefault(type.name(), 0);
            if (amount > 0) {
                parts.add(amount + " " + type);
            }
        }
        return parts.isEmpty() ? "-" : String.join(", ", parts);
    }

    private Map<String, Integer> maritimeRates(Player p) {
        Map<String, Integer> rates = new LinkedHashMap<>();
        for (ResourceType type : RES_ORDER) {
            rates.put(type.name(), 4);
        }
        for (Harbor harbor : engine.getState().getBoard().getHarbors()) {
            if (!harbor.canBeUsedBy(p)) continue;
            HarborType type = harbor.getType();
            if (type.isGeneric()) {
                for (ResourceType r : RES_ORDER) {
                    rates.merge(r.name(), 3, Math::min);
                }
            } else if (type.getResource() != null) {
                rates.merge(type.getResource().name(), type.getRatio(), Math::min);
            }
        }
        return rates;
    }

    // ── Static helpers ────────────────────────────────────────────────────

    private CardDeck<ExperimentCard> buildDeck() {
        Stack<ExperimentCard> cards = new Stack<>();
        for (int i = 0; i < 14; i++) cards.push(new KnightCard());
        for (int i = 0; i < 5; i++) cards.push(new VictoryPointCard());
        for (int i = 0; i < 2; i++) cards.push(new RoadBuildingCard());
        for (int i = 0; i < 2; i++) cards.push(new MonopolyCard());
        CardDeck<ExperimentCard> deck = new CardDeck<>(cards, cards.size());
        deck.shuffle();
        return deck;
    }

    private String categoryOf(ExperimentCard card) {
        if (card instanceof KnightCard) return "GUARDIAN";
        if (card instanceof MonopolyCard) return "MONOPOLY";
        if (card instanceof RoadBuildingCard) return "ROAD_BUILDING";
        if (card instanceof VictoryPointCard) return "VICTORY_POINT";
        return "INNOVATION";
    }

    private String secretTypeOf(ExperimentCard card) {
        if (card instanceof KnightCard) return "KNIGHT";
        if (card instanceof VictoryPointCard) return "VICTORY_POINT";
        return "PROGRESS";
    }

    private void addLog(String entry) {
        logbook.add(0, labelLogEntry(entry));
        while (logbook.size() > 12) {
            logbook.remove(logbook.size() - 1);
        }
    }

    private String labelLogEntry(String entry) {
        String safe = entry == null ? "" : entry.trim();
        if (safe.matches("^\\[[A-Z_]+\\].*")) {
            return safe;
        }
        return "[" + logLabelOf(safe) + "] " + safe;
    }

    private String logLabelOf(String entry) {
        String text = entry.toLowerCase();
        if (text.contains("gagal") || text.contains("habis")) return "ERROR";
        if (text.contains("menang") || text.contains("kemenangan")) return "VICTORY";
        if (text.contains("perdagangan") || text.contains("counter offer")) return "TRADE";
        if (text.contains("setup")) return "SETUP";
        if (text.contains("dadu") || text.contains("melempar")) return "DICE";
        if (text.contains("produksi") || text.contains("resource awal") || text.contains("menerima")) return "RESOURCE";
        if (text.contains("plugin")) return "PLUGIN";
        if (text.contains("membangun") || text.contains("menempatkan") || text.contains("laboratorium")
                || text.contains("pipa") || text.contains("pos pantau")) return "BUILD";
        if (text.contains("kartu") || text.contains("temuan")) return "CARD";
        if (text.contains("nimon")) return "ROBBER";
        if (text.contains("mencuri")) return "STEAL";
        if (text.contains("membuang") || text.contains("discard")) return "DISCARD";
        if (text.contains("disimpan") || text.contains("menyimpan")) return "SAVE";
        if (text.contains("dimuat") || text.contains("memuat")) return "LOAD";
        if (text.contains("map")) return "MAP";
        if (text.contains("bot")) return "BOT";
        if (text.contains("giliran")) return "TURN";
        return "GAME";
    }
}
