package org.banana_republic.core.action;

import java.util.Collection;
import java.util.Objects;

import org.banana_republic.board.harbor.Harbor;
import org.banana_republic.player.Player;
import org.banana_republic.resource.Bank;
import org.banana_republic.resource.ResourceType;

public class MaritimeTradeManager {
    public static final int DEFAULT_MARITIME_RATIO = 4;

    public void maritimeTrade(
            Player player,
            ResourceType offeredResource,
            int offeredAmount,
            ResourceType requestedResource,
            Bank bank,
            Collection<Harbor> availableHarbors
    ) {
        Objects.requireNonNull(player, "player must not be null");
        Objects.requireNonNull(offeredResource, "offered resource must not be null");
        Objects.requireNonNull(requestedResource, "requested resource must not be null");
        Objects.requireNonNull(bank, "bank must not be null");
        if (offeredAmount <= 0) {
            throw new IllegalArgumentException("offered amount must be positive");
        }
        if (offeredResource == requestedResource) {
            throw new IllegalArgumentException("maritime trade must exchange different resource types");
        }

        int ratio = determineMaritimeRatio(player, offeredResource, availableHarbors);
        if (offeredAmount != ratio) {
            throw new IllegalArgumentException("offered amount must match the required maritime trade ratio");
        }
        if (player.getResourceCount(offeredResource) < offeredAmount) {
            throw new IllegalArgumentException("player does not have enough offered resource");
        }
        if (!bank.hasResource(requestedResource, 1)) {
            throw new IllegalArgumentException("bank does not have requested resource");
        }

        player.removeResource(offeredResource, offeredAmount);
        bank.returnResource(offeredResource, offeredAmount);
        bank.takeResource(requestedResource, 1);
        player.addResource(requestedResource, 1);
    }

    public int determineMaritimeRatio(
            Player player,
            ResourceType offeredResource,
            Collection<Harbor> availableHarbors
    ) {
        Objects.requireNonNull(player, "player must not be null");
        Objects.requireNonNull(offeredResource, "offered resource must not be null");
        if (availableHarbors == null || availableHarbors.isEmpty()) {
            return DEFAULT_MARITIME_RATIO;
        }

        return availableHarbors.stream()
                .filter(Objects::nonNull)
                .filter(harbor -> harbor.canBeUsedBy(player))
                .filter(harbor -> harbor.getType().accepts(offeredResource))
                .mapToInt(harbor -> harbor.getType().getRatio())
                .min()
                .orElse(DEFAULT_MARITIME_RATIO);
    }
}
