package org.banana_republic.gui.dto;

import java.util.List;

// RESPONSE (backend → GUI) — state lobby yang ditampilkan ke layar.
// mapPluginName / botPluginName: null jika belum ada plugin yang di-load.
public record LobbyStateDTO(
    List<PlayerSlotDTO> players,
    boolean mapPluginLoaded,
    String mapPluginName,
    boolean botPluginLoaded,
    String botPluginName
) {}
