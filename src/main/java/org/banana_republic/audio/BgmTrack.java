package org.banana_republic.audio;

public enum BgmTrack {
    MAIN_MENU("assets/audio/One_More_Gear_Turn.mp3"),
    GAME("assets/audio/Banana Scheme.mp3"),
    VICTORY("assets/audio/winning_game.mp3");

    private final String resourcePath;

    BgmTrack(String resourcePath) {
        this.resourcePath = resourcePath;
    }

    public String getResourcePath() {
        return resourcePath;
    }
}
