package org.banana_republic.gui.bridge;

import org.banana_republic.gui.dto.GameStateDTO;
import org.banana_republic.gui.dto.LobbyConfigDTO;
import org.banana_republic.gui.dto.LobbyStateDTO;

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
}