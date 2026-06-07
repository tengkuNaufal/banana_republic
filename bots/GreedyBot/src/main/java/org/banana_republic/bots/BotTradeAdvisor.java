package org.banana_republic.bots;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import org.banana_republic.core.action.Action;
import org.banana_republic.player.Player;
import org.banana_republic.resource.ResourceType;

public final class BotTradeAdvisor {
    private static final Map<ResourceType, Integer> BALANCED_TARGET = requirements(1, 1, 1, 1, 1);

    private BotTradeAdvisor() {
    }

    static Action findDomesticTrade(Player active, List<Player> players, Map<ResourceType, Integer> activeTarget) {
        for (ResourceType want : ResourceType.values()) {
            if (active.getResourceCount(want) >= activeTarget.getOrDefault(want, 0)) {
                continue;
            }

            for (ResourceType give : ResourceType.values()) {
                if (give == want) {
                    continue;
                }

                for (int offeredAmount = 1; offeredAmount <= 2; offeredAmount++) {
                    if (active.getResourceCount(give) - offeredAmount < activeTarget.getOrDefault(give, 0)) {
                        continue;
                    }

                    Map<ResourceType, Integer> offered = bundle(give, offeredAmount);
                    Map<ResourceType, Integer> requested = bundle(want, 1);
                    if (!improves(active, requested, offered, activeTarget)) {
                        continue;
                    }

                    Player target = findAcceptingTarget(active, players, offered, requested);
                    if (target != null) {
                        return engine -> engine.domesticTrade(target, offered, requested);
                    }
                }
            }
        }
        return null;
    }

    static Map<ResourceType, Integer> requirements(int wood, int brick, int wheat, int iron, int banana) {
        Map<ResourceType, Integer> map = new EnumMap<>(ResourceType.class);
        putPositive(map, ResourceType.WOOD, wood);
        putPositive(map, ResourceType.BRICK, brick);
        putPositive(map, ResourceType.WHEAT, wheat);
        putPositive(map, ResourceType.IRON, iron);
        putPositive(map, ResourceType.BANANA, banana);
        return map;
    }

    private static Player findAcceptingTarget(
            Player active,
            List<Player> players,
            Map<ResourceType, Integer> offered,
            Map<ResourceType, Integer> requested
    ) {
        Player bestTarget = null;
        int bestGain = 0;

        for (Player candidate : players) {
            if (candidate == active || !canAfford(candidate, requested)) {
                continue;
            }

            int gain = utility(candidate, offered, BALANCED_TARGET)
                    - utility(candidate, requested, BALANCED_TARGET);
            if (gain > bestGain) {
                bestGain = gain;
                bestTarget = candidate;
            }
        }

        return bestTarget;
    }

    private static boolean improves(
            Player player,
            Map<ResourceType, Integer> received,
            Map<ResourceType, Integer> given,
            Map<ResourceType, Integer> target
    ) {
        return utility(player, received, target) > utility(player, given, target);
    }

    private static int utility(Player player, Map<ResourceType, Integer> resources, Map<ResourceType, Integer> target) {
        int score = 0;
        for (Map.Entry<ResourceType, Integer> entry : resources.entrySet()) {
            score += entry.getValue() * marginalValue(player, entry.getKey(), target);
        }
        return score;
    }

    private static int marginalValue(Player player, ResourceType resource, Map<ResourceType, Integer> target) {
        int current = player.getResourceCount(resource);
        int required = target.getOrDefault(resource, 0);
        if (current < required) {
            return 10 + (required - current);
        }
        if (current == required) {
            return 6;
        }
        if (current <= required + 2) {
            return 3;
        }
        return 1;
    }

    private static boolean canAfford(Player player, Map<ResourceType, Integer> resources) {
        for (Map.Entry<ResourceType, Integer> entry : resources.entrySet()) {
            if (player.getResourceCount(entry.getKey()) < entry.getValue()) {
                return false;
            }
        }
        return true;
    }

    private static Map<ResourceType, Integer> bundle(ResourceType resource, int amount) {
        Map<ResourceType, Integer> map = new EnumMap<>(ResourceType.class);
        map.put(resource, amount);
        return map;
    }

    private static void putPositive(Map<ResourceType, Integer> map, ResourceType resource, int amount) {
        if (amount > 0) {
            map.put(resource, amount);
        }
    }
}
