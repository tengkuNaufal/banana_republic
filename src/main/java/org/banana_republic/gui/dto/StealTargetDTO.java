package org.banana_republic.gui.dto;

public record StealTargetDTO(
    int playerIndex,
    String playerName,
    String playerColor,
    int resourceTotal
) {}
