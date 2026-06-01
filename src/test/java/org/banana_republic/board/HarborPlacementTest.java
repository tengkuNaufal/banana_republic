package org.banana_republic.board;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.banana_republic.board.harbor.Harbor;
import org.banana_republic.board.map.StandardMapGenerator;
import org.junit.jupiter.api.Test;

class HarborPlacementTest {

    @Test
    void standardHarborsStayOnOuterBoardEdges() {
        Board board = new StandardMapGenerator().generateBoard();

        for (Harbor harbor : board.getHarbors()) {
            assertFalse(hasTileAt(board, harbor.getCoordinate()));
            assertEquals(2, harbor.getAccessPoints().size());

            for (Intersection accessPoint : harbor.getAccessPoints()) {
                assertTrue(accessPoint.getAdjTiles().size() <= 2);
            }

            assertEquals(1, countTilesTouchingBoth(
                board,
                harbor.getAccessPoints().get(0),
                harbor.getAccessPoints().get(1)
            ));
        }
    }

    private boolean hasTileAt(Board board, HexCoordinate coordinate) {
        return board.getTiles().stream()
            .anyMatch(tile -> tile.getHexCoordinate().equals(coordinate));
    }

    private int countTilesTouchingBoth(Board board, Intersection a, Intersection b) {
        int count = 0;
        for (Tile tile : board.getTiles()) {
            boolean hasA = false;
            boolean hasB = false;
            for (Intersection point : tile.getAdjIntersections()) {
                hasA = hasA || point == a;
                hasB = hasB || point == b;
            }
            if (hasA && hasB) count++;
        }
        return count;
    }
}
