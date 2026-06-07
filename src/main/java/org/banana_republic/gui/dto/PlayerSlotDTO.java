package org.banana_republic.gui.dto;

public record PlayerSlotDTO(
    int index,
    String name,
    String color,
    boolean isBot,
    boolean isActive
) {}
