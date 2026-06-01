package org.banana_republic.gui.dto;

public record PluginStatusDTO(
    String fileName,
    String filePath,
    int loadedCardCount,
    String status
) {}
