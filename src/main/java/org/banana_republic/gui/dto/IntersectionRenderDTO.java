package org.banana_republic.gui.dto;

// RESPONSE (backend → GUI) — satu intersection di papan.
// buildingType: "WATCHPOST", "LABORATORIUM", atau null jika kosong.
// ownerColor: hex string warna pemilik, null jika tidak ada bangunan.
public record IntersectionRenderDTO(
    int index,
    double px,
    double py,
    String buildingType,
    String ownerColor
) {}