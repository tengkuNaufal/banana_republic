package org.banana_republic.gui.dto;

import java.util.List;

public record LobbyStateDTO(
    List<PlayerSlotDTO> players,
    boolean mapPluginLoaded,
    String mapPluginName,
    boolean botPluginLoaded,
    String botPluginName
) {}
