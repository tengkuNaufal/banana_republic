package org.banana_republic.gui.bridge;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.Stack;

import org.banana_republic.audio.AudioEngine;
import org.banana_republic.audio.SfxEvent;
import org.banana_republic.board.building.BuildingSupply;
import org.banana_republic.board.map.StandardMapGenerator;
import org.banana_republic.card.CardDeck;
import org.banana_republic.card.ExperimentCard;
import org.banana_republic.core.GameEngine;
import org.banana_republic.core.GameStorage;
import org.banana_republic.core.PlayerStrategy;
import org.banana_republic.core.external.BotPluginLoader;
import org.banana_republic.core.external.GameLoader;
import org.banana_republic.core.external.PluginLoader;
import org.banana_republic.core.external.SaveManager;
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
import org.banana_republic.resource.BankStorage;

// Implementasi dummy GUIBridge — mengembalikan fake data.
// Digunakan selama pengembangan GUI sebelum backend siap.
// Menyimulasikan siklus fase sederhana, termasuk dialog kartu, discard, dan steal.
public class DummyGUIBridge implements GUIBridge {

    private static final String[] COLORS = {
        "#E84C2A", "#2A7FE8", "#E8C42A", "#2AE87F"
    };

    private static final HexLayout LAYOUT = new HexLayout(46.0, 280.0, 300.0);
    private static final double HARBOR_SEA_OFFSET = LAYOUT.size * 1.05;
    private static final int HAND_LIMIT = 7;

    private String phase = "ROLL_DICE";
    private long timerStartMillis = -1;
    private static final int TIMER_DURATION_SEC = 90;

    // Untuk simulasi TurnTransition
    private int    turnNumber         = 1;
    private String previousPlayerName = "Gro";
    private int    activePlayerIndex  = 0;
    private int    lastRollTotal      = 0;

    private static final String[] DUMMY_NAMES  = {"Kebin", "Stewart", "Gro"};
    private static final String[] DUMMY_COLORS = {"#E84C2A", "#2A7FE8", "#E8C42A"};
    private final List<PluginStatusDTO> loadedPlugins = new ArrayList<>();
    private GameEngine settingsEngine = createSettingsEngine();
    private final SaveManager saveManager = new SaveManager();
    private final GameLoader gameLoader = new GameLoader();

    private final List<Map<String, Integer>> resourceHands = new ArrayList<>();
    private final List<ExperimentCardDTO> experimentCards = new ArrayList<>();
    private final List<String> logbook = new ArrayList<>();

    public DummyGUIBridge() {
        resourceHands.add(resourceMap(4, 2, 1, 0, 2)); // 9 kartu agar discard dialog bisa dites saat dadu 7
        resourceHands.add(resourceMap(1, 0, 1, 1, 1));
        resourceHands.add(resourceMap(2, 1, 0, 1, 2));

        experimentCards.add(new ExperimentCardDTO(
            0,
            "KARTU PENJAGA",
            "GUARDIAN",
            "Pindahkan Nimon Ungu, lalu ambil 1 sumber daya dari pemain yang berdekatan.",
            true,
            false
        ));
        experimentCards.add(new ExperimentCardDTO(
            1,
            "KARTU INOVASI",
            "INNOVATION",
            "Ambil 2 sumber daya apa pun dari bank pusat secara gratis.",
            true,
            false
        ));
        experimentCards.add(new ExperimentCardDTO(
            2,
            "KARTU POIN PRESTASI RAHASIA",
            "VICTORY_POINT",
            "1 poin prestasi. Terungkap secara otomatis di akhir permainan.",
            false,
            true
        ));
        experimentCards.add(new ExperimentCardDTO(
            3,
            "KARTU MONOPOLI",
            "MONOPOLY",
            "Pilih satu jenis sumber daya dan ambil semuanya dari pemain lain.",
            true,
            false
        ));

        logbook.addAll(List.of(
            "Gro rolled an 8.",
            "Kebin received 2 Bananas and 1 Wood.",
            "Stewart traded 3 Bricks for 1 Ore.",
            "You built a Transport Pipe on the coast.",
            "Toto used a Guardian Card! The Purple Nimon moved."
        ));
    }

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

        if (config.botPluginPath() != null) {
            try {
                List<PlayerStrategy> strategies = BotPluginLoader.loadFromJar(
                    java.nio.file.Path.of(config.botPluginPath())
                );
                System.out.println("[DummyGUIBridge] Loaded " + strategies.size() + " bot strategy(ies)");

                // Buat map nama → strategi untuk lookup cepat
                java.util.Map<String, PlayerStrategy> byName = new java.util.LinkedHashMap<>();
                for (PlayerStrategy s : strategies) {
                    byName.put(s.getClass().getSimpleName(), s);
                }

                // Pasangkan strategi sesuai pilihan per player di lobby
                java.util.Map<Integer, String> selection = config.botStrategyNames();
                for (PlayerSlotDTO slot : config.players()) {
                    if (!slot.isBot()) continue;
                    String chosen = (selection != null) ? selection.get(slot.index()) : null;
                    PlayerStrategy strategy = (chosen != null && byName.containsKey(chosen))
                        ? byName.get(chosen)
                        : (!strategies.isEmpty() ? strategies.get(0) : null);
                    if (strategy != null) {
                        // real bridge: engine.registerBotStrategy(players.get(slot.index()), strategy)
                        System.out.println("[DummyGUIBridge] Slot \"" + slot.name()
                            + "\" → strategy: " + strategy.getClass().getSimpleName());
                    }
                }
            } catch (Exception e) {
                System.err.println("[DummyGUIBridge] Failed to load bot plugin: " + e.getMessage());
            }
        }
    }

    @Override
    public GameStateDTO getGameState() {
        List<TileRenderDTO>         tiles         = buildTiles();
        List<IntersectionRenderDTO> intersections = buildDummyIntersections(tiles);
        List<PathRenderDTO>         paths         = buildDummyPaths(tiles);
        List<HarborRenderDTO>       harbors       = buildHarbors(tiles);
        List<PlayerSummaryDTO>      players       = buildDummyPlayers();
        ActivePlayerDTO             active        = buildDummyActivePlayer();
        return new GameStateDTO(tiles, intersections, paths, harbors, players, active, List.copyOf(logbook),
            DUMMY_NAMES[0], DUMMY_NAMES[1]);
    }

    @Override
    public String getTurnPhase() {
        return phase;
    }

    @Override
    public boolean isCurrentPlayerBot() {
        return false;
    }

    public void runBotSetupPlacement() {
        // Dummy bridge has no real bot setup.
    }

    @Override
    public void runBotTurn() {
        // Dummy bridge has no real bot execution.
    }

    @Override
    public void pauseTimer() {
        System.out.println("[DummyGUIBridge] pauseTimer");
    }

    public void resumeTimer() {
        System.out.println("[DummyGUIBridge] resumeTimer");
    }

    public int getRemainingTimerSeconds() {
        if (timerStartMillis < 0) return TIMER_DURATION_SEC;
        long elapsedSec = (System.currentTimeMillis() - timerStartMillis) / 1000;
        return (int) Math.max(0, TIMER_DURATION_SEC - elapsedSec);
    }

    @Override
    public int rollDice(int d1, int d2) {
        System.out.println("[DummyGUIBridge] rollDice manual: " + d1 + "+" + d2);
        AudioEngine.getInstance().playSfx(SfxEvent.DICE_ROLL);
        int total = d1 + d2;
        lastRollTotal = total;
        addLog(DUMMY_NAMES[activePlayerIndex] + " rolled a " + total + ".");
        if (total == 7) {
            phase = "DISCARD";
            timerStartMillis = -1;
        } else {
            phase = "TRADE_BUILD";
            timerStartMillis = System.currentTimeMillis();
            grantDummyProduction(total);
        }
        return total;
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
        AudioEngine.getInstance().playSfx(SfxEvent.TURN_END);
        previousPlayerName = DUMMY_NAMES[activePlayerIndex % DUMMY_NAMES.length];
        activePlayerIndex  = (activePlayerIndex + 1) % DUMMY_NAMES.length;
        turnNumber++;
        phase = "ROLL_DICE";
        timerStartMillis = -1;
        addLog("Turn passed to " + DUMMY_NAMES[activePlayerIndex] + ".");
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
        AudioEngine.getInstance().playSfx(SfxEvent.BUILD);
        addLog(DUMMY_NAMES[activePlayerIndex] + " built a Transport Pipe.");
    }

    @Override
    public void buildWatchPost(int intersectionIndex) {
        System.out.println("[DummyGUIBridge] buildWatchPost at intersection " + intersectionIndex);
        AudioEngine.getInstance().playSfx(SfxEvent.BUILD);
        addLog(DUMMY_NAMES[activePlayerIndex] + " built a Watch Post.");
    }

    @Override
    public void buildLab(int intersectionIndex) {
        System.out.println("[DummyGUIBridge] buildLab at intersection " + intersectionIndex);
        AudioEngine.getInstance().playSfx(SfxEvent.BUILD);
        addLog(DUMMY_NAMES[activePlayerIndex] + " upgraded a Watch Post into a Lab.");
    }

    @Override
    public List<ExperimentCardDTO> getExperimentCards() {
        List<ExperimentCardDTO> cards = new ArrayList<>();
        for (int i = 0; i < experimentCards.size(); i++) {
            ExperimentCardDTO c = experimentCards.get(i);
            cards.add(new ExperimentCardDTO(i, c.name(), c.category(), c.description(), c.playable(), c.passive()));
        }
        return cards;
    }

    @Override
    public void playExperimentCard(int handIndex) {
        if (!"TRADE_BUILD".equals(phase)) {
            throw new IllegalStateException("Experiment cards can only be played during TRADE_BUILD phase");
        }
        if (handIndex < 0 || handIndex >= experimentCards.size()) {
            throw new IndexOutOfBoundsException("Card index is outside active hand");
        }
        ExperimentCardDTO card = experimentCards.get(handIndex);
        if (card.passive() || !card.playable()) {
            addLog(card.name() + " is passive and stays hidden until scoring.");
            return;
        }

        experimentCards.remove(handIndex);
        addLog(DUMMY_NAMES[activePlayerIndex] + " played " + card.name() + ".");

        if ("GUARDIAN".equals(card.category())) {
            phase = "ROBBER_MOVE";
            timerStartMillis = -1;
        } else if ("INNOVATION".equals(card.category())) {
            addResource(activeResources(), "WOOD", 1);
            addResource(activeResources(), "BANANA", 1);
            addLog("Innovation granted 1 Wood and 1 Banana.");
        } else if ("MONOPOLY".equals(card.category())) {
            int stolen = 0;
            for (int i = 0; i < resourceHands.size(); i++) {
                if (i == activePlayerIndex) continue;
                Map<String, Integer> hand = resourceHands.get(i);
                int amount = hand.getOrDefault("WOOD", 0);
                if (amount > 0) {
                    hand.put("WOOD", 0);
                    stolen += amount;
                }
            }
            if (stolen > 0) addResource(activeResources(), "WOOD", stolen);
            addLog("Monopoly collected " + stolen + " Wood from other players.");
        }
    }

    @Override
    public String beginExperimentCard(int handIndex) {
        // Dummy: tidak ada pemilihan interaktif di papan — langsung mainkan.
        playExperimentCard(handIndex);
        return null;
    }

    @Override
    public void cancelExperimentCard() {
        // Dummy: tidak ada state kartu yang menunggu pemilihan.
    }

    @Override
    public void setKnightTargetTile(int coordX, int coordY) {
        // Dummy: tidak ada papan nyata untuk memindahkan Nimon Ungu.
    }

    @Override
    public Set<Integer> getRoadBuildingValidPaths() {
        return Collections.emptySet();
    }

    @Override
    public int addRoadBuildingPath(int pathIndex) {
        return 0;
    }

    @Override
    public DiscardStateDTO getDiscardState() {
        Map<String, Integer> resources = new LinkedHashMap<>(activeResources());
        int total = totalResources(resources);
        int required = total > HAND_LIMIT ? total / 2 : 0;
        return new DiscardStateDTO(DUMMY_NAMES[activePlayerIndex], HAND_LIMIT, total, required, resources);
    }

    @Override
    public void discardResources(Map<String, Integer> selectedResources) {
        if (!"DISCARD".equals(phase)) {
            throw new IllegalStateException("Discard can only be confirmed during DISCARD phase");
        }
        DiscardStateDTO state = getDiscardState();
        int selectedTotal = selectedResources.values().stream().mapToInt(Integer::intValue).sum();
        if (selectedTotal != state.requiredDiscardCount()) {
            throw new IllegalArgumentException("Selected discard total must be " + state.requiredDiscardCount());
        }
        Map<String, Integer> hand = activeResources();
        for (Map.Entry<String, Integer> entry : selectedResources.entrySet()) {
            String type = entry.getKey();
            int amount = entry.getValue() == null ? 0 : entry.getValue();
            if (amount < 0 || amount > hand.getOrDefault(type, 0)) {
                throw new IllegalArgumentException("Invalid discard amount for " + type);
            }
        }
        for (Map.Entry<String, Integer> entry : selectedResources.entrySet()) {
            addResource(hand, entry.getKey(), -entry.getValue());
        }
        phase = "ROBBER_MOVE";
        addLog(DUMMY_NAMES[activePlayerIndex] + " discarded " + selectedTotal + " resources.");
    }

    @Override
    public void moveRobber(int coordX, int coordY) {
        System.out.println("[DummyGUIBridge] moveRobber to (" + coordX + "," + coordY + ")");
        addLog(DUMMY_NAMES[activePlayerIndex] + " moved Nimon Ungu to (" + coordX + ", " + coordY + ").");
    }

    @Override
    public void buyExperimentCard() {
        System.out.println("[DummyGUIBridge] buyExperimentCard");
        addLog(DUMMY_NAMES[activePlayerIndex] + " bought a Dr. Neroifa discovery card.");
    }

    @Override
    public Map<String, Integer> getBankResources() {
        return resourceMap(19, 19, 19, 19, 19);
    }

    @Override
    public List<StealTargetDTO> getStealTargets() {
        if (!"ROBBER_MOVE".equals(phase)) {
            return Collections.emptyList();
        }
        List<StealTargetDTO> targets = new ArrayList<>();
        for (int i = 0; i < DUMMY_NAMES.length; i++) {
            if (i == activePlayerIndex) continue;
            int total = totalResources(resourceHands.get(i));
            if (total > 0) {
                targets.add(new StealTargetDTO(i, DUMMY_NAMES[i], DUMMY_COLORS[i], total));
            }
        }
        return targets;
    }

    @Override
    public void stealResourceFrom(int targetPlayerIndex) {
        if (!"ROBBER_MOVE".equals(phase)) {
            throw new IllegalStateException("Steal can only be confirmed during ROBBER_MOVE phase");
        }
        AudioEngine.getInstance().playSfx(SfxEvent.STEAL);
        if (targetPlayerIndex >= 0) {
            if (targetPlayerIndex >= resourceHands.size() || targetPlayerIndex == activePlayerIndex) {
                throw new IllegalArgumentException("Invalid steal target");
            }
            String stolenType = firstAvailableResource(resourceHands.get(targetPlayerIndex));
            if (stolenType != null) {
                addResource(resourceHands.get(targetPlayerIndex), stolenType, -1);
                addResource(activeResources(), stolenType, 1);
                addLog(DUMMY_NAMES[activePlayerIndex] + " stole 1 " + stolenType + " from " + DUMMY_NAMES[targetPlayerIndex] + ".");
            }
        } else {
            addLog("No eligible player to steal from.");
        }
        phase = "TRADE_BUILD";
        timerStartMillis = System.currentTimeMillis();
    }

    @Override
    public TurnTransitionDTO getTurnTransition() {
        String nextName  = DUMMY_NAMES[activePlayerIndex % DUMMY_NAMES.length];
        String nextColor = DUMMY_COLORS[activePlayerIndex % DUMMY_COLORS.length];
        return new TurnTransitionDTO(previousPlayerName, nextName, nextColor, turnNumber);
    }

    @Override
    public TradeStateDTO getTradeState() {
        Map<String, Integer> activeRes = new java.util.LinkedHashMap<>();
        activeRes.put("WOOD",   4);
        activeRes.put("BRICK",  2);
        activeRes.put("WHEAT",  1);
        activeRes.put("IRON",   0);
        activeRes.put("BANANA", 3);

        Map<String, Integer> stewartRes = new java.util.LinkedHashMap<>();
        stewartRes.put("WOOD",   0);
        stewartRes.put("BRICK",  1);
        stewartRes.put("WHEAT",  3);
        stewartRes.put("IRON",   2);
        stewartRes.put("BANANA", 0);

        Map<String, Integer> groRes = new java.util.LinkedHashMap<>();
        groRes.put("WOOD",   2);
        groRes.put("BRICK",  0);
        groRes.put("WHEAT",  2);
        groRes.put("IRON",   3);
        groRes.put("BANANA", 1);

        List<TradePlayerDTO> players = List.of(
            new TradePlayerDTO("Stewart", "#2A7FE8", stewartRes, true, false),
            new TradePlayerDTO("Gro",     "#E8C42A", groRes,     true, true)
        );

        // Maritime rates: active player has a 2:1 Banana harbor and a 3:1 general harbor
        Map<String, Integer> rates = new java.util.LinkedHashMap<>();
        rates.put("WOOD",   3);
        rates.put("BRICK",  4);
        rates.put("WHEAT",  4);
        rates.put("IRON",   4);
        rates.put("BANANA", 2);

        return new TradeStateDTO(activeRes, players, rates);
    }

    @Override
    public boolean submitTrade(TradeOfferDTO offer) {
        System.out.println("[DummyGUIBridge] submitTrade: offered=" + offer.offered()
            + " requested=" + offer.requested() + " target=" + offer.targetPlayer());
        if (offer.targetPlayer() == null || offer.targetPlayer().isBlank()) {
            addLog(DUMMY_NAMES[activePlayerIndex] + " traded with the bank: "
                + resourceSummary(offer.offered()) + " -> " + resourceSummary(offer.requested()) + ".");
        } else {
            addLog(DUMMY_NAMES[activePlayerIndex] + " traded with " + offer.targetPlayer()
                + ": gave " + resourceSummary(offer.offered())
                + ", received " + resourceSummary(offer.requested()) + ".");
        }
        return true;
    }

    @Override
    public boolean checkEligibility(String targetPlayerName, TradeOfferDTO offer) {
        // Dummy: always eligible
        return true;
    }

    @Override
    public boolean respondToOffer(TradeResponseDTO response) {
        System.out.println("[DummyGUIBridge] respondToOffer: action=" + response.action()
            + " counter=" + response.counterOffer() + " request=" + response.counterRequest());
        String action = response.action();
        if ("REJECT".equalsIgnoreCase(action)) {
            addLog("Trade offer rejected.");
        } else if ("ACCEPT".equalsIgnoreCase(action)) {
            addLog("Trade offer accepted.");
        } else if ("COUNTER".equalsIgnoreCase(action)) {
            addLog("Trade counter offer sent.");
        } else {
            addLog("Trade response: " + action + ".");
        }
        return true;
    }

    @Override
    public BotTradeOfferDTO getPendingBotTradeOffer() {
        return null;
    }

    @Override
    public boolean respondToBotTradeOffer(boolean accepted) {
        return false;
    }

    @Override
    public boolean respondToBotTradeCounter(org.banana_republic.gui.dto.TradeOfferDTO counterFromHuman) {
        return false;
    }

    @Override
    public void continueBotTurn() {
        // Dummy bridge has no real bot execution.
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
        addLog("Card plugin loaded: " + status.fileName() + " (" + status.loadedCardCount() + " cards).");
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
        addLog("Game saved to " + path.getFileName() + ".");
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
        addLog("Game loaded from " + path.getFileName() + ".");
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
        addLog(DUMMY_NAMES[activePlayerIndex] + " declared victory.");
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
            String terrain = terrains[t[2]];
            int token = "DESERT".equals(terrain) ? 0 : t[3];
            tiles.add(new TileRenderDTO(t[0], t[1], terrain, token, t[4]==1, pxy[0], pxy[1]));
        }
        return tiles;
    }

    private List<HarborRenderDTO> buildHarbors(List<TileRenderDTO> tiles) {
        Object[][] raw = {
            { 0,-3, "GENERIC_3_1" },
            { 2,-3, "WHEAT_2_1"   },
            { 3,-2, "BRICK_2_1"   },
            { 3, 0, "GENERIC_3_1" },
            { 1, 2, "WOOD_2_1"    },
            {-1, 3, "GENERIC_3_1" },
            {-3, 3, "GENERIC_3_1" },
            {-3, 1, "ORE_2_1"     },
            {-2,-1, "BANANA_2_1"  },
        };
        List<HarborRenderDTO> harbors = new ArrayList<>();
        for (Object[] h : raw) {
            double[] pos = LAYOUT.tileCenter((int)h[0], (int)h[1]);
            pos = pushHarborToSea(pos);
            harbors.add(new HarborRenderDTO((String)h[2], pos[0], pos[1], nearestAccessPoints(pos, tiles)));
        }
        return harbors;
    }

    private double[] pushHarborToSea(double[] pos) {
        double dx = pos[0] - LAYOUT.cx;
        double dy = pos[1] - LAYOUT.cy;
        double len = Math.hypot(dx, dy);
        if (len < 1e-6) return pos;
        return new double[]{
            pos[0] + dx / len * HARBOR_SEA_OFFSET,
            pos[1] + dy / len * HARBOR_SEA_OFFSET
        };
    }

    private List<double[]> nearestAccessPoints(double[] pos, List<TileRenderDTO> tiles) {
        List<double[]> corners = new ArrayList<>();
        for (TileRenderDTO tile : tiles) {
            for (double[] corner : LAYOUT.hexCorners(tile.px(), tile.py())) {
                if (isNewPoint(corners, corner[0], corner[1])) {
                    corners.add(new double[]{corner[0], corner[1]});
                }
            }
        }
        corners.sort((a, b) -> Double.compare(distanceSq(pos, a), distanceSq(pos, b)));
        return corners.size() <= 2 ? corners : List.of(corners.get(0), corners.get(1));
    }

    private double distanceSq(double[] a, double[] b) {
        double dx = a[0] - b[0];
        double dy = a[1] - b[1];
        return dx * dx + dy * dy;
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
        List<PlayerSummaryDTO> result = new ArrayList<>();
        for (int i = 0; i < DUMMY_NAMES.length; i++) {
            result.add(new PlayerSummaryDTO(
                DUMMY_NAMES[i],
                DUMMY_COLORS[i],
                i == activePlayerIndex ? 2 : 1,
                i == activePlayerIndex ? 2 : 1,
                i == 0 ? 1 : 2,
                2,
                0,
                totalResources(resourceHands.get(i)),
                i == activePlayerIndex ? experimentCards.size() : 1,
                i == activePlayerIndex
            ));
        }
        return result;
    }

    private ActivePlayerDTO buildDummyActivePlayer() {
        return new ActivePlayerDTO(
            DUMMY_NAMES[activePlayerIndex], DUMMY_COLORS[activePlayerIndex],
            new LinkedHashMap<>(activeResources()),
            experimentCards.size(), getRemainingTimerSeconds(),
            BuildingSupply.MAX_PIPE, BuildingSupply.MAX_WATCHPOST, BuildingSupply.MAX_LABORATORY
        );
    }

    private Map<String, Integer> activeResources() {
        return resourceHands.get(activePlayerIndex);
    }

    private Map<String, Integer> resourceMap(int wood, int brick, int wheat, int iron, int banana) {
        Map<String, Integer> resources = new LinkedHashMap<>();
        resources.put("WOOD", wood);
        resources.put("BRICK", brick);
        resources.put("WHEAT", wheat);
        resources.put("IRON", iron);
        resources.put("BANANA", banana);
        return resources;
    }

    private int totalResources(Map<String, Integer> resources) {
        return resources.values().stream().mapToInt(Integer::intValue).sum();
    }

    private void addResource(Map<String, Integer> resources, String type, int delta) {
        resources.put(type, Math.max(0, resources.getOrDefault(type, 0) + delta));
    }

    private String firstAvailableResource(Map<String, Integer> resources) {
        for (String type : List.of("WOOD", "BRICK", "WHEAT", "IRON", "BANANA")) {
            if (resources.getOrDefault(type, 0) > 0) return type;
        }
        return null;
    }

    private String resourceSummary(Map<String, Integer> resources) {
        if (resources == null || resources.isEmpty()) return "-";
        List<String> parts = new ArrayList<>();
        for (String type : List.of("WOOD", "BRICK", "WHEAT", "IRON", "BANANA")) {
            int amount = resources.getOrDefault(type, 0);
            if (amount > 0) {
                parts.add(amount + " " + type);
            }
        }
        return parts.isEmpty() ? "-" : String.join(", ", parts);
    }

    private void grantDummyProduction(int roll) {
        if (roll % 2 == 0) {
            addResource(activeResources(), "BANANA", 1);
            addLog(DUMMY_NAMES[activePlayerIndex] + " received 1 Banana.");
        } else {
            addResource(activeResources(), "WOOD", 1);
            addLog(DUMMY_NAMES[activePlayerIndex] + " received 1 Wood.");
        }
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
        if (text.contains("failed") || text.contains("gagal")) return "ERROR";
        if (text.contains("victory") || text.contains("win")) return "VICTORY";
        if (text.contains("trade")) return "TRADE";
        if (text.contains("rolled")) return "DICE";
        if (text.contains("received") || text.contains("granted") || text.contains("collected")) return "RESOURCE";
        if (text.contains("plugin")) return "PLUGIN";
        if (text.contains("built") || text.contains("upgraded") || text.contains("pipe")
                || text.contains("post") || text.contains("lab")) return "BUILD";
        if (text.contains("card")) return "CARD";
        if (text.contains("nimon")) return "ROBBER";
        if (text.contains("stole") || text.contains("steal")) return "STEAL";
        if (text.contains("discard")) return "DISCARD";
        if (text.contains("saved") || text.contains("save")) return "SAVE";
        if (text.contains("loaded") || text.contains("load")) return "LOAD";
        if (text.contains("turn passed")) return "TURN";
        return "GAME";
    }
}