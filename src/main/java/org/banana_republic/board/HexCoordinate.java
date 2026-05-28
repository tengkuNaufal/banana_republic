package org.banana_republic.board;

public final class HexCoordinate {
    public int x;
    public int y;

    public HexCoordinate(int x, int y){
        this.x = x;
        this.y = y;
    }

    public HexCoordinate neighbor(HexDirection direction){
        return new HexCoordinate(this.x + direction.dx, this.y + direction.dy);
    }
}
