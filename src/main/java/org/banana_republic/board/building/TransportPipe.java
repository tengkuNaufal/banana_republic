package org.banana_republic.board.building;

import org.banana_republic.player.Player;

public class TransportPipe extends Building {
    public TransportPipe(Player owner) {
        super(owner);
    }

    @Override
    public int getVictoryPointValue() {
        return 0;
    }

    @Override
    public String getBuildingName() {
        return "Transport Pipe";
    }
}
