package org.banana_republic.gui.dto;

import java.util.Map;

// RESPONSE (backend → GUI) — state dialog discard setelah dadu 7.
// resources berisi jumlah kartu resource pemain aktif, key adalah ResourceType.name().
public record DiscardStateDTO(
    String playerName,
    int handLimit,
    int totalCards,
    int requiredDiscardCount,
    Map<String, Integer> resources
) {}
