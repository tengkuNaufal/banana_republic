package org.banana_republic.gui.dto;

public record PlayerSummaryDTO(
    String name,
    String color,
    int victoryPoints,
    int publicVictoryPoints,
    int pipeCount,
    int watchPostCount,
    int labCount,
    int resourceTotal,
    int devCardCount,
    boolean isActive
) {}