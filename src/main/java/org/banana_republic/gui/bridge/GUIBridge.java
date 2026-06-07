package org.banana_republic.gui.bridge;

import java.util.List;
import java.util.Map;
import java.util.Set;

import org.banana_republic.gui.dto.DiscardStateDTO;
import org.banana_republic.gui.dto.BotTradeOfferDTO;
import org.banana_republic.gui.dto.ExperimentCardDTO;
import org.banana_republic.gui.dto.GameResultDTO;
import org.banana_republic.gui.dto.GameStateDTO;
import org.banana_republic.gui.dto.LobbyConfigDTO;
import org.banana_republic.gui.dto.LobbyStateDTO;
import org.banana_republic.gui.dto.PluginStatusDTO;
import org.banana_republic.gui.dto.StealTargetDTO;
import org.banana_republic.gui.dto.TradeOfferDTO;
import org.banana_republic.gui.dto.TradeResponseDTO;
import org.banana_republic.gui.dto.TradeStateDTO;
import org.banana_republic.gui.dto.TurnTransitionDTO;
import org.banana_republic.gui.dto.VictoryDeclarationDTO;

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
    void pauseTimer();
    void resumeTimer();

    // Aksi lempar dadu. d1 dan d2 masing-masing 1–6 (manual override untuk testing).
    // Mengembalikan total nilai dadu.
    int rollDice(int d1, int d2);

    // Aksi lempar dadu acak.
    int rollDice();

    // Dipanggil saat pemain menekan End Turn.
    void endTurn();

    // true jika pemain aktif saat ini dikendalikan bot (punya PlayerStrategy terdaftar).
    // GUI memakai ini untuk menyembunyikan kontrol manual & menjalankan giliran bot otomatis.
    boolean isCurrentPlayerBot();

    // SETUP: tempatkan Pos Pantau & Pipa awal pemain bot aktif secara otomatis,
    // lalu majukan ke peserta SETUP berikutnya.
    void runBotSetupPlacement();

    // Jalankan satu giliran penuh bot aktif (lempar dadu → tangani dadu 7 → aksi build/trade
    // → akhiri giliran). Hanya berlaku saat fase ROLL_DICE; setelahnya giliran sudah berpindah.
    void runBotTurn();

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


    // Mengambil daftar Kartu Temuan Dr. Neroifa milik pemain aktif.
    List<ExperimentCardDTO> getExperimentCards();

    // Memainkan kartu temuan yang dipilih berdasarkan handIndex dari ExperimentCardDTO.
    void playExperimentCard(int handIndex);

    // Memulai pemainan kartu yang butuh pemilihan di papan oleh pemain (bukan acak).
    String beginExperimentCard(int handIndex);

    // Membatalkan kartu yang sedang menunggu pemilihan di papan (mis. pemain keluar dari mode).
    void cancelExperimentCard();

    // Kartu Penjaga: menetapkan petak tujuan Nimon Ungu pilihan pemain. Setelah ini, GUI
    // menampilkan dialog pemilihan korban (getStealTargets/stealResourceFrom).
    void setKnightTargetTile(int coordX, int coordY);

    // Kartu Pembangunan Jalan: index jalur valid untuk dipilih saat ini (menyambung jaringan
    // pipa pemain atau jalur yang sudah dipilih sebelumnya pada aksi ini).
    Set<Integer> getRoadBuildingValidPaths();

    // Kartu Pembangunan Jalan: mendaftarkan satu jalur pilihan. Saat 2 jalur terpilih, kartu
    // langsung dimainkan. Mengembalikan jumlah jalur terpilih (1, atau 2 saat kartu selesai).
    int addRoadBuildingPath(int pathIndex);

    // Membeli 1 Kartu Temuan Dr. Neroifa dari deck (biaya 1 Bijih + 1 Pisang + 1 Gandum).
    void buyExperimentCard();

    // Jumlah sisa resource di Bank per jenis (key = ResourceType.name()).
    Map<String, Integer> getBankResources();

    // Mengambil state discard saat fase DISCARD setelah dadu bernilai 7.
    DiscardStateDTO getDiscardState();

    // Mengirim pilihan discard resource pemain aktif. Key resource memakai ResourceType.name().
    void discardResources(Map<String, Integer> selectedResources);

    // Memindahkan Nimon Ungu ke petak (coordX, coordY). Dipilih oleh pemain yang melempar 7
    // (bukan acak). Dipanggil sebelum getStealTargets() pada fase ROBBER_MOVE.
    void moveRobber(int coordX, int coordY);

    // Mengambil kandidat pemain yang bisa dicuri resource-nya setelah Nimon Ungu dipindahkan.
    List<StealTargetDTO> getStealTargets();

    // Mengkonfirmasi pencurian resource. Gunakan -1 jika tidak ada target dan fase perlu dilewati.
    void stealResourceFrom(int targetPlayerIndex);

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

    BotTradeOfferDTO getPendingBotTradeOffer();

    boolean respondToBotTradeOffer(boolean accepted);

    boolean respondToBotTradeCounter(TradeOfferDTO counterFromHuman);

    void continueBotTurn();

    List<PluginStatusDTO> getLoadedPlugins();

    PluginStatusDTO loadExperimentCardPlugin(String jarPath);

    String saveCurrentGame(String filePath);

    String loadSavedGame(String filePath);

    // Mengambil data popup Victory Declaration untuk pemain aktif.
    // Mengembalikan null jika pemain aktif belum memenuhi syarat deklarasi kemenangan.
    VictoryDeclarationDTO getVictoryDeclaration();

    // Dipanggil saat pemain menekan "Reveal Secrets & Win Game" di popup Victory Declaration.
    // Mengakhiri permainan dengan pemain aktif sebagai pemenang.
    void declareVictory();

    // Mengambil seluruh data hasil akhir untuk dirender layar Game Result.
    GameResultDTO getGameResult();
}