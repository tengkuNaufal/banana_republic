package org.banana_republic.gui.dto;

import java.util.List;

// RESPONSE (backend → GUI) — seluruh state yang dibutuhkan layar Game untuk render.
// Ini satu-satunya DTO yang dikirim dari getGameState() di GUIBridge.
// logbook: entri terbaru di atas, maks ~10 entri yang ditampilkan.
// longestRoadHolder / largestArmyHolder: nama pemain pemegang Kartu Spesial,
// null jika belum ada yang memenuhi syarat (Jalan Terpanjang ≥5, Pasukan Terbesar ≥3 Knight).
public record GameStateDTO(
    List<TileRenderDTO> tiles,
    List<IntersectionRenderDTO> intersections,
    List<PathRenderDTO> paths,
    List<HarborRenderDTO> harbors,
    List<PlayerSummaryDTO> players,
    ActivePlayerDTO activePlayer,
    List<String> logbook,
    String longestRoadHolder,
    String largestArmyHolder
) {}