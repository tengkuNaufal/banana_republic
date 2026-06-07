package org.banana_republic.gui.dto;

import java.util.List;

public record GameResultDTO(
    String                winnerName,
    int                   totalPlayTimeSeconds,
    List<PlayerResultDTO> results
) {}
