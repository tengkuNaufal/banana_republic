package org.banana_republic.resource;

public interface Bank {
    int INITIAL_PER_TYPE = 19;
    boolean hasResource(ResourceType type, int amount);
    void takeResource(ResourceType type, int amount);
    void returnResource(ResourceType type, int amount);
    int getAvailable(ResourceType type);

}