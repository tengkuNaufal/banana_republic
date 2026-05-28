package org.banana_republic.board.building;

import org.banana_republic.player.Player;

public class WatchPost extends Building {
    public WatchPost(Player owner) {
        super(owner);
    }

    @Override
    public int getVictoryPointValue() {
        return 1;
    }

    @Override
    public String getBuildingName() {
        return "Watch Post";
    }
}
