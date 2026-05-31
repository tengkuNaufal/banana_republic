package org.banana_republic.card;

import org.banana_republic.board.Path;
import org.banana_republic.board.building.BuildingType;
import org.banana_republic.board.building.TransportPipe;
import org.banana_republic.core.GameState;
import org.banana_republic.player.Player;
import org.banana_republic.player.PlayerState;

public class RoadBuildingCard implements ExperimentCard {
    private Path firstSelectedPath;
    private Path secondSelectedPath;
    
    public void setSelectedPath(Path first, Path second) {
        this.firstSelectedPath = first;
        this.secondSelectedPath = second;
    }

    @Override
    public String getCardName() {
        return "Road Building Card";
    };

    @Override
    public String getDescription() {
        return "Pemain boleh langsung menempatkan 2 Pipa Transportasi baru secara gratis";
    };

    @Override
    public void applyEffect(GameState state, Player player) {
        // TODO:
        if (state == null) {
            throw new IllegalArgumentException("GameState cannot be null");
        }

        if (player == null) {
            throw new IllegalArgumentException("Player cannot be null");
        }

        if (firstSelectedPath == null || secondSelectedPath == null) {
            throw new IllegalArgumentException("Two paths must be selected");
        }

        if (firstSelectedPath == secondSelectedPath) {
            throw new IllegalArgumentException("Selected paths must be different");
        }

        if (firstSelectedPath.getPipe() != null || secondSelectedPath.getPipe() != null) {
            throw new IllegalArgumentException("Selected path already has a pipe");
        }

        if (player instanceof PlayerState playerState) {
            if (playerState.getRemaining(BuildingType.TRANSPORT_PIPE) < 2) {
                throw new IllegalArgumentException("Not enough pipe supply");
            }

            firstSelectedPath.setPipe(new TransportPipe(player));
            secondSelectedPath.setPipe(new TransportPipe(player));

            playerState.takeBuilding(BuildingType.TRANSPORT_PIPE);
            playerState.takeBuilding(BuildingType.TRANSPORT_PIPE);

        } else {
            firstSelectedPath.setPipe(new TransportPipe(player));
            secondSelectedPath.setPipe(new TransportPipe(player));
        }

        this.firstSelectedPath = null;
        this.secondSelectedPath = null;
    };  
}
