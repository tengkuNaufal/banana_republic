package org.banana_republic.gui.dto;

import java.util.Map;

// REQUEST (GUI → backend) — respons dari pemain non-aktif terhadap penawaran trade.
// action      : "ACCEPT", "REJECT", atau "COUNTER".
// counterOffer / counterRequest : diisi saat action="COUNTER", null otherwise.
public record TradeResponseDTO(
    String action,
    Map<String, Integer> counterOffer,
    Map<String, Integer> counterRequest
) {}