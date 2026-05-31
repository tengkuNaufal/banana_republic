package org.banana_republic.board;

import java.util.Objects;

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

    @Override
    public boolean equals(Object obj){
        if (this == obj){
            return true;
        }
        if (!(obj instanceof HexCoordinate other)){
            return false;
        }

        return this.x == other.x && this.y == other.y;
    }

    @Override
    public int hashCode(){
        return Objects.hash(this.x, this.y);
    }
}
