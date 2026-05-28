package org.banana_republic.board;

import org.banana_republic.board.building.TransportPipe;

public final class Path {
    private Intersection intersectionA;
    private Intersection intersectionB;
    private TransportPipe pipe;

    public Path(Intersection intersectionA, Intersection intersectionB){
        this.intersectionA = intersectionA;
        this.intersectionB = intersectionB;
        this.pipe = null;
    }

    public TransportPipe getPipe(){
        return this.pipe;
    }

    public void setPipe(TransportPipe pipe){
        this.pipe = pipe;
    }

    public Intersection getIntersectionA(){
        return this.intersectionA;
    }

    public Intersection getIntersectionB(){
        return this.intersectionA;
    }
}
