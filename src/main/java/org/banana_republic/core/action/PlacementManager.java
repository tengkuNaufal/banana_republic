package org.banana_republic.core.action;

import org.banana_republic.board.Board;
import org.banana_republic.board.Intersection;
import org.banana_republic.board.Path;
import org.banana_republic.board.Tile;
import org.banana_republic.board.building.BuildingType;
import org.banana_republic.board.building.Laboratorium;
import org.banana_republic.board.building.TransportPipe;
import org.banana_republic.board.building.WatchPost;
import org.banana_republic.core.GameState;
import org.banana_republic.player.PlayerState;
import org.banana_republic.resource.ResourceType;

public class PlacementManager {
    // Placeholder 
    public void moveRobber(Board board, Tile targetTile) {
        if (board == null || targetTile == null) {
            throw new IllegalArgumentException("Board or tile cannot be null");
        }

        Tile robberTile = board.getRobberTile();

        if (robberTile == targetTile) {
            throw new IllegalArgumentException("Robber cannot stay on the same tile");
        }
        
        robberTile.setHasRobber(false);
        board.setRobberTile(targetTile);
        targetTile.setHasRobber(true);
    }

    // TODO: 
    public void buildPost(GameState state, Intersection selectedIntersect) {
        if (state == null) {
            throw new IllegalArgumentException("GameState cannot be null");
        }

        if (selectedIntersect == null) {
            throw new IllegalArgumentException("Selected intersection cannot be null");
        }

        if (state.getCurrentPlayer() == null) {
            throw new IllegalArgumentException("Current player cannot be null");
        }

        if (selectedIntersect.getBuilding() != null) {
            throw new IllegalArgumentException("This intersection already has a building");
        }

        for (Intersection adjIntersection : selectedIntersect.getAdjIntersection()) {
            if (adjIntersection != null && adjIntersection.getBuilding() != null) {
                throw new IllegalArgumentException("Distance rule violated");
            }
        }

        if (!hasConnectedPipe(selectedIntersect, state)) {
            throw new IllegalArgumentException("Watch Post must connect to your Transport Pipe");
        }

        if (state.getCurrentPlayer().getResourceCount(ResourceType.WOOD) < 1 || state.getCurrentPlayer().getResourceCount(ResourceType.BRICK) < 1 || state.getCurrentPlayer().getResourceCount(ResourceType.BANANA) < 1 || state.getCurrentPlayer().getResourceCount(ResourceType.WHEAT) < 1) {
            throw new IllegalArgumentException("Not enough resources to build Watch Post");
        }

        if (state.getCurrentPlayer() instanceof PlayerState playerState) {
            if (playerState.getRemaining(BuildingType.WATCHPOST) <= 0) {
                throw new IllegalArgumentException("No Watch Post remaining");
            }
        }

        chargeToBank(state, ResourceType.WOOD, 1);
        chargeToBank(state, ResourceType.BRICK, 1);
        chargeToBank(state, ResourceType.BANANA, 1);
        chargeToBank(state, ResourceType.WHEAT, 1);

        selectedIntersect.setBuilding(new WatchPost(state.getCurrentPlayer()));

        if (state.getCurrentPlayer() instanceof PlayerState playerState) {
            playerState.takeBuilding(BuildingType.WATCHPOST);
        }
    }

    // TODO: 
    public void buildLab(GameState state, Intersection selectedIntersect) {
        if (state == null) {
            throw new IllegalArgumentException("GameState cannot be null");
        }

        if (selectedIntersect == null) {
            throw new IllegalArgumentException("Selected intersection cannot be null");
        }

        if (state.getCurrentPlayer() == null) {
            throw new IllegalArgumentException("Current player cannot be null");
        }

        if (selectedIntersect.getBuilding() == null) {
            throw new IllegalArgumentException("There is no post to upgrade");
        }

        if (selectedIntersect.getBuilding().getOwner() != state.getCurrentPlayer()) {
            throw new IllegalArgumentException("You can only upgrade your own post");
        }

        if (!"Watch Post".equals(selectedIntersect.getBuilding().getBuildingName())) {
            throw new IllegalArgumentException("Only post can be upgraded to lab");
        }

        if (state.getCurrentPlayer().getResourceCount(ResourceType.IRON) < 3 || state.getCurrentPlayer().getResourceCount(ResourceType.WHEAT) < 2) {
            throw new IllegalArgumentException("Not enough resources to build Laboratory");
        }

        if (state.getCurrentPlayer() instanceof PlayerState playerState) {
            if (playerState.getRemaining(BuildingType.LABORATORY) <= 0) {
                throw new IllegalArgumentException("No lab remaining");
            }
        }

        chargeToBank(state, ResourceType.WHEAT, 2);
        chargeToBank(state, ResourceType.IRON, 3);

        selectedIntersect.setBuilding(new Laboratorium(state.getCurrentPlayer()));

        if (state.getCurrentPlayer() instanceof PlayerState playerState) {
            playerState.takeBuilding(BuildingType.LABORATORY);
            // Pos Pantau yang di-upgrade dikembalikan ke supply pemain.
            playerState.giveBackBuilding(BuildingType.WATCHPOST);
        }
    }

    // TODO: 
    public void buildPipe(GameState state, Path selectedPath) {
        if (state == null) {
            throw new IllegalArgumentException("GameState cannot be null");
        }

        if (selectedPath == null) {
            throw new IllegalArgumentException("Selected path cannot be null");
        }

        if (selectedPath.getPipe() != null) {
            throw new IllegalArgumentException("This path already has a pipe");
        }

        if (state.getCurrentPlayer() == null) {
            throw new IllegalArgumentException("Current player cannot be null");
        }

        if (state.getCurrentPlayer().getResourceCount(ResourceType.WOOD) < 1 || state.getCurrentPlayer().getResourceCount(ResourceType.BRICK) < 1) {
            throw new IllegalArgumentException("Not enough resources to build pipe");
        }

        chargeToBank(state, ResourceType.WOOD, 1);
        chargeToBank(state, ResourceType.BRICK, 1);

        selectedPath.setPipe(new TransportPipe(state.getCurrentPlayer()));
    }

    private void chargeToBank(GameState state, ResourceType type, int amount){
        state.getCurrentPlayer().removeResource(type, amount);
        state.getBank().returnResource(type, amount);
    }

    private boolean hasConnectedPipe(Intersection intersection, GameState state) {
        for (Path path : intersection.getAdjPath()) {
            if (path != null && path.getPipe() != null && path.getPipe().getOwner() == state.getCurrentPlayer()) {
                return true;
            }
        }
        return false;
    }
}
