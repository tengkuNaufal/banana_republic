package org.banana_republic.gui.dto;

// RESPONSE (backend → GUI) — kandidat korban pencurian resource setelah Nimon Ungu dipindahkan.
public record StealTargetDTO(
    int playerIndex,
    String playerName,
    String playerColor,
    int resourceTotal
) {}
