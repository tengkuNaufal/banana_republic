package org.banana_republic.core.resource;

import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.ToIntFunction;

import org.banana_republic.board.Board;
import org.banana_republic.board.Intersection;
import org.banana_republic.board.Path;
import org.banana_republic.board.building.Building;
import org.banana_republic.board.building.TransportPipe;
import org.banana_republic.card.ExperimentCard;
import org.banana_republic.card.VictoryPointCard;
import org.banana_republic.player.Player;
import org.banana_republic.player.PlayerState;

public class ScoreManager {

    public static final int WINNING_SCORE = 10;
    public static final int SPECIAL_CARD_POINTS = 2;
    public static final int MIN_LONGEST_ROAD = 5;
    public static final int MIN_LARGEST_ARMY = 3;

    private Player longestRoadHolder;
    private Player largestArmyHolder;

    public int calculateScore(Player player, Board board) {
        return calculatePublicScore(player, board) + hiddenVictoryPointScore(player);
    }

    public int calculatePublicScore(Player player, Board board) {
        Objects.requireNonNull(player, "player must not be null");
        Objects.requireNonNull(board, "board must not be null");
        return buildingScore(player, board) + specialCardScore(player);
    }

    public Map<Player, Integer> calculateScores(List<Player> players, Board board) {
        Objects.requireNonNull(players, "players must not be null");
        Map<Player, Integer> scores = new LinkedHashMap<>();
        for (Player player : players) {
            scores.put(player, calculateScore(player, board));
        }
        return scores;
    }

    public boolean hasWon(Player player, Board board) {
        return calculateScore(player, board) >= WINNING_SCORE;
    }

    public Player findWinner(List<Player> players, Board board) {
        Objects.requireNonNull(players, "players must not be null");
        for (Player player : players) {
            if (hasWon(player, board)) {
                return player;
            }
        }
        return null;
    }

    public int buildingScore(Player player, Board board) {
        Objects.requireNonNull(player, "player must not be null");
        Objects.requireNonNull(board, "board must not be null");

        int total = 0;
        for (Intersection intersection : board.getIntersections()) {
            if (intersection == null) continue;
            Building building = intersection.getBuilding();
            if (building == null) continue;
            if (building.getOwner() != player) continue;
            total += building.getVictoryPointValue();
        }
        return total;
    }

    public int specialCardScore(Player player) {
        int total = 0;
        if (player == longestRoadHolder) total += SPECIAL_CARD_POINTS;
        if (player == largestArmyHolder) total += SPECIAL_CARD_POINTS;
        return total;
    }

    public int hiddenVictoryPointScore(Player player) {
        if (!(player instanceof PlayerState state)) return 0;
        int count = 0;
        for (ExperimentCard card : state.getCards()) {
            if (card instanceof VictoryPointCard) count++;
        }
        return count;
    }

    public void updateLongestRoad(List<Player> players, Board board) {
        Objects.requireNonNull(board, "board must not be null");
        Map<Player, Integer> roadLengths = new LinkedHashMap<>();
        for (Player player : players) {
            int length = longestRoadOf(player, board);
            roadLengths.put(player, length);
            if (player instanceof PlayerState state) {
                state.updateLongestRoad(length);
            }
        }

        longestRoadHolder = recomputeHolder(
                players, longestRoadHolder, MIN_LONGEST_ROAD, player -> roadLengths.getOrDefault(player, 0));
    }

    public Player getLongestRoadHolder() {
        return longestRoadHolder;
    }

    public int longestRoadOf(Player player, Board board) {
        Objects.requireNonNull(player, "player must not be null");
        Objects.requireNonNull(board, "board must not be null");

        int longest = 0;
        for (Intersection start : board.getIntersections()) {
            if (start == null) continue;
            longest = Math.max(longest, walkRoad(start, player, new HashSet<>(), true));
        }
        return longest;
    }

    private int walkRoad(Intersection node, Player player, Set<Path> used, boolean isStart) {
        if (!isStart && isRoadBlocked(node, player)) {
            return 0;
        }

        int best = 0;
        for (Path path : node.getAdjPath()) {
            if (path == null) continue;
            if (!ownsPipe(path, player)) continue;
            if (!used.add(path)) continue;

            Intersection next = opposite(path, node);
            best = Math.max(best, 1 + walkRoad(next, player, used, false));

            used.remove(path);
        }
        return best;
    }

    private boolean ownsPipe(Path path, Player player) {
        TransportPipe pipe = path.getPipe();
        return pipe != null && pipe.getOwner() == player;
    }

    private boolean isRoadBlocked(Intersection node, Player player) {
        Building building = node.getBuilding();
        return building != null && building.getOwner() != player;
    }

    private Intersection opposite(Path path, Intersection node) {
        return (path.getIntersectionA() == node) ? path.getIntersectionB() : path.getIntersectionA();
    }

    public void updateLargestArmy(List<Player> players) {
        largestArmyHolder = recomputeHolder(
                players, largestArmyHolder, MIN_LARGEST_ARMY, this::usedKnights);
    }

    public Player getLargestArmyHolder() {
        return largestArmyHolder;
    }

    private Player recomputeHolder(
            List<Player> players, Player holder, int threshold, ToIntFunction<Player> metric) {
        Objects.requireNonNull(players, "players must not be null");

        // Pemegang lama kehilangan kartu bila tak lagi memenuhi ambang minimal.
        int holderValue = (holder != null) ? metric.applyAsInt(holder) : 0;
        if (holder != null && holderValue < threshold) {
            holder = null;
            holderValue = 0;
        }

        // Cari penantang dengan capaian tertinggi yang melampaui pemegang saat ini.
        Player challenger = null;
        int bestValue = holderValue;
        boolean tied = false;
        for (Player player : players) {
            if (player == holder) continue;
            int value = metric.applyAsInt(player);
            if (value < threshold) continue;
            if (value > bestValue) {
                challenger = player;
                bestValue = value;
                tied = false;
            } else if (value == bestValue) {
                tied = true;
            }
        }

        // Hanya berpindah bila penantang melampaui pemegang secara unik (tanpa seri).
        if (challenger != null && !tied) {
            return challenger;
        }
        return holder;
    }

    private int usedKnights(Player player) {
        return (player instanceof PlayerState state) ? state.getUsedKnights() : 0;
    }
}
