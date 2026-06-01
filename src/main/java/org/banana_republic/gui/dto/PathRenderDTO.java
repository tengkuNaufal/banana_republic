package org.banana_republic.gui.dto;

// RESPONSE (backend → GUI) — satu path (sisi antar intersection).
// ownerColor: hex string warna pemilik pipa, null jika path kosong.
public record PathRenderDTO(
    int index,
    double x1,
    double y1,
    double x2,
    double y2,
    String ownerColor
) {}