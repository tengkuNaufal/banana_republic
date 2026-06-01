package org.banana_republic.bots;

import org.banana_republic.board.Board;
import org.banana_republic.board.Intersection;
import org.banana_republic.board.Tile;
import org.banana_republic.board.building.Building;
import org.banana_republic.card.ExperimentCard;
import org.banana_republic.card.KnightCard;
import org.banana_republic.core.GameState;
import org.banana_republic.core.PlayerStrategy;
import org.banana_republic.core.action.Action;
import org.banana_republic.player.Player;
import org.banana_republic.player.PlayerState;
import org.banana_republic.resource.ResourceType;

import java.util.List;
import java.util.Optional;

/**
 * AggressiveBot: memaksimalkan Kartu Temuan dan Kartu Penjaga.
 * Prioritas: Main Knight Card > Beli Kartu Temuan > Maritime Trade > End Turn
 */
public class AggressiveBot implements PlayerStrategy {

    @Override
    public Action takeTurn(GameState state) {
        Player bot = state.getCurrentPlayer();

        if (!(bot instanceof PlayerState ps)) {
            return null;
        }

        // 1. Main Kartu Penjaga (Knight Card) jika ada di tangan
        Optional<ExperimentCard> knightOpt = ps.getCards().stream()
            .filter(c -> c instanceof KnightCard)
            .findFirst();

        if (knightOpt.isPresent()) {
            KnightCard knight = (KnightCard) knightOpt.get();
            Board board = state.getBoard();
            Tile target = findBestRobberTarget(board, bot, state.getAllPlayers());
            if (target != null) {
                knight.setSelectedTile(target);
                Player victim = findVictimNearTile(target, bot);
                return engine -> {
                    try { engine.playCard(knight, victim); } catch (Exception ignored) {}
                };
            }
        }

        // 2. Beli Kartu Temuan jika mampu dan deck tidak kosong
        if (canAffordCard(bot) && state.getDeck().size() > 0) {
            return engine -> {
                try { engine.drawExperimentCard(); } catch (Throwable ignored) {}
            };
        }

        // 3. Maritime trade 4:1 untuk mendapatkan Iron + Banana + Wheat
        ResourceType needed = findNeededForCard(bot);
        if (needed != null) {
            for (ResourceType give : ResourceType.values()) {
                if (give == needed) continue;
                if (bot.getResourceCount(give) >= 4) {
                    ResourceType finalNeeded = needed;
                    return engine -> {
                        try { engine.maritimeTrade(give, 4, finalNeeded); } catch (Exception ignored) {}
                    };
                }
            }
        }

        return null; // akhiri giliran
    }

    private boolean canAffordCard(Player bot) {
        return bot.getResourceCount(ResourceType.IRON)   >= 1
            && bot.getResourceCount(ResourceType.BANANA) >= 1
            && bot.getResourceCount(ResourceType.WHEAT)  >= 1;
    }

    private ResourceType findNeededForCard(Player bot) {
        if (bot.getResourceCount(ResourceType.IRON)   < 1) return ResourceType.IRON;
        if (bot.getResourceCount(ResourceType.BANANA) < 1) return ResourceType.BANANA;
        if (bot.getResourceCount(ResourceType.WHEAT)  < 1) return ResourceType.WHEAT;
        return null; // sudah punya semua
    }

    private Tile findBestRobberTarget(Board board, Player bot, List<Player> allPlayers) {
        Tile currentRobber = board.getRobberTile();

        // Cari tile yang ada bangunan lawan (bukan bot sendiri)
        for (Tile tile : board.getTiles()) {
            if (tile == currentRobber) continue;
            for (Intersection inter : tile.getAdjIntersections()) {
                if (inter == null) continue;
                Building b = inter.getBuilding();
                if (b != null && b.getOwner() != bot) {
                    return tile;
                }
            }
        }

        // Fallback: tile mana pun yang bukan current robber
        return board.getTiles().stream()
            .filter(t -> t != currentRobber)
            .findFirst()
            .orElse(null);
    }

    private Player findVictimNearTile(Tile tile, Player bot) {
        Player richest = null;
        int maxResources = 0;

        for (Intersection inter : tile.getAdjIntersections()) {
            if (inter == null) continue;
            Building b = inter.getBuilding();
            if (b == null || b.getOwner() == bot) continue;

            Player candidate = b.getOwner();
            int total = totalResources(candidate);
            if (total > maxResources) {
                maxResources = total;
                richest = candidate;
            }
        }
        return richest;
    }

    private int totalResources(Player player) {
        int total = 0;
        for (ResourceType type : ResourceType.values()) {
            total += player.getResourceCount(type);
        }
        return total;
    }
}
