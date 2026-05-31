package org.banana_republic.gui.dto;

// RESPONSE (backend → GUI) — data satu pemain untuk panel kanan layar game.
// resourceTotal: jumlah total kartu sumber daya (tidak dirinci per jenis di panel ringkasan).
// devCardCount: jumlah Kartu Temuan Dr. Neroifa yang dipegang.
// isActive: true jika ini giliran pemain ini sekarang.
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