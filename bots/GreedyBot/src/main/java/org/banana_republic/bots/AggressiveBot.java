package org.banana_republic.bots;

import java.util.Comparator;
import java.util.List;
import org.banana_republic.board.Board;
import org.banana_republic.board.Intersection;
import org.banana_republic.board.Path;
import org.banana_republic.board.Tile;
import org.banana_republic.board.building.Building;
import org.banana_republic.card.ExperimentCard;
import org.banana_republic.card.KnightCard;
import org.banana_republic.card.MonopolyCard;
import org.banana_republic.card.RoadBuildingCard;
import org.banana_republic.card.VictoryPointCard;
import org.banana_republic.core.GameState;
import org.banana_republic.core.PlayerStrategy;
import org.banana_republic.core.action.Action;
import org.banana_republic.player.Player;
import org.banana_republic.player.PlayerState;
import org.banana_republic.resource.ResourceType;
import org.banana_republic.utils.CardDeckEmptyException;

public class AggressiveBot implements PlayerStrategy {
    private static final List<ResourceType> CARD_RESOURCE_PRIORITY = List.of(
            ResourceType.IRON,
            ResourceType.WHEAT,
            ResourceType.BANANA);

    @Override
    public Action takeTurn(GameState state) {
        Player bot = state.getCurrentPlayer();
        Board board = state.getBoard();
        PlayerState playerState = bot instanceof PlayerState statePlayer ? statePlayer : null;

        Action monopolyAction = playMonopolyIfUseful(state, bot, playerState);
        if (monopolyAction != null) {
            return monopolyAction;
        }

        Action knightAction = playKnightIfUseful(state, bot, playerState);
        if (knightAction != null) {
            return knightAction;
        }

        Action roadBuildingAction = playRoadBuildingIfUseful(board, bot, playerState);
        if (roadBuildingAction != null) {
            return roadBuildingAction;
        }

        if (canAffordCard(bot) && state.getDeck().size() > 0) {
            return engine -> {
                try {
                    engine.drawExperimentCard();
                    engine.endTurn();
                } catch (CardDeckEmptyException e) {
                    throw new IllegalStateException("Deck kartu eksperimen kosong.", e);
                }
            };
        }

        Action domesticTradeForCard = BotTradeAdvisor.findDomesticTrade(
                bot, state.getAllPlayers(), BotTradeAdvisor.requirements(0, 0, 1, 1, 1));
        if (domesticTradeForCard != null && state.getDeck().size() > 0) {
            return domesticTradeForCard;
        }

        Action tradeForCard = tradeTowardCard(bot);
        if (tradeForCard != null && state.getDeck().size() > 0) {
            return tradeForCard;
        }

        if (canAfford(bot, 1, 1, 0, 0, 0)) {
            Path target = findBestBuildablePath(board, bot, List.of());
            if (target != null) {
                return engine -> engine.buildPipe(target);
            }
        }

        if (canAfford(bot, 1, 1, 1, 0, 1)) {
            Intersection target = findBestBuildableIntersection(board, bot);
            if (target != null) {
                return engine -> engine.buildSettlement(target);
            }
        }

        if (canAfford(bot, 0, 0, 2, 3, 0)) {
            Intersection target = findBestOwnBuilding(board, bot);
            if (target != null) {
                return engine -> engine.upgradeToLab(target);
            }
        }

        return null;
    }

    private Action playMonopolyIfUseful(GameState state, Player bot, PlayerState playerState) {
        MonopolyCard card = findCard(playerState, MonopolyCard.class);
        if (card == null) {
            return null;
        }

        ResourceType targetResource = findBestMonopolyResource(state, bot);
        if (targetResource == null) {
            return null;
        }

        return engine -> {
            card.setSelectedResource(targetResource);
            engine.playCard(card, bot);
        };
    }

    private Action playKnightIfUseful(GameState state, Player bot, PlayerState playerState) {
        KnightCard card = findCard(playerState, KnightCard.class);
        if (card == null) {
            return null;
        }

        Tile targetTile = findBestRobberTarget(state, bot);
        Player targetPlayer = targetTile == null ? null : findRichestVictimNearTile(targetTile, bot);
        if (targetTile == null) {
            return null;
        }

        return engine -> {
            card.setSelectedTile(targetTile);
            engine.playCard(card, targetPlayer);
        };
    }

    private Action playRoadBuildingIfUseful(Board board, Player bot, PlayerState playerState) {
        RoadBuildingCard card = findCard(playerState, RoadBuildingCard.class);
        if (card == null) {
            return null;
        }

        List<Path> paths = findRoadBuildingPaths(board, bot);
        if (paths.size() < 2) {
            return null;
        }

        return engine -> {
            card.setSelectedPath(paths.get(0), paths.get(1));
            engine.playCard(card, bot);
        };
    }

    private <T extends ExperimentCard> T findCard(PlayerState playerState, Class<T> type) {
        if (playerState == null) {
            return null;
        }

        for (ExperimentCard card : playerState.getCards()) {
            if (type.isInstance(card) && !(card instanceof VictoryPointCard)) {
                return type.cast(card);
            }
        }
        return null;
    }

    private ResourceType findBestMonopolyResource(GameState state, Player bot) {
        ResourceType bestResource = null;
        int bestAmount = 0;

        for (ResourceType resource : ResourceType.values()) {
            int amount = state.getAllPlayers().stream()
                    .filter(player -> player != bot)
                    .mapToInt(player -> player.getResourceCount(resource))
                    .sum();
            if (amount > bestAmount) {
                bestAmount = amount;
                bestResource = resource;
            }
        }

        return bestAmount > 0 ? bestResource : null;
    }

    private Tile findBestRobberTarget(GameState state, Player bot) {
        return state.getBoard().getTiles().stream()
                .filter(tile -> !tile.equals(state.getBoard().getRobberTile()))
                .filter(tile -> findRichestVictimNearTile(tile, bot) != null)
                .max(Comparator.comparingInt(tile -> resourceTotal(findRichestVictimNearTile(tile, bot))))
                .orElse(null);
    }

    private Player findRichestVictimNearTile(Tile tile, Player bot) {
        return List.of(tile.getAdjIntersections()).stream()
                .map(Intersection::getBuilding)
                .filter(building -> building != null && building.getOwner() != bot)
                .map(Building::getOwner)
                .distinct()
                .max(Comparator.comparingInt(this::resourceTotal))
                .orElse(null);
    }

    private int resourceTotal(Player player) {
        if (player == null) {
            return 0;
        }

        int total = 0;
        for (ResourceType resource : ResourceType.values()) {
            total += player.getResourceCount(resource);
        }
        return total;
    }

    private List<Path> findRoadBuildingPaths(Board board, Player bot) {
        Path first = findBestBuildablePath(board, bot, List.of());
        if (first == null) {
            return List.of();
        }

        List<Intersection> newAnchors = List.of(first.getIntersectionA(), first.getIntersectionB());
        Path second = board.getPaths().stream()
                .filter(path -> path != first)
                .filter(path -> path.getPipe() == null)
                .filter(path -> isPathAnchored(path, bot, newAnchors))
                .max(Comparator.comparingInt(path -> scorePath(path, bot)))
                .orElse(null);
        if (second == null) {
            return List.of();
        }

        return List.of(first, second);
    }

    private Path findBestBuildablePath(Board board, Player bot, List<Intersection> extraAnchors) {
        return board.getPaths().stream()
                .filter(path -> path.getPipe() == null)
                .filter(path -> isPathAnchored(path, bot, extraAnchors))
                .max(Comparator.comparingInt(path -> scorePath(path, bot)))
                .orElse(null);
    }

    private boolean isPathAnchored(Path path, Player bot, List<Intersection> extraAnchors) {
        return isBotAnchor(path.getIntersectionA(), bot)
                || isBotAnchor(path.getIntersectionB(), bot)
                || extraAnchors.contains(path.getIntersectionA())
                || extraAnchors.contains(path.getIntersectionB());
    }

    private boolean isBotAnchor(Intersection intersection, Player bot) {
        Building building = intersection.getBuilding();
        if (building != null && building.getOwner() == bot) {
            return true;
        }

        return intersection.getAdjPath().stream()
                .map(Path::getPipe)
                .anyMatch(pipe -> pipe != null && pipe.getOwner() == bot);
    }

    private int scorePath(Path path, Player bot) {
        int enemyContact = scoreEnemyContact(path.getIntersectionA(), bot)
                + scoreEnemyContact(path.getIntersectionB(), bot);
        int expansion = (int) path.getIntersectionA().getAdjPath().stream()
                .filter(candidate -> candidate.getPipe() == null)
                .count()
                + (int) path.getIntersectionB().getAdjPath().stream()
                        .filter(candidate -> candidate.getPipe() == null)
                        .count();
        return enemyContact * 4 + expansion;
    }

    private int scoreEnemyContact(Intersection intersection, Player bot) {
        Building building = intersection.getBuilding();
        if (building != null && building.getOwner() != bot) {
            return 3;
        }

        return (int) intersection.getAdjPath().stream()
                .map(Path::getPipe)
                .filter(pipe -> pipe != null && pipe.getOwner() != bot)
                .count();
    }

    private Intersection findBestBuildableIntersection(Board board, Player bot) {
        return board.getIntersections().stream()
                .filter(intersection -> intersection.getBuilding() == null)
                .filter(intersection -> intersection.getAdjPath().stream()
                        .map(Path::getPipe)
                        .anyMatch(pipe -> pipe != null && pipe.getOwner() == bot))
                .max(Comparator.comparingInt(intersection -> scoreEnemyContact(intersection, bot)))
                .orElse(null);
    }

    private Intersection findBestOwnBuilding(Board board, Player bot) {
        return board.getIntersections().stream()
                .filter(intersection -> intersection.getBuilding() != null)
                .filter(intersection -> intersection.getBuilding().getOwner() == bot)
                .findFirst()
                .orElse(null);
    }

    private boolean canAffordCard(Player player) {
        return canAfford(player, 0, 0, 1, 1, 1);
    }

    private boolean canAfford(Player player, int wood, int brick, int wheat, int iron, int banana) {
        return player.getResourceCount(ResourceType.WOOD) >= wood
                && player.getResourceCount(ResourceType.BRICK) >= brick
                && player.getResourceCount(ResourceType.WHEAT) >= wheat
                && player.getResourceCount(ResourceType.IRON) >= iron
                && player.getResourceCount(ResourceType.BANANA) >= banana;
    }

    private Action tradeTowardCard(Player player) {
        for (ResourceType want : CARD_RESOURCE_PRIORITY) {
            if (player.getResourceCount(want) >= 1) {
                continue;
            }

            for (ResourceType give : ResourceType.values()) {
                if (give == want) {
                    continue;
                }
                int keep = CARD_RESOURCE_PRIORITY.contains(give) ? 1 : 0;
                if (player.getResourceCount(give) >= keep + 4) {
                    return engine -> engine.maritimeTrade(give, 4, want);
                }
            }
        }
        return null;
    }
}
