package org.banana_republic.gui.dto;

import java.util.List;
import java.util.Map;

public record LobbyConfigDTO(
    List<PlayerSlotDTO> players,
    String mapPluginPath,
    String botPluginPath,
    Map<Integer, String> botStrategyNames
) {}
