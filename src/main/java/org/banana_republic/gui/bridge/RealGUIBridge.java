package org.banana_republic.gui.bridge;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.banana_republic.board.Board;
import org.banana_republic.board.Intersection;
import org.banana_republic.board.Path;
import org.banana_republic.board.Tile;
import org.banana_republic.board.building.Building;
import org.banana_republic.board.building.BuildingType;
import org.banana_republic.board.harbor.Harbor;
import org.banana_republic.board.map.StandardMapGenerator;
import org.banana_republic.card.CardDeck;
import org.banana_republic.card.ExperimentCard;
import org.banana_republic.core.GameEngine;
import org.banana_republic.core.GameStorage;
import org.banana_republic.core.resource.ScoreManager;
import org.banana_republic.gui.board.HexLayout;
import org.banana_republic.gui.dto.ActivePlayerDTO;
import org.banana_republic.gui.dto.GameStateDTO;
import org.banana_republic.gui.dto.HarborRenderDTO;
import org.banana_republic.gui.dto.IntersectionRenderDTO;
import org.banana_republic.gui.dto.LobbyConfigDTO;
import org.banana_republic.gui.dto.LobbyStateDTO;
import org.banana_republic.gui.dto.PathRenderDTO;
import org.banana_republic.gui.dto.PlayerSlotDTO;
import org.banana_republic.gui.dto.PlayerSummaryDTO;
import org.banana_republic.gui.dto.TileRenderDTO;
import org.banana_republic.gui.dto.TurnTransitionDTO;
import org.banana_republic.player.Player;
import org.banana_republic.player.PlayerState;
import org.banana_republic.resource.BankStorage;
import org.banana_republic.resource.ResourceType;

// Implementasi GUIBridge yang akan digunakan.
public class RealGUIBridge implements GUIBridge {

    private GameEngine engine;

    private static final Map<Integer, String> colorIndexTable = Map.of(
        0, "green",
        1, "red",
        2, "blue",
        3, "yellow"
    );

    private static final HexLayout LAYOUT = new HexLayout(46.0, 280.0, 300.0);

    public void setGameEngine(GameEngine gameEngine) {
        this.engine = gameEngine;
    }

    @Override
    public LobbyStateDTO getLobbyState() {
        GameStorage gameStorage = engine.getState();
        List<PlayerSlotDTO> players = new ArrayList<>();
        List<Player> playerList = gameStorage.getAllPlayers();
        for (int i = 0; i < playerList.size(); i++) {
            String name = playerList.get(i).getName();
            String color = colorIndexTable.get(i);
            boolean isBot = false; //TODO: ubah saat implementasi bot
            boolean isActive = playerList.get(i) == engine.getCurrentPlayer();
            players.add(new PlayerSlotDTO(i, name, color, isBot, isActive));
        }
        boolean mapPluginLoaded = false; //TODO: ubah saat implementasi plugin map
        String mapPluginName = null;
        boolean botPluginLoaded = false; //TODO: ubah saat implementasi bot
        String botPluginName = null;
        return new LobbyStateDTO(players, mapPluginLoaded, mapPluginName, botPluginLoaded, botPluginName);
    }

    @Override
    public void startGame(LobbyConfigDTO config) {
        List<Player> playerList = new ArrayList<>();
        for (PlayerSlotDTO playerConfig : config.players()) {
            playerList.add(new PlayerState(playerConfig.name()));
        }

        Board board;
        // if (config.mapPluginPath() == null){
            board = new StandardMapGenerator().generateBoard();
        // }
        // else{
        //     //TODO: ubah saat implementasi plugin map
        // }

        this.engine = new GameEngine(
            new GameStorage(
                playerList,
                board,
                new BankStorage(),
                new CardDeck<>(null, 0) //TODO: inisialisasi kartu
            )
        );
        engine.startGame();
    }

    @Override
    public GameStateDTO getGameState() {
        GameStorage gameStorage = engine.getState();
        Board board = gameStorage.getBoard();

        List<TileRenderDTO> tiles = new ArrayList<>();
        for (Tile tile : board.getTiles()) {
            int coordX = tile.getHexCoordinate().x;
            int coordY = tile.getHexCoordinate().y;
            String terrain = tile.getType().toString();
            int token = tile.getToken();
            boolean hasRobber = tile.hasRobber();
            double[] pxy = LAYOUT.tileCenter(coordX, coordY);
            tiles.add(new TileRenderDTO(coordX, coordY, terrain, token, hasRobber, pxy[0], pxy[1]));
        }

        int idx = 0;
        List<IntersectionRenderDTO> intersections = new ArrayList<>();
        for (Intersection intersection : board.getIntersections()){
            double[] pxy = getIntersectionPixel(intersection);
            double px = pxy[0];
            double py = pxy[1];

            Building building = intersection.getBuilding();
            String buildingType = null;
            String ownerColor = null;
            if (building != null){
                buildingType = building.getBuildingName().toUpperCase().replaceAll("\\s", "");
                ownerColor = getPlayerColor(building.getOwner());
            }

            intersections.add(new IntersectionRenderDTO(idx, px, py, buildingType, ownerColor));
            idx++;
        }

        idx = 0;
        List<PathRenderDTO> paths = new ArrayList<>();
        for (Path path : board.getPaths()){
            double[] pxy1 = getIntersectionPixel(path.getIntersectionA());
            double x1 = pxy1[0];
            double y1 = pxy1[1];

            double[] pxy2 = getIntersectionPixel(path.getIntersectionB());
            double x2 = pxy2[0];
            double y2 = pxy2[1];

            String ownerColor = path.getPipe() == null ? null : getPlayerColor(path.getPipe().getOwner());

            paths.add(new PathRenderDTO(idx, x1, y1, x2, y2, ownerColor));
        }

        List<HarborRenderDTO> harbors = new ArrayList<>();
        for (Harbor harbor : board.getHarbors()){
            String label = harbor.getType().toString();
            double[] pxy = LAYOUT.tileCenter(harbor.getCoordinate().x, harbor.getCoordinate().y);
            double px = pxy[0];
            double py = pxy[1];

            harbors.add(new HarborRenderDTO(label, px, py));
        }

        List<PlayerSummaryDTO> players = new ArrayList<>();
        for (Player player : gameStorage.getAllPlayers()){
            String name = player.getName();
            String color = getPlayerColor(player);

            ScoreManager scoreManager = engine.getScoreManager();
            int victoryPoints = scoreManager.calculateScore(player, board);
            int publicVictoryPoints = scoreManager.calculatePublicScore(player, board);
            int pipeCount = (int) board.getPaths().stream().filter(p -> {
                return p.getPipe() != null && p.getPipe().getOwner() == player;
            }).count();

            int watchPostCount = (int) board.getIntersections().stream().filter(p -> {
                return p.getBuilding() != null 
                && p.getBuilding().getOwner() == player
                && p.getBuilding().getBuildingName().toUpperCase().replaceAll("\\s", "") == "WATCHPOST";
            }).count();

            int labCount = (int) board.getIntersections().stream().filter(p -> {
                return p.getBuilding() != null 
                && p.getBuilding().getOwner() == player
                && p.getBuilding().getBuildingName().toUpperCase().replaceAll("\\s", "") == "LABORATORIUM";
            }).count();

            int resourceTotal = 0;
            for (ResourceType type : ResourceType.values()){
                resourceTotal += player.getResourceCount(type);
            }

            PlayerState ps = (PlayerState) player;
            int devCardCount = ps.getCards().size();

            boolean isActive = player == engine.getCurrentPlayer();

            players.add(new PlayerSummaryDTO(name, color, victoryPoints, publicVictoryPoints, pipeCount,
                            watchPostCount, labCount, resourceTotal, devCardCount, isActive));
        }

        PlayerState currentPlayer = (PlayerState) engine.getCurrentPlayer();
        ActivePlayerDTO activePlayer = new ActivePlayerDTO(
            currentPlayer.getName(),
            getPlayerColor(currentPlayer),
            Map.of(
                "WOOD", currentPlayer.getResourceCount(ResourceType.WOOD),
                "BRICK", currentPlayer.getResourceCount(ResourceType.BRICK),
                "WHEAT", currentPlayer.getResourceCount(ResourceType.WHEAT),
                "IRON", currentPlayer.getResourceCount(ResourceType.IRON),
                "BANANA", currentPlayer.getResourceCount(ResourceType.BANANA)
            ),
            currentPlayer.getCards().size(),
            90
        );

        List<String> logbook = new ArrayList<>(); //TODO:

        return new GameStateDTO(tiles, intersections, paths, harbors, players, activePlayer, logbook);
    }

    @Override
    public String getTurnPhase() {
        return engine.getPhase().name();
    }

    @Override
    public int getRemainingTimerSeconds() {
        long millis = engine.getTurnManager().getTimer().getRemainingTimeMillis();
        return (int) Math.max(0, millis / 1000);
    }

    @Override
    public int rollDice(int d1, int d2) {
        return engine.rollDice(d1, d2);
    }

    @Override
    public int rollDice() {
        return engine.rollDice();
    }

    @Override
    public void endTurn() {
        engine.endTurn();
    }

    // ── Build validation ──────────────────────────────────────────────────

    @Override
    public Set<Integer> getValidPipePaths() {
        Board board = engine.getState().getBoard();
        Player current = engine.getCurrentPlayer();
        List<Path> paths = board.getPaths();
        Set<Integer> valid = new HashSet<>();

        if (!canAffordPipe(current) || !hasRemainingPipes(current)) {
            return valid;
        }

        for (int i = 0; i < paths.size(); i++) {
            Path path = paths.get(i);
            if (path.getPipe() != null) continue;
            if (isConnectedToPlayerNetwork(path, current)) {
                valid.add(i);
            }
        }
        return valid;
    }

    @Override
    public Set<Integer> getValidWatchPostIntersections() {
        Board board = engine.getState().getBoard();
        Player current = engine.getCurrentPlayer();
        List<Intersection> intersections = board.getIntersections();
        Set<Integer> valid = new HashSet<>();

        if (!canAffordWatchPost(current) || !hasRemainingWatchPosts(current)) {
            return valid;
        }

        for (int i = 0; i < intersections.size(); i++) {
            Intersection intersection = intersections.get(i);
            if (intersection.getBuilding() != null) continue;
            if (hasAdjacentBuilding(intersection)) continue;
            if (!hasConnectedPipe(intersection, current)) continue;
            valid.add(i);
        }
        return valid;
    }

    @Override
    public Set<Integer> getValidLabIntersections() {
        Board board = engine.getState().getBoard();
        Player current = engine.getCurrentPlayer();
        List<Intersection> intersections = board.getIntersections();
        Set<Integer> valid = new HashSet<>();

        if (!canAffordLab(current) || !hasRemainingLabs(current)) {
            return valid;
        }

        for (int i = 0; i < intersections.size(); i++) {
            Building building = intersections.get(i).getBuilding();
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
        Path path = engine.getState().getBoard().getPaths().get(pathIndex);
        engine.buildPipe(path);
    }

    @Override
    public void buildWatchPost(int intersectionIndex) {
        Intersection intersection = engine.getState().getBoard()
                .getIntersections().get(intersectionIndex);
        engine.buildSettlement(intersection);
    }

    @Override
    public void buildLab(int intersectionIndex) {
        Intersection intersection = engine.getState().getBoard()
                .getIntersections().get(intersectionIndex);
        engine.upgradeToLab(intersection);
    }

    @Override
    public TurnTransitionDTO getTurnTransition() {
        return null; //TODO:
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

    private boolean hasRemainingPipes(Player player) {
        if (!(player instanceof PlayerState ps)) return true;
        return ps.getRemaining(BuildingType.TRANSPORT_PIPE) > 0;
    }

    private boolean hasRemainingWatchPosts(Player player) {
        if (!(player instanceof PlayerState ps)) return true;
        return ps.getRemaining(BuildingType.WATCHPOST) > 0;
    }

    private boolean hasRemainingLabs(Player player) {
        if (!(player instanceof PlayerState ps)) return true;
        return ps.getRemaining(BuildingType.LABORATORY) > 0;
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

    //── Player helpers ─────────────────────────────────────────────────
    private String getPlayerColor(Player target){
        if (target == null){
            return null;
        }

        int i = 0;
        for (Player player : engine.getState().getAllPlayers()){
            if (player == target){
                return colorIndexTable.get(i);
            }
            i++;
        }
        return null;
    }

    //Tile Helper
    private double[] getIntersectionPixel(Intersection intersection){
         Tile tile = intersection.getAdjTiles().getFirst();
        int corner = 0;

        assert tile.getAdjIntersections().length == 6;

        for (Intersection adjIntersect : tile.getAdjIntersections()){
            if (adjIntersect == intersection){
                double[] TilePxy = LAYOUT.tileCenter(tile.getHexCoordinate().x, tile.getHexCoordinate().y);
                return LAYOUT.hexCorners(TilePxy[0], TilePxy[1])[(corner+4)%6];
            }
            corner++;
        }

        assert corner != 6;
        return null;
    }

    @Override
    public org.banana_republic.gui.dto.GameResultDTO getGameResult() {
        throw new UnsupportedOperationException("getGameResult() not yet implemented");
    }

    @Override
    public void declareVictory() {
        throw new UnsupportedOperationException("declareVictory() not yet implemented");
    }

    @Override
    public org.banana_republic.gui.dto.VictoryDeclarationDTO getVictoryDeclaration() {
        throw new UnsupportedOperationException("getVictoryDeclaration() not yet implemented");
    }

    @Override
    public java.util.List<org.banana_republic.gui.dto.ExperimentCardDTO> getExperimentCards() {
        throw new UnsupportedOperationException("getExperimentCards() not yet implemented");
    }

    @Override
    public void playExperimentCard(int handIndex) {
        throw new UnsupportedOperationException("playExperimentCard() not yet implemented");
    }

    @Override
    public org.banana_republic.gui.dto.DiscardStateDTO getDiscardState() {
        throw new UnsupportedOperationException("getDiscardState() not yet implemented");
    }

    @Override
    public void discardResources(java.util.Map<String, Integer> selectedResources) {
        throw new UnsupportedOperationException("discardResources() not yet implemented");
    }

    @Override
    public java.util.List<org.banana_republic.gui.dto.StealTargetDTO> getStealTargets() {
        throw new UnsupportedOperationException("getStealTargets() not yet implemented");
    }

    @Override
    public void stealResourceFrom(int targetPlayerIndex) {
        throw new UnsupportedOperationException("stealResourceFrom() not yet implemented");
    }

    @Override
    public org.banana_republic.gui.dto.TradeStateDTO getTradeState() {
        throw new UnsupportedOperationException("getTradeState() not yet implemented");
    }

    @Override
    public boolean submitTrade(org.banana_republic.gui.dto.TradeOfferDTO offer) {
        throw new UnsupportedOperationException("submitTrade() not yet implemented");
    }

    @Override
    public boolean checkEligibility(String targetPlayerName, org.banana_republic.gui.dto.TradeOfferDTO offer) {
        throw new UnsupportedOperationException("checkEligibility() not yet implemented");
    }

    @Override
    public boolean respondToOffer(org.banana_republic.gui.dto.TradeResponseDTO response) {
        throw new UnsupportedOperationException("respondToOffer() not yet implemented");
    }

    @Override
    public java.util.List<org.banana_republic.gui.dto.PluginStatusDTO> getLoadedPlugins() {
        throw new UnsupportedOperationException("getLoadedPlugins() not yet implemented");
    }

    @Override
    public org.banana_republic.gui.dto.PluginStatusDTO loadExperimentCardPlugin(String jarPath) {
        throw new UnsupportedOperationException("loadExperimentCardPlugin() not yet implemented");
    }

    @Override
    public String saveCurrentGame(String filePath) {
        throw new UnsupportedOperationException("saveCurrentGame() not yet implemented");
    }

    @Override
    public String loadSavedGame(String filePath) {
        throw new UnsupportedOperationException("loadSavedGame() not yet implemented");
    }
}
