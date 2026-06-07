package org.banana_republic.gui.dto;

public record TurnTransitionDTO(
    String previousPlayerName,
    String nextPlayerName,
    String nextPlayerColor,
    int    turnNumber
) {}