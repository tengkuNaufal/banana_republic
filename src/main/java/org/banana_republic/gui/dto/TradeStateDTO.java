package org.banana_republic.gui.dto;

import java.util.List;
import java.util.Map;

// RESPONSE (backend → GUI) — seluruh state yang dibutuhkan Trade Dialog.
// activeResources : inventori pemain aktif, key = ResourceType.name().
// eligibleTargets : pemain yang bisa diajak barter (punya resource yang diminta).
// maritimeRates   : rasio terbaik untuk tiap jenis resource, key = ResourceType.name(), value = 2/3/4.
public record TradeStateDTO(
    Map<String, Integer> activeResources,
    List<TradePlayerDTO> allPlayers,
    Map<String, Integer> maritimeRates
) {}