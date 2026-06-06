package org.banana_republic.gui.dto;

import java.util.Map;

// RESPONSE (backend → GUI) — satu pemain non-aktif di Trade Dialog.
// resources: inventori pemain ini, key = ResourceType.name().
// eligible : true jika pemain ini punya resource yang diminta pemain aktif (diupdate saat offer berubah).
public record TradePlayerDTO(
    String name,
    String color,
    Map<String, Integer> resources,
    boolean eligible,
    boolean bot
) {}
