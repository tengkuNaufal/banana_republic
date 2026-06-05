package org.banana_republic.gui.dto;

import java.util.Map;

public record TradeResultDTO(
    Map<String, Integer> given,
    Map<String, Integer> received,
    boolean maritime,
    String targetName
) {}
