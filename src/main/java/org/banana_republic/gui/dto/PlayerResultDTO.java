package org.banana_republic.gui.dto;

public record PlayerResultDTO(
    String  name,
    String  color,
    int     watchPostCount,
    int     labCount,
    int     specialCardCount,
    int     secretPointCount,
    int     totalPoints,
    boolean isWinner
) {}
