package org.banana_republic.gui.dto;

import java.util.Map;

public record ActivePlayerDTO(
    String name,
    String color,
    Map<String, Integer> resources,
    int devCardCount,
    int timerSeconds,
    int pipesRemaining,
    int watchPostsRemaining,
    int labsRemaining
) {}