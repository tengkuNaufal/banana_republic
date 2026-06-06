package org.banana_republic.core;

import java.util.Map;
import org.banana_republic.player.Player;
import org.banana_republic.resource.ResourceType;

public class BotTradeOfferException extends RuntimeException {
    private final Player targetPlayer;
    private final Map<ResourceType, Integer> offeredResources;
    private final Map<ResourceType, Integer> requestedResources;

    public BotTradeOfferException(
            Player targetPlayer,
            Map<ResourceType, Integer> offeredResources,
            Map<ResourceType, Integer> requestedResources
    ) {
        super("Bot trade offer requires player response");
        this.targetPlayer = targetPlayer;
        this.offeredResources = Map.copyOf(offeredResources);
        this.requestedResources = Map.copyOf(requestedResources);
    }

    public Player getTargetPlayer() {
        return targetPlayer;
    }

    public Map<ResourceType, Integer> getOfferedResources() {
        return offeredResources;
    }

    public Map<ResourceType, Integer> getRequestedResources() {
        return requestedResources;
    }
}
