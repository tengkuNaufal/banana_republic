package org.banana_republic.gui.dto;

// SHARED — dipakai di dalam LobbyStateDTO (response) dan LobbyConfigDTO (request).
// color: hex string, misal "#E8C42A".
// isActive: true jika slot diisi pemain (bukan slot kosong).
public record PlayerSlotDTO(
    int index,
    String name,
    String color,
    boolean isBot,
    boolean isActive
) {}
