package org.banana_republic.gui.dto;

import java.util.List;
import java.util.Map;

public record TradeStateDTO(
    Map<String, Integer> activeResources,
    List<TradePlayerDTO> allPlayers,
    Map<String, Integer> maritimeRates
) {}