package org.banana_republic.gui.dto;

import java.util.Map;

public record TradePlayerDTO(
    String name,
    String color,
    Map<String, Integer> resources,
    boolean eligible,
    boolean bot
) {}
