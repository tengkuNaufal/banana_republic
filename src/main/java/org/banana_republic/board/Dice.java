package org.banana_republic.board;

import java.util.Random;

public final class Dice {
    private int value;
    private final Random random = new Random();

    public int roll(){
        int dice1, dice2;
        dice1 = random.nextInt(6) + 1;
        dice2 = random.nextInt(6) + 1;

        this.value = dice1 + dice2;
        assert this.value <= 12 && this.value >= 2;
        return this.value;
    }

    public int setDice(int dice1, int dice2){
        if (dice1 < 1 || dice2 < 1){
            throw new IllegalArgumentException("Nilai dadu tidak boleh lebih kecil dari 1");
        }
        if (dice1 > 6 || dice2 > 6){
            throw new IllegalArgumentException("Nilai dadu tidak boleh lebih besar dari 6");
        }

        this.value = dice1 + dice2;
        return this.value;
    }

    public int getLastValue(){
        return this.value;
    }
}
