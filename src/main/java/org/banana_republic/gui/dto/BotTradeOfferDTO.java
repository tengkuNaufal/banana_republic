package org.banana_republic.gui.dto;

import java.util.Map;

public record BotTradeOfferDTO(
    String botName,
    String botColor,
    String targetName,
    String targetColor,
    Map<String, Integer> offered,
    Map<String, Integer> requested
) {}
