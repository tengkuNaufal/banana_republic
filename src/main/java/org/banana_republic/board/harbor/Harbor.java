package org.banana_republic.board.harbor;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

import org.banana_republic.board.HexCoordinate;
import org.banana_republic.board.Intersection;
import org.banana_republic.board.building.Building;
import org.banana_republic.player.Player;

public class Harbor {
    private final HexCoordinate coordinate;
    private final HarborType type;
    private final List<Intersection> accessPoints;

    public Harbor(HexCoordinate coordinate, HarborType type, List<Intersection> accessPoints) {
        this.type = Objects.requireNonNull(type, "harbor type must not be null");
        this.coordinate = Objects.requireNonNull(coordinate, "harbor coordinate must not be null");
        validateAccessPoints(accessPoints);
        this.accessPoints = Collections.unmodifiableList(new ArrayList<>(accessPoints));
    }

    public HexCoordinate getCoordinate() {
        return coordinate;
    }

    public HarborType getType() {
        return type;
    }

    public List<Intersection> getAccessPoints() {
        return accessPoints;
    }

    public boolean hasAccessPoint(Intersection intersection) {
        Objects.requireNonNull(intersection, "intersection must not be null");
        return accessPoints.contains(intersection);
    }

    public boolean canBeUsedBy(Player player) {
        Objects.requireNonNull(player, "player must not be null");
        return accessPoints.stream().anyMatch(accessPoint -> isOwnedAccessPoint(accessPoint, player));
    }

    private boolean isOwnedAccessPoint(Intersection accessPoint, Player player) {
        Building building = accessPoint.getBuilding();
        return building != null && building.getOwner() == player;
    }

    private void validateAccessPoints(List<Intersection> accessPoints) {
        Objects.requireNonNull(accessPoints, "access points must not be null");
        if (accessPoints.isEmpty()) {
            throw new IllegalArgumentException("access points must not be empty");
        }
        if (accessPoints.stream().anyMatch(Objects::isNull)) {
            throw new IllegalArgumentException("access points must not contain null");
        }
    }
}
