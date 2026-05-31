package org.banana_republic.gui.dto;

// RESPONSE (backend → GUI) — satu pelabuhan di tepian papan.
// label: "3:1", "2:1 🪵", "2:1 🧱", dsb — langsung dirender ke Canvas.
// px/py adalah posisi label di piksel, sedikit di luar batas hex board.
public record HarborRenderDTO(
    String label,
    double px,
    double py
) {}