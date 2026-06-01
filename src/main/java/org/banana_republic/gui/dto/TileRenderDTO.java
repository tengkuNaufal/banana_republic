package org.banana_republic.gui.dto;
 
// RESPONSE (backend → GUI) — satu hex tile yang akan digambar ke Canvas.
// px/py adalah piksel center tile, dihitung oleh HexLayout.
// token=0 berarti desert (tidak punya token angka).
public record TileRenderDTO(
    int coordX,
    int coordY,
    String terrain,
    int token,
    boolean hasRobber,
    double px,
    double py
) {}
 