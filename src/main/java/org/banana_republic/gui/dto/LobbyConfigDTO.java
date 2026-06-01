package org.banana_republic.gui.dto;

import java.util.List;

// REQUEST (GUI → backend) — konfigurasi yang dipilih pemain, dikirim saat Start Game ditekan.
// mapPluginPath / botPluginPath: null jika tidak ada plugin yang dipilih.
public record LobbyConfigDTO(
    List<PlayerSlotDTO> players,
    String mapPluginPath,
    String botPluginPath
) {}
