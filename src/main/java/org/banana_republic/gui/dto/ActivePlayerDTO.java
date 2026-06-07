package org.banana_republic.gui.dto;

import java.util.Map;

// RESPONSE (backend → GUI) — detail lengkap pemain aktif untuk bottom bar.
// resources: jumlah per jenis sumber daya, key adalah ResourceType.name().
// Dipisah dari PlayerSummaryDTO karena hanya pemain aktif yang melihat inventorinya sendiri.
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