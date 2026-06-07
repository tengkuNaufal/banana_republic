package org.banana_republic.gui.dto;

import java.util.Map;

public record TradeResponseDTO(
    String action,
    Map<String, Integer> counterOffer,
    Map<String, Integer> counterRequest
) {}