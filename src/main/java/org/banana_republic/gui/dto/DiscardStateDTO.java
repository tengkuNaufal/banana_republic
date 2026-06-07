package org.banana_republic.gui.dto;

import java.util.Map;

public record DiscardStateDTO(
    String playerName,
    int handLimit,
    int totalCards,
    int requiredDiscardCount,
    Map<String, Integer> resources
) {}
