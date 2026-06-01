package org.banana_republic.gui.bridge;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.banana_republic.board.Board;
import org.banana_republic.board.Tile;
import org.banana_republic.board.map.StandardMapGenerator;
import org.banana_republic.card.CardDeck;
import org.banana_republic.card.ExperimentCard;
import org.banana_republic.core.GameEngine;
import org.banana_republic.core.GameStorage;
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

// Implementasi GUIBridge yang akan digunakan.
public class RealGUIBridge implements  GUIBridge{
    private GameEngine engine;

    private static final Map<Integer, String> colorIndexTable = Map.of(
        0, "green",
        1, "red",
        2, "blue",
        3, "yellow"
    );

    private static final HexLayout LAYOUT = new HexLayout(46.0, 280.0, 300.0);

    public void setGameEngine(GameEngine gameEngine){
        this.engine = gameEngine;
    }

    // Mengambil state lobby terbaru (player slots, plugin status).
    @Override
    public LobbyStateDTO getLobbyState(){
        GameStorage gameStorage = engine.getState();

        //Dapatkan data player
        List<PlayerSlotDTO> players = new ArrayList<>();
        List<Player> playerList = gameStorage.getAllPlayers();
        for (int i = 0; i < playerList.size(); i ++){
            int index = i;
            String name = playerList.get(i).getName();
            String color = colorIndexTable.get(i);
            boolean isBot = false; //TODO: ubah saat implementasi bot
            boolean isActive = playerList.get(i) == engine.getCurrentPlayer();
            players.add(new PlayerSlotDTO(index, name, color, isBot, isActive));
        }

        boolean mapPluginLoaded = false; //TODO: ubah saat implementasi plugin map
        String mapPluginName = null; //TODO: ubah saat implementasi plugin map
        boolean botPluginLoaded = false; //TODO: ubah saat implementasi bot
        String botPluginName = null; //TODO: ubah saat implementasi bot
        return new LobbyStateDTO(players, mapPluginLoaded, mapPluginName, botPluginLoaded, botPluginName);
    }

    // Dipanggil saat pemain menekan tombol Start Game di lobby.
    @Override
    public void startGame(LobbyConfigDTO config){
        List<Player> playerList = new ArrayList<>();
        for (PlayerSlotDTO playerConfig : config.players()){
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

    // Mengambil seluruh state game untuk dirender layar Game.
    @Override
    public GameStateDTO getGameState(){
        GameStorage gameStorage = engine.getState();
        Board board = gameStorage.getBoard();

        List<TileRenderDTO> tiles =  new ArrayList<>();
        for (Tile tile : board.getTiles()){
            int coordX = tile.getHexCoordinate().x;
            int coordY = tile.getHexCoordinate().y;
            String terrain = tile.getType().toString();
            int token = tile.getToken();
            boolean hasRobber = tile.hasRobber();
            double[] pxy = LAYOUT.tileCenter(coordX, coordY);
            double px = pxy[0];
            double py = pxy[1];

            tiles.add(new TileRenderDTO(coordX, coordY, terrain, token, hasRobber, px, py));
        }

        List<IntersectionRenderDTO> intersections = new ArrayList<>();        
        List<PathRenderDTO> paths = new ArrayList<>();
        List<HarborRenderDTO> harbors = new ArrayList<>();
        List<PlayerSummaryDTO> players = new ArrayList<>();
        ActivePlayerDTO activePlayer;
        List<String> logbook = new ArrayList<>();
        return new GameStateDTO(tiles, intersections, paths, harbors, players, activePlayer, logbook);
    }

    // Mengembalikan nama fase giliran saat ini — dipakai untuk phase-aware UI.
    // Nilai: "SETUP", "ROLL_DICE", "DISCARD", "ROBBER_MOVE", "TRADE_BUILD", "END_TURN", "GAME_OVER"
    @Override
    public String getTurnPhase(){
        return null; //TODO:
    }

    // Sisa waktu timer giliran dalam detik (0 jika timer belum berjalan).
    @Override
    public int getRemainingTimerSeconds(){
        return 0; //TODO:
    }

    // Aksi lempar dadu. d1 dan d2 masing-masing 1–6 (manual override untuk testing).
    // Mengembalikan total nilai dadu.
    @Override
    public int rollDice(int d1, int d2){
        return engine.rollDice(d1, d2);
    }

    // Aksi lempar dadu acak.
    @Override
    public int rollDice(){
        return engine.rollDice();
    }

    // Dipanggil saat pemain menekan End Turn.
    @Override
    public void endTurn(){
        return; //TODO:
    }

    // Mengambil index path yang valid untuk membangun Pipa Transportasi.
    @Override
    public Set<Integer> getValidPipePaths(){
        return null; //TODO:
    }

    // Mengambil index intersection yang valid untuk membangun Pos Pantau.
    @Override
    public Set<Integer> getValidWatchPostIntersections(){
        return null; //TODO:
    }

    // Mengambil index intersection yang valid untuk upgrade ke Laboratorium.
    @Override
    public Set<Integer> getValidLabIntersections(){
        return null; //TODO:
    }

    // Dipanggil saat pemain mengkonfirmasi pembangunan Pipa di path tertentu.
    @Override
    public void buildPipe(int pathIndex){
        return; //TODO:
    }

    // Dipanggil saat pemain mengkonfirmasi pembangunan Pos Pantau di intersection tertentu.
    @Override
    public void buildWatchPost(int intersectionIndex){
        return; //TODO:
    }

    // Dipanggil saat pemain mengkonfirmasi upgrade Laboratorium di intersection tertentu.
    @Override
    public void buildLab(int intersectionIndex){
        return; //TODO:
    }

    // Mengambil data yang dibutuhkan layar Transisi Turn.
    // Dipanggil tepat setelah endTurn() — sebelum pemain berikutnya memulai.
    @Override
    public TurnTransitionDTO getTurnTransition(){
        return null; //TODO:
    }
}
