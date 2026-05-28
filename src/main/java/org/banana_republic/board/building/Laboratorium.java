package org.banana_republic.board.building;

import org.banana_republic.player.Player;

public class Laboratorium extends Building {
    public Laboratorium(Player owner) {
        super(owner);
    }

    @Override
    public int getVictoryPointValue() {
        return 2;
    }

    @Override
    public String getBuildingName() {
        return "Laboratorium";
    }
}
