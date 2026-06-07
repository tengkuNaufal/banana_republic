package org.banana_republic.gui.dto;

public record TileRenderDTO(
    int coordX,
    int coordY,
    String terrain,
    int token,
    boolean hasRobber,
    double px,
    double py
) {}
