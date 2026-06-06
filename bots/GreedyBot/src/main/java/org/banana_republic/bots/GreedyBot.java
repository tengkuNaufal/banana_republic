package org.banana_republic.bots;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import org.banana_republic.board.Board;
import org.banana_republic.board.Intersection;
import org.banana_republic.board.Path;
import org.banana_republic.board.Tile;
import org.banana_republic.board.building.Building;
import org.banana_republic.board.building.WatchPost;
import org.banana_republic.core.GameState;
import org.banana_republic.core.PlayerStrategy;
import org.banana_republic.core.action.Action;
import org.banana_republic.player.Player;
import org.banana_republic.resource.ResourceType;
import org.banana_republic.utils.CardDeckEmptyException;

public class GreedyBot implements PlayerStrategy {
    private static final List<ResourceType> RESOURCE_PRIORITY = List.of(
            ResourceType.WHEAT,
            ResourceType.IRON,
            ResourceType.BANANA,
            ResourceType.WOOD,
            ResourceType.BRICK);

    @Override
    public Action takeTurn(GameState state) {
        Player bot = state.getCurrentPlayer();
        Board board = state.getBoard();

        if (canAfford(bot, 0, 0, 2, 3, 0)) {
            Intersection target = findBestOwnWatchPost(board, bot);
            if (target != null) {
                return engine -> engine.upgradeToLab(target);
            }
        }

        if (canAfford(bot, 1, 1, 1, 0, 1)) {
            Intersection target = findBestBuildableIntersection(board, bot);
            if (target != null) {
                return engine -> engine.buildSettlement(target);
            }
        }

        if (canAfford(bot, 1, 1, 0, 0, 0)) {
            Path target = findBestBuildablePath(board, bot);
            if (target != null) {
                return engine -> engine.buildPipe(target);
            }
        }

        if (canAfford(bot, 0, 0, 1, 1, 1) && state.getDeck().size() > 0) {
            return engine -> {
                try {
                    engine.drawExperimentCard();
                    engine.endTurn();
                } catch (CardDeckEmptyException e) {
                    throw new IllegalStateException("Deck kartu eksperimen kosong.", e);
                }
            };
        }

        Action trade = tradeTowardNextGoal(bot, state.getAllPlayers(), board, state.getDeck().size() > 0);
        if (trade != null) {
            return trade;
        }

        return null;
    }

    private boolean canAfford(Player player, int wood, int brick, int wheat, int iron, int banana) {
        return player.getResourceCount(ResourceType.WOOD) >= wood
                && player.getResourceCount(ResourceType.BRICK) >= brick
                && player.getResourceCount(ResourceType.WHEAT) >= wheat
                && player.getResourceCount(ResourceType.IRON) >= iron
                && player.getResourceCount(ResourceType.BANANA) >= banana;
    }

    private Action tradeTowardNextGoal(Player bot, List<Player> players, Board board, boolean deckAvailable) {
        if (findBestOwnWatchPost(board, bot) != null) {
            Action domesticTrade = BotTradeAdvisor.findDomesticTrade(
                    bot, players, BotTradeAdvisor.requirements(0, 0, 2, 3, 0));
            if (domesticTrade != null) {
                return domesticTrade;
            }
            Action trade = tradeToward(bot, 0, 0, 2, 3, 0);
            if (trade != null) {
                return trade;
            }
        }

        if (findBestBuildableIntersection(board, bot) != null) {
            Action domesticTrade = BotTradeAdvisor.findDomesticTrade(
                    bot, players, BotTradeAdvisor.requirements(1, 1, 1, 0, 1));
            if (domesticTrade != null) {
                return domesticTrade;
            }
            Action trade = tradeToward(bot, 1, 1, 1, 0, 1);
            if (trade != null) {
                return trade;
            }
        }

        if (findBestBuildablePath(board, bot) != null) {
            Action domesticTrade = BotTradeAdvisor.findDomesticTrade(
                    bot, players, BotTradeAdvisor.requirements(1, 1, 0, 0, 0));
            if (domesticTrade != null) {
                return domesticTrade;
            }
            Action trade = tradeToward(bot, 1, 1, 0, 0, 0);
            if (trade != null) {
                return trade;
            }
        }

        if (deckAvailable) {
            Action domesticTrade = BotTradeAdvisor.findDomesticTrade(
                    bot, players, BotTradeAdvisor.requirements(0, 0, 1, 1, 1));
            if (domesticTrade != null) {
                return domesticTrade;
            }
            return tradeToward(bot, 0, 0, 1, 1, 1);
        }

        return null;
    }

    private Action tradeToward(Player bot, int wood, int brick, int wheat, int iron, int banana) {
        for (ResourceType want : RESOURCE_PRIORITY) {
            if (bot.getResourceCount(want) >= requiredFor(want, wood, brick, wheat, iron, banana)) {
                continue;
            }

            for (ResourceType give : ResourceType.values()) {
                if (give == want) {
                    continue;
                }
                int keep = requiredFor(give, wood, brick, wheat, iron, banana);
                if (bot.getResourceCount(give) >= keep + 4) {
                    return engine -> engine.maritimeTrade(give, 4, want);
                }
            }
        }
        return null;
    }

    private int requiredFor(ResourceType resource, int wood, int brick, int wheat, int iron, int banana) {
        return switch (resource) {
            case WOOD -> wood;
            case BRICK -> brick;
            case WHEAT -> wheat;
            case IRON -> iron;
            case BANANA -> banana;
        };
    }

    private Intersection findBestOwnWatchPost(Board board, Player bot) {
        return board.getIntersections().stream()
                .filter(intersection -> intersection.getBuilding() instanceof WatchPost)
                .filter(intersection -> intersection.getBuilding().getOwner() == bot)
                .max(Comparator.comparingInt(intersection -> scoreIntersection(board, intersection)))
                .orElse(null);
    }

    private Intersection findBestBuildableIntersection(Board board, Player bot) {
        return board.getIntersections().stream()
                .filter(intersection -> intersection.getBuilding() == null)
                .filter(intersection -> hasAdjacentBotPipe(intersection, bot))
                .max(Comparator.comparingInt(intersection -> scoreIntersection(board, intersection)))
                .orElse(null);
    }

    private Path findBestBuildablePath(Board board, Player bot) {
        return board.getPaths().stream()
                .filter(path -> path.getPipe() == null)
                .filter(path -> isBotAnchor(path.getIntersectionA(), bot) || isBotAnchor(path.getIntersectionB(), bot))
                .max(Comparator.comparingInt(path -> scorePath(board, path)))
                .orElse(null);
    }

    private boolean hasAdjacentBotPipe(Intersection intersection, Player bot) {
        return intersection.getAdjPath().stream()
                .anyMatch(path -> path.getPipe() != null && path.getPipe().getOwner() == bot);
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

    private int scorePath(Board board, Path path) {
        int endpointScore = scoreIntersection(board, path.getIntersectionA())
                + scoreIntersection(board, path.getIntersectionB());
        int expansionScore = (int) path.getIntersectionA().getAdjPath().stream()
                .filter(candidate -> candidate.getPipe() == null)
                .count()
                + (int) path.getIntersectionB().getAdjPath().stream()
                        .filter(candidate -> candidate.getPipe() == null)
                        .count();
        return endpointScore * 3 + expansionScore;
    }

    private int scoreIntersection(Board board, Intersection intersection) {
        List<Tile> adjacentTiles = new ArrayList<>();
        for (Tile tile : board.getTiles()) {
            if (List.of(tile.getAdjIntersections()).contains(intersection)) {
                adjacentTiles.add(tile);
            }
        }

        int productionScore = adjacentTiles.stream()
                .mapToInt(tile -> productionWeight(tile.getToken()))
                .sum();
        int diversityScore = (int) adjacentTiles.stream()
                .map(Tile::getResource)
                .distinct()
                .count();
        return productionScore * 2 + diversityScore;
    }

    private int productionWeight(int token) {
        return switch (token) {
            case 6, 8 -> 5;
            case 5, 9 -> 4;
            case 4, 10 -> 3;
            case 3, 11 -> 2;
            case 2, 12 -> 1;
            default -> 0;
        };
    }
}
