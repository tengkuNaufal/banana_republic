package org.banana_republic.card;

import org.banana_republic.core.GameState;
import org.banana_republic.player.Player;
import org.banana_republic.resource.ResourceType;

public class MonopolyCard implements ExperimentCard {
    private ResourceType selectedResource;
    
    public void setSelectedResource(ResourceType selectedResource) {
        this.selectedResource = selectedResource;
    }

    @Override
    public String getCardName() {
        return "Monopoly Card";
    };

    @Override
    public String getDescription() {
        return "Mendapatkan sumber daya pilihan dari semua Pemain";
    };

    @Override
    public void applyEffect(GameState state, Player player) {
        // TODO: Review
        if (selectedResource == null) {
            throw new IllegalArgumentException("Resource not selected");
        }

        if (player == null) {
            throw new IllegalArgumentException("Player has not been selected");
        }        

        state.getAllPlayers().stream()
            .filter(otherPlayer -> otherPlayer != player)
            .filter(otherPlayer -> otherPlayer.getResourceCount(selectedResource) > 0)
            .forEach(otherPlayer -> {
                int amount = otherPlayer.getResourceCount(selectedResource);

                otherPlayer.removeResource(selectedResource, amount);
                player.addResource(selectedResource, amount);
            }
        );
    };     
}
