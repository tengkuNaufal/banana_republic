package org.banana_republic.gui.dto;

// RESPONSE (backend → GUI) — satu kartu temuan yang dimiliki pemain aktif.
// handIndex dipakai GUI saat meminta backend memainkan kartu yang dipilih.
// category dipakai hanya untuk styling: GUARDIAN, INNOVATION, VICTORY_POINT, MONOPOLY, ROAD_BUILDING.
public record ExperimentCardDTO(
    int handIndex,
    String name,
    String category,
    String description,
    boolean playable,
    boolean passive
) {}
