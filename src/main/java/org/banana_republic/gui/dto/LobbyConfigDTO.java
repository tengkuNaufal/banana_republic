package org.banana_republic.gui.dto;

import java.util.List;
import java.util.Map;

// REQUEST (GUI → backend) — konfigurasi yang dipilih pemain, dikirim saat Start Game ditekan.
// mapPluginPath / botPluginPath: null jika tidak ada plugin yang dipilih.
// botStrategyNames: playerIndex → nama class strategi (misal "GreedyBot"), null jika tidak ada bot.
public record LobbyConfigDTO(
    List<PlayerSlotDTO> players,
    String mapPluginPath,
    String botPluginPath,
    Map<Integer, String> botStrategyNames
) {}
