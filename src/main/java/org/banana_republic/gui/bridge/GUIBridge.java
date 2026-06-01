package org.banana_republic.gui.bridge;

import org.banana_republic.gui.dto.GameStateDTO;
import org.banana_republic.gui.dto.LobbyConfigDTO;
import org.banana_republic.gui.dto.LobbyStateDTO;
import org.banana_republic.gui.dto.TradeOfferDTO;
import org.banana_republic.gui.dto.TradeResponseDTO;
import org.banana_republic.gui.dto.TradeStateDTO;
import org.banana_republic.gui.dto.TurnTransitionDTO;

import java.util.Set;

// Kontrak antara GUI dan backend.
// GUI hanya boleh berkomunikasi dengan backend melalui interface ini.
public interface GUIBridge {

    // Mengambil state lobby terbaru (player slots, plugin status).
    LobbyStateDTO getLobbyState();

    // Dipanggil saat pemain menekan tombol Start Game di lobby.
    void startGame(LobbyConfigDTO config);

    // Mengambil seluruh state game untuk dirender layar Game.
    GameStateDTO getGameState();

    // Mengembalikan nama fase giliran saat ini — dipakai untuk phase-aware UI.
    // Nilai: "SETUP", "ROLL_DICE", "DISCARD", "ROBBER_MOVE", "TRADE_BUILD", "END_TURN", "GAME_OVER"
    String getTurnPhase();

    // Sisa waktu timer giliran dalam detik (0 jika timer belum berjalan).
    int getRemainingTimerSeconds();

    // Aksi lempar dadu. d1 dan d2 masing-masing 1–6 (manual override untuk testing).
    // Mengembalikan total nilai dadu.
    int rollDice(int d1, int d2);

    // Aksi lempar dadu acak.
    int rollDice();

    // Dipanggil saat pemain menekan End Turn.
    void endTurn();

    // Mengambil index path yang valid untuk membangun Pipa Transportasi.
    Set<Integer> getValidPipePaths();

    // Mengambil index intersection yang valid untuk membangun Pos Pantau.
    Set<Integer> getValidWatchPostIntersections();

    // Mengambil index intersection yang valid untuk upgrade ke Laboratorium.
    Set<Integer> getValidLabIntersections();

    // Dipanggil saat pemain mengkonfirmasi pembangunan Pipa di path tertentu.
    void buildPipe(int pathIndex);

    // Dipanggil saat pemain mengkonfirmasi pembangunan Pos Pantau di intersection tertentu.
    void buildWatchPost(int intersectionIndex);

    // Dipanggil saat pemain mengkonfirmasi upgrade Laboratorium di intersection tertentu.
    void buildLab(int intersectionIndex);

    // Mengambil data yang dibutuhkan layar Transisi Turn.
    // Dipanggil tepat setelah endTurn() — sebelum pemain berikutnya memulai.
    TurnTransitionDTO getTurnTransition();

    // Mengambil seluruh state yang dibutuhkan Trade Dialog.
    TradeStateDTO getTradeState();

    // Dipanggil saat pemain aktif submit penawaran Domestic atau Maritime Trade.
    // Mengembalikan true jika trade berhasil dieksekusi.
    boolean submitTrade(TradeOfferDTO offer);

    // Mengecek apakah pemain target memiliki resource yang diminta dalam jumlah cukup.
    // Dipanggil live saat pemain mengubah jumlah resource di dialog, untuk update eligibility.
    boolean checkEligibility(String targetPlayerName, TradeOfferDTO offer);

    // Dipanggil saat pemain non-aktif merespons penawaran trade (Accept/Reject/Counter).
    // Mengembalikan true jika aksi berhasil diproses.
    boolean respondToOffer(TradeResponseDTO response);
}