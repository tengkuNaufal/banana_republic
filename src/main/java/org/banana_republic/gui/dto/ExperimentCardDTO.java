package org.banana_republic.gui.dto;

public record ExperimentCardDTO(
    int handIndex,
    String name,
    String category,
    String description,
    boolean playable,
    boolean passive
) {}
