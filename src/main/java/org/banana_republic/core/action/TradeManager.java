package org.banana_republic.core.action;

import java.util.Collection;
import java.util.Map;
import java.util.Objects;

import org.banana_republic.board.harbor.Harbor;
import org.banana_republic.player.Player;
import org.banana_republic.resource.BankStorage;
import org.banana_republic.resource.ResourceType;

public class TradeManager {
    public static final int DEFAULT_MARITIME_RATIO = 4;

    public void domesticTrade(
            Player activePlayer,
            Player targetPlayer,
            Map<ResourceType, Integer> offeredResources,
            Map<ResourceType, Integer> requestedResources
    ) {
        validateDomesticTrade(activePlayer, targetPlayer, offeredResources, requestedResources);
        validatePlayerCanAfford(activePlayer, offeredResources, "active player");
        validatePlayerCanAfford(targetPlayer, requestedResources, "target player");

        removeResources(activePlayer, offeredResources);
        removeResources(targetPlayer, requestedResources);
        addResources(activePlayer, requestedResources);
        addResources(targetPlayer, offeredResources);
    }

    public void maritimeTrade(
            Player player,
            ResourceType offeredResource,
            int offeredAmount,
            ResourceType requestedResource,
            BankStorage bank,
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

    private void validateDomesticTrade(
            Player activePlayer,
            Player targetPlayer,
            Map<ResourceType, Integer> offeredResources,
            Map<ResourceType, Integer> requestedResources
    ) {
        Objects.requireNonNull(activePlayer, "active player must not be null");
        Objects.requireNonNull(targetPlayer, "target player must not be null");
        if (activePlayer == targetPlayer) {
            throw new IllegalArgumentException("players in a domestic trade must be different");
        }

        validateResourceBundle(offeredResources, "offered resources");
        validateResourceBundle(requestedResources, "requested resources");
        if (offeredResources.keySet().stream().anyMatch(requestedResources::containsKey)) {
            throw new IllegalArgumentException("domestic trade must exchange different resource types");
        }
    }

    private void validateResourceBundle(Map<ResourceType, Integer> resources, String name) {
        Objects.requireNonNull(resources, name + " must not be null");
        if (resources.isEmpty()) {
            throw new IllegalArgumentException(name + " must not be empty");
        }

        for (Map.Entry<ResourceType, Integer> entry : resources.entrySet()) {
            Objects.requireNonNull(entry.getKey(), name + " must not contain null resource type");
            if (entry.getValue() == null || entry.getValue() <= 0) {
                throw new IllegalArgumentException(name + " must contain positive amounts");
            }
        }
    }

    private void validatePlayerCanAfford(Player player, Map<ResourceType, Integer> resources, String playerLabel) {
        for (Map.Entry<ResourceType, Integer> entry : resources.entrySet()) {
            if (player.getResourceCount(entry.getKey()) < entry.getValue()) {
                throw new IllegalArgumentException(playerLabel + " does not have enough resources");
            }
        }
    }

    private void addResources(Player player, Map<ResourceType, Integer> resources) {
        for (Map.Entry<ResourceType, Integer> entry : resources.entrySet()) {
            player.addResource(entry.getKey(), entry.getValue());
        }
    }

    private void removeResources(Player player, Map<ResourceType, Integer> resources) {
        for (Map.Entry<ResourceType, Integer> entry : resources.entrySet()) {
            player.removeResource(entry.getKey(), entry.getValue());
        }
    }
}
