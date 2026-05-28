package org.banana_republic.core.action;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

import org.banana_republic.player.Player;
import org.banana_republic.resource.ResourceType;

public class DomesticTradeManager {

    public List<Player> getEligibleTargets(
            Player activePlayer,
            Map<ResourceType, Integer> requestedResources,
            List<Player> allPlayers
    ) {
        Objects.requireNonNull(activePlayer, "active player must not be null");
        Objects.requireNonNull(requestedResources, "requested resources must not be null");
        Objects.requireNonNull(allPlayers, "all players must not be null");

        return allPlayers.stream()
                .filter(player -> player != activePlayer)
                .filter(player -> canAfford(player, requestedResources))
                .collect(Collectors.toList());
    }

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

    private boolean canAfford(Player player, Map<ResourceType, Integer> resources) {
        return resources.entrySet().stream()
                .allMatch(entry -> player.getResourceCount(entry.getKey()) >= entry.getValue());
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
