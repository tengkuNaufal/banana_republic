package org.banana_republic.audio;

public enum SfxEvent {
    DICE_ROLL("assets/audio/roll_dice.mp3"),
    BUILD("assets/audio/building_sound.mp3"),
    ROBBER("assets/audio/sfx_robber.wav"),
    STEAL("assets/audio/sfx_steal.wav"),
    CARD_DRAW("assets/audio/sfx_card.wav"),
    TRADE("assets/audio/sfx_trade.wav"),
    TURN_END("assets/audio/sfx_turn.wav"),
    VICTORY("assets/audio/sfx_victory.wav"),
    BUTTON_CLICK("assets/audio/sfx_click.wav");

    private final String resourcePath;

    SfxEvent(String resourcePath) {
        this.resourcePath = resourcePath;
    }

    public String getResourcePath() {
        return resourcePath;
    }
}
