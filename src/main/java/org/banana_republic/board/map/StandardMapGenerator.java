package org.banana_republic.board.map;

import java.util.ArrayList;
import java.util.List;

import org.banana_republic.board.Board;
import org.banana_republic.board.Tile;
import org.banana_republic.board.harbor.HarborConfig;

public class StandardMapGenerator implements MapGeneratorPlugin {

    @Override
    public Board generateBoard(){
        List<Tile> tileDefinitions = new ArrayList<>();
        List<HarborConfig> harborDefinitions = new ArrayList<>();
        //TODO: 
        return new Board(null, null);
    }
}
