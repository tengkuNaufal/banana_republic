package org.banana_republic.gui.dto;

public record IntersectionRenderDTO(
    int index,
    double px,
    double py,
    String buildingType,
    String ownerColor
) {}