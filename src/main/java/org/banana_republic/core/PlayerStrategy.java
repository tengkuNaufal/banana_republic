package org.banana_republic.core;

import org.banana_republic.core.action.Action;

public interface PlayerStrategy {
    Action takeTurn(GameState state);
}
