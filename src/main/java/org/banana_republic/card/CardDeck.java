package org.banana_republic.card;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Stack;

import org.banana_republic.utils.CardDeckEmptyException;

public class CardDeck<T extends ExperimentCard> {
    private final Stack<T> cards;
    private final Integer size;

    public CardDeck(Stack<? extends T> cards, Integer size) {
        this.cards = new Stack<>();
        this.cards.addAll(cards);
        this.size = size;
    } 

    public T remove() throws CardDeckEmptyException {
        if(cards.empty()) {
            throw new CardDeckEmptyException("Card Deck is Empty");
        }

        T card = cards.pop();
        return card;
    }

    public void add(T card) {
        cards.push(card);
    }

    public void shuffle() {
        Collections.shuffle(cards);
    }

    public int size() {
        return cards.size();
    }

    public int getInitialSize() {
        return size;
    }

    public List<T> snapshot() {
        return Collections.unmodifiableList(new ArrayList<>(cards));
    }

    public <U> long count(U card) {
        return cards.stream().filter(element -> element.equals(card)).count();
    }
}
