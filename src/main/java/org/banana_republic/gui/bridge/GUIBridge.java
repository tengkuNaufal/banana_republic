package org.banana_republic.gui.bridge;

import org.banana_republic.gui.dto.GameStateDTO;
import org.banana_republic.gui.dto.LobbyConfigDTO;
import org.banana_republic.gui.dto.LobbyStateDTO;

// Kontrak antara GUI dan backend.
// GUI hanya boleh berkomunikasi dengan backend melalui interface ini.
public interface GUIBridge {

    // Mengambil state lobby terbaru (player slots, plugin status).
    LobbyStateDTO getLobbyState();

    // Dipanggil saat pemain menekan tombol Start Game di lobby.
    void startGame(LobbyConfigDTO config);

    // Mengambil seluruh state game untuk dirender layar Game.
    GameStateDTO getGameState();
}