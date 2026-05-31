package org.banana_republic.gui.bridge;

import org.banana_republic.gui.dto.LobbyStateDTO;
import org.banana_republic.gui.dto.LobbyConfigDTO;

// Kontrak antara GUI dan backend.
// GUI hanya boleh berkomunikasi dengan backend melalui interface ini.
public interface GUIBridge {

    // Mengambil state lobby terbaru (player slots, plugin status).
    LobbyStateDTO getLobbyState();

    // Dipanggil saat pemain menekan tombol Start Game di lobby.
    void startGame(LobbyConfigDTO config);
}
