package org.banana_republic.board;

import org.banana_republic.board.building.TransportPipe;

public class Path {
    private Intersection pointA;
    private Intersection pointB;
    private TransportPipe pipe;

    public Path(Intersection intersectionA, Intersection intersectionB){
        this.pointA = intersectionA;
        this.pointB = intersectionB;
        this.pipe = null;
    }

    public TransportPipe getPipe(){
        return this.pipe;
    }

    public void setPipe(TransportPipe pipe){
        this.pipe = pipe;
    }
}
