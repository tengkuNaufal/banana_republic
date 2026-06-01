package org.banana_republic.gui.bridge;

import java.util.Set;

import org.banana_republic.core.GameEngine;
import org.banana_republic.gui.dto.GameStateDTO;
import org.banana_republic.gui.dto.LobbyConfigDTO;
import org.banana_republic.gui.dto.LobbyStateDTO;
import org.banana_republic.gui.dto.TurnTransitionDTO;

// Implementasi GUIBridge yang akan digunakan.
public class RealGUIBridge implements  GUIBridge{
    private GameEngine engine;

    public void setGameEngine(GameEngine gameEngine){
        this.engine = gameEngine;
    }

    // Mengambil state lobby terbaru (player slots, plugin status).
    @Override
    public LobbyStateDTO getLobbyState(){
        return null; //TODO:
    }

    // Dipanggil saat pemain menekan tombol Start Game di lobby.
    @Override
    public void startGame(LobbyConfigDTO config){
        return; //TODO:
    }

    // Mengambil seluruh state game untuk dirender layar Game.
    @Override
    public GameStateDTO getGameState(){
        return null; //TODO:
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
