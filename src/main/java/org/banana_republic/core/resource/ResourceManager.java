package org.banana_republic.core.resource;

import java.util.*;

import org.banana_republic.board.Board;
import org.banana_republic.board.Intersection;
import org.banana_republic.board.TerrainType;
import org.banana_republic.board.Tile;
import org.banana_republic.board.building.Building;
import org.banana_republic.board.building.Laboratorium;
import org.banana_republic.board.building.WatchPost;
import org.banana_republic.player.Player;
import org.banana_republic.resource.Bank;
import org.banana_republic.resource.BankStorage;
import org.banana_republic.resource.ResourceBundle;
import org.banana_republic.resource.ResourceType;

public class ResourceManager {

    public static final int DISCARD_THRESHOLD = 7;
    private final Random random = new Random();

    public Map<Player, ResourceBundle> produce(int diceRoll, Board board, BankStorage bank) {
        // TODO: needs Board.getTiles() exposed to iterate the hex map.
        Objects.requireNonNull(board, "board must not be null");
        Objects.requireNonNull(bank, "bank must not be null");

        Map<Player, ResourceBundle.Builder> producedBuilders = new HashMap<>();

        Map<ResourceType, Map<Player, Integer>> requests = new EnumMap<>(ResourceType.class);

        for (Tile tile: board.getTiles()){
            if (tile == null) continue;

            if (tile.hasRobber()) continue;

            if (tile.getToken() != diceRoll) continue;

            ResourceType type = resourceOf(tile);

            if (type == null) continue;

            Map<Player, Integer> typeRequest = requests.computeIfAbsent(type, t -> new HashMap<>());

            for (Intersection intersection : tile.getAdjIntersections()) {
                if (intersection == null) continue;

                Building building = intersection.getBuilding();

                if (building == null) continue;

                Player owner = building.getOwner();

                if (owner == null) continue;

                int yield = yieldFor(building);

                if (yield <= 0) continue;

                addRequest(typeRequest, owner, yield);
            }
        }

        for (Map.Entry<ResourceType, Map<Player, Integer>> entry: requests.entrySet()){

            ResourceType type = entry.getKey();
            Map<Player, Integer> typeRequests = entry.getValue();

            Map<Object, Integer> raw = new HashMap<>(typeRequests);

            Map<Object, Integer> distributed = bank.distribute(raw, type);

            for (Map.Entry<Object, Integer> result : distributed.entrySet()){

                Player player = (Player) result.getKey();
                int amount = result.getValue();

                if (amount <= 0) continue;

                player.addResource(type, amount);

                producedBuilders
                        .computeIfAbsent(
                                player,
                                p -> new ResourceBundle.Builder()
                        )
                        .add(type, amount);

            }
        }
        Map<Player, ResourceBundle> produced = new HashMap<>();

        for (Map.Entry<Player, ResourceBundle.Builder> entry
                : producedBuilders.entrySet()) {

            produced.put(
                    entry.getKey(),
                    entry.getValue().build()
            );
        }

        return produced;
    }

    public void payCost(Player payer, ResourceBundle cost, BankStorage bank) {
        Objects.requireNonNull(payer);
        Objects.requireNonNull(cost);
        Objects.requireNonNull(bank);

        for (ResourceType type : ResourceType.values()){
            if (payer.getResourceCount(type) < cost.get(type)) {
                throw new IllegalArgumentException(
                        "payer cannot afford cost"
                );
            }
        }

        for (ResourceType type : ResourceType.values()) {

            int amount = cost.get(type);

            if (amount <= 0) continue;

            payer.removeResource(type, amount);
            bank.returnResource(type, amount);
        }
    }

    public void grant(Player payee, ResourceBundle bundle, BankStorage bank) {
        Objects.requireNonNull(payee);
        Objects.requireNonNull(bundle);
        Objects.requireNonNull(bank);

        for (ResourceType type : ResourceType.values()){

            int amount = bundle.get(type);

            if (amount <= 0) continue;

            if (!bank.hasResource(type, amount)) {
                throw new IllegalArgumentException(
                    "bank lacks resource: " + type
                );
            }

            bank.takeResource(type, amount);
            payee.addResource(type, amount);
        }
    }

    public Map<Player, ResourceBundle> discardOnSeven(List<Player> players, Map<Player, ResourceBundle> chosen, BankStorage bank) {
        Objects.requireNonNull(players, "players must not be null");
        Objects.requireNonNull(chosen, "chosen must not be null");
        Objects.requireNonNull(bank, "bank must not be null");

        Map<Player, ResourceBundle> discarded = new HashMap<>();

        for (Player player : players){
            int total = 0;
            for (ResourceType type : ResourceType.values()){
                total += player.getResourceCount(type);
            }

            if (total <= DISCARD_THRESHOLD) continue;

            ResourceBundle bundle = chosen.get(player);

            if (bundle == null) {
                throw new IllegalArgumentException("missing discard bundle");
            }

            int expected = total / 2;

            if (bundle.total() != expected){
                throw  new IllegalArgumentException("invalid discard amount");
            }

            payCost(player, bundle, bank);

            discarded.put(player, bundle);
        }
        return discarded;
    }

    public ResourceType steal(Player from, Player to) {
        Objects.requireNonNull(from);
        Objects.requireNonNull(to);

        List<ResourceType> pool = new ArrayList<>();

        for (ResourceType type : ResourceType.values()){

            int count = from.getResourceCount(type);

            for (int i = 0; i < count; i++){
                pool.add(type);
            }
        }

        if (pool.isEmpty()) return null;

        ResourceType stolen = pool.get(random.nextInt(pool.size()));

        from.removeResource(stolen, 1);
        to.addResource(stolen, 1);

        return stolen;
    }

    // ---- helpers ----

    private int yieldFor(Building b) {
        if (b instanceof Laboratorium) return 2;
        if (b instanceof WatchPost) return 1;
        return 0;
    }

    private ResourceType resourceOf(Tile tile) {
        TerrainType t = tile.getType();
        if (t == TerrainType.FOREST)   return ResourceType.WOOD;
        if (t == TerrainType.HILL)     return ResourceType.BRICK;
        if (t == TerrainType.FARM)     return ResourceType.WHEAT;
        if (t == TerrainType.MOUNTAIN) return ResourceType.IRON;
        if (t == TerrainType.BANANA)   return ResourceType.BANANA;
        return null; // DESERT
    }

    private void addRequest(Map<Player, Integer> requests, Player p, int amount) {
        requests.merge(p, amount, Integer::sum);
    }
}
