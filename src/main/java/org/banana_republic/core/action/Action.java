package org.banana_republic.core.action;

import org.banana_republic.core.GameEngine;

@FunctionalInterface
public interface Action {
    void execute(GameEngine engine);
}
