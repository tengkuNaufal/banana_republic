package org.banana_republic.gui.dto;

import java.util.List;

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