package org.banana_republic.board;

public enum HexDirection {
    RIGHTUP(0, 1),
    RIGHT(1, 0),
    RIGHTDOWN(1, -1),
    LEFTDOWN(0, -1),
    LEFT(-1, 0),
    LEFTUP(-1, 1);

    public int dx;
    public int dy;

    HexDirection(int dx, int dy) {
        this.dx = dx;
        this.dy = dy;
    }
}
