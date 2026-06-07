package org.banana_republic.gui.dto;

import java.util.List;

public record VictoryDeclarationDTO(
    String              playerName,
    int                 totalVictoryPoints,
    int                 publicPoints,
    int                 secretCardPoints,
    List<SecretCardDTO> secretCards
) {}
