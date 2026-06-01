package org.banana_republic.bots;

import org.banana_republic.board.Board;
import org.banana_republic.board.Intersection;
import org.banana_republic.board.Path;
import org.banana_republic.board.building.Building;
import org.banana_republic.board.building.WatchPost;
import org.banana_republic.core.GameState;
import org.banana_republic.core.PlayerStrategy;
import org.banana_republic.core.action.Action;
import org.banana_republic.player.Player;
import org.banana_republic.resource.ResourceType;

/**
 * GreedyBot: memaksimalkan produksi sumber daya dengan membangun sebanyak mungkin.
 * Prioritas: Lab > Pos Pantau > Pipa > Maritime Trade 4:1 > End Turn
 */
public class GreedyBot implements PlayerStrategy {

    @Override
    public Action takeTurn(GameState state) {
        Player bot = state.getCurrentPlayer();
        Board board = state.getBoard();

        // 1. Upgrade Pos Pantau ke Lab jika mampu
        if (canAfford(bot, 0, 0, 2, 3, 0)) {
            Intersection target = findOwnWatchPost(board, bot);
            if (target != null) {
                return engine -> { try { engine.upgradeToLab(target); } catch (Exception ignored) {} };
            }
        }

        // 2. Bangun Pos Pantau jika mampu dan ada lokasi valid
        if (canAfford(bot, 1, 1, 1, 0, 1)) {
            Intersection target = findBuildableIntersection(board, bot);
            if (target != null) {
                return engine -> { try { engine.buildSettlement(target); } catch (Exception ignored) {} };
            }
        }

        // 3. Bangun Pipa jika mampu dan ada lokasi valid
        if (canAfford(bot, 1, 1, 0, 0, 0)) {
            Path target = findBuildablePath(board, bot);
            if (target != null) {
                return engine -> { try { engine.buildPipe(target); } catch (Exception ignored) {} };
            }
        }

        // 4. Maritime trade 4:1: tukar surplus ke resource yang dibutuhkan
        for (ResourceType give : ResourceType.values()) {
            if (bot.getResourceCount(give) >= 4) {
                ResourceType want = findMostNeeded(bot, give);
                if (want != null) {
                    return engine -> { try { engine.maritimeTrade(give, 4, want); } catch (Exception ignored) {} };
                }
            }
        }

        return null; // tidak ada aksi berguna, akhiri giliran
    }

    // wood, brick, wheat, iron, banana
    private boolean canAfford(Player bot, int wood, int brick, int wheat, int iron, int banana) {
        return bot.getResourceCount(ResourceType.WOOD)   >= wood
            && bot.getResourceCount(ResourceType.BRICK)  >= brick
            && bot.getResourceCount(ResourceType.WHEAT)  >= wheat
            && bot.getResourceCount(ResourceType.IRON)   >= iron
            && bot.getResourceCount(ResourceType.BANANA) >= banana;
    }

    private Intersection findOwnWatchPost(Board board, Player bot) {
        for (Intersection inter : board.getIntersections()) {
            Building b = inter.getBuilding();
            if (b != null && b.getOwner() == bot && b instanceof WatchPost) {
                return inter;
            }
        }
        return null;
    }

    private Intersection findBuildableIntersection(Board board, Player bot) {
        for (Intersection inter : board.getIntersections()) {
            if (inter.getBuilding() != null) continue;
            if (hasAdjacentBuilding(inter)) continue;
            if (!hasAdjacentBotPipe(inter, bot)) continue;
            return inter;
        }
        return null;
    }

    private Path findBuildablePath(Board board, Player bot) {
        for (Path path : board.getPaths()) {
            if (path.getPipe() != null) continue;
            Intersection a = path.getIntersectionA();
            Intersection b = path.getIntersectionB();
            if (isBotAnchor(a, bot) || isBotAnchor(b, bot)) {
                return path;
            }
        }
        return null;
    }

    private boolean hasAdjacentBuilding(Intersection inter) {
        for (Intersection adj : inter.getAdjIntersection()) {
            if (adj != null && adj.getBuilding() != null) return true;
        }
        return false;
    }

    private boolean hasAdjacentBotPipe(Intersection inter, Player bot) {
        for (Path path : inter.getAdjPath()) {
            if (path.getPipe() != null && path.getPipe().getOwner() == bot) return true;
        }
        return false;
    }

    private boolean isBotAnchor(Intersection inter, Player bot) {
        Building b = inter.getBuilding();
        if (b != null && b.getOwner() == bot) return true;
        return hasAdjacentBotPipe(inter, bot);
    }

    private ResourceType findMostNeeded(Player bot, ResourceType exclude) {
        ResourceType needed = null;
        int minCount = Integer.MAX_VALUE;
        for (ResourceType type : ResourceType.values()) {
            if (type == exclude) continue;
            int count = bot.getResourceCount(type);
            if (count < minCount) {
                minCount = count;
                needed = type;
            }
        }
        return needed;
    }
}
