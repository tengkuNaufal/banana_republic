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

    public int setDice(int value){
        if (value < 2){
            throw new IllegalArgumentException("Nilai dadu tidak boleh lebih kecil dari 2");
        }
        if (value > 12){
            throw new IllegalArgumentException("Nilai dadu tidak boleh lebih besar dari 12");
        }

        this.value = value;
        return this.value;
    }

    public int getLastValue(){
        return this.value;
    }
}
