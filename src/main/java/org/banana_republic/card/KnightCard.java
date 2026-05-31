package org.banana_republic.card;

import java.util.Arrays;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

import org.banana_republic.board.Tile;
import org.banana_republic.core.GameState;
import static org.banana_republic.core.GameState.placementManager;
import org.banana_republic.player.Player;
import org.banana_republic.resource.ResourceType;

public class KnightCard implements ExperimentCard {
    private Tile selectedTile;

    public void setSelectedTile(Tile selectedTile) {
        this.selectedTile = selectedTile;
    }

    @Override
    public String getCardName() {
        return "Knight Card";
    };

    @Override
    public String getDescription() {
        return "Memindahkan Nimon Ungu";
    };

    @Override
    public void applyEffect(GameState state, Player player) {
        // TODO: Review
        if (selectedTile == null) {
            throw new IllegalArgumentException("Tile has not been selected");
        }

        if (player == null) {
            throw new IllegalArgumentException("Player has not been selected");
        }

        placementManager.moveRobber(state.getBoard(), selectedTile);        
        List<ResourceType> availableResource = Arrays.stream(ResourceType.values()).filter(type -> player.getResourceCount(type) > 0).toList();

        if (availableResource.isEmpty()) {
            return;
        }

        ResourceType selectedResource = availableResource.get(ThreadLocalRandom.current().nextInt(availableResource.size()));
        player.removeResource(selectedResource, 1);
        state.getCurrentPlayer().addResource(selectedResource, 1);

        this.selectedTile = null;
    };      
}
