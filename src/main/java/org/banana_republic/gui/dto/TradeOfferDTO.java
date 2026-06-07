package org.banana_republic.gui.dto;

import java.util.Map;

public record TradeOfferDTO(
    Map<String, Integer> offered,
    Map<String, Integer> requested,
    String targetPlayer
) {}