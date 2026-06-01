package org.banana_republic.gui.dto;

// RESPONSE (backend → GUI) — data yang dibutuhkan layar Transisi Turn.
// previousPlayerName: pemain yang baru saja selesai giliran.
// nextPlayerName    : pemain yang akan memulai giliran berikutnya.
// nextPlayerColor   : hex color string, misal "#E84C2A".
// turnNumber        : nomor giliran yang sedang berjalan.
public record TurnTransitionDTO(
    String previousPlayerName,
    String nextPlayerName,
    String nextPlayerColor,
    int    turnNumber
) {}