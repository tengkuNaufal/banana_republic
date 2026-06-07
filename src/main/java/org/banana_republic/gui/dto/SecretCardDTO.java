package org.banana_republic.gui.dto;

public record SecretCardDTO(
    String title,
    String subtitle,
    String cardType,
    int    victoryPointValue
) {}
