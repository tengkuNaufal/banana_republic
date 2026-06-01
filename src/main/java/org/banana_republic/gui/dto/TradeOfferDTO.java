package org.banana_republic.gui.dto;

import java.util.Map;

// REQUEST (GUI → backend) — penawaran trade yang dikirim saat submit.
// offered       : resource yang diberikan pemain aktif, key = ResourceType.name().
// requested     : resource yang diminta pemain aktif, key = ResourceType.name().
// targetPlayer  : nama pemain target (null berarti Maritime Trade dengan bank).
public record TradeOfferDTO(
    Map<String, Integer> offered,
    Map<String, Integer> requested,
    String targetPlayer
) {}