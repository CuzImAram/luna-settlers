package de.uniks.stp25.settletp.services;

import de.uniks.stp25.settletp.model.Building;
import de.uniks.stp25.settletp.model.cache.ActiveGameCache;
import de.uniks.stp25.settletp.model.enums.BuildingEnum;
import de.uniks.stp25.settletp.model.token.TokenProvider;
import de.uniks.stp25.settletp.util.HexTopologyUtil;
import de.uniks.stp25.settletp.util.HexTopologyUtil.RoadKey;
import de.uniks.stp25.settletp.util.HexTopologyUtil.VertexKey;

import javax.inject.Inject;
import javax.inject.Singleton;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Handles validation logic for building placement in the game
 */
@Singleton
public class BuildingPlacementValidator {

    @Inject
    ActiveGameCache activeGameCache;
    @Inject
    TokenProvider tokenProvider;

    @Inject
    public BuildingPlacementValidator() {
    }

    /**
     * Returns road endpoints as coordinate keys (no side).
     */
    public static Set<String> endpointCoordSet(int x, int z, int side) {
        Set<String> s = new HashSet<>(2);
        for (String k : getRoadEndpointKeys(x, z, side)) {
            int idx = k.indexOf('|');
            if (idx > 0) {
                s.add(k.substring(0, idx));
            }
        }
        return s;
    }

    public static Set<String> getRoadEndpointKeys(int x, int z, int side) {
        Set<String> result = new HashSet<>(2);
        int s = Math.floorMod(side, 12);

        switch (s) {
            case 3 -> {
                // "NE–SW" road
                addEndpoint(result, x + 1, z - 1, /*canonicalSide=*/6);
                addEndpoint(result, x, z + 1, /*canonicalSide=*/0);
            }
            case 7 -> {
                // "NW–SE" road
                addEndpoint(result, x, z,     /*canonicalSide=*/6);
                addEndpoint(result, x - 1, z + 1, /*canonicalSide=*/0);
            }
            case 11 -> {
                // "E–W" road
                addEndpoint(result, x, z - 1, /*canonicalSide=*/6);
                addEndpoint(result, x, z, /*canonicalSide=*/0);
            }
            default -> {

            }
        }

        return result;
    }

    /**
     * Convenience helper to compute y aus x,z
     */
    private static void addEndpoint(Set<String> set, int x, int z, int canonicalSide) {
        int y = -x - z;
        set.add(x + "," + y + "," + z + "|" + canonicalSide);
    }

    public boolean validateRoadPlacement(
        int x,
        int y,
        int z,
        int side,
        BuildingEnum buildingType
    ) {
        // Only validate roads
        if (buildingType != BuildingEnum.ROAD) {
            return false;
        }

        Set<String> candidate = endpointCoordSet(x, z, side);
        if (candidate.isEmpty()) {
            return false;
        }

        String myPlayerId = activeGameCache.getCurrentPlayerProperty().get().userId();

        Set<String> myRoadCoords = new HashSet<>();
        Set<String> mySettlementEdgeCoords = new HashSet<>();

        for (Building b : activeGameCache.getBuildings()) {
            if (b == null || !myPlayerId.equals(b.owner())) {
                continue;
            }

            if (b.type() == BuildingEnum.ROAD) {
                myRoadCoords.addAll(endpointCoordSet(b.x(), b.z(), b.side()));
            } else if (b.type() == BuildingEnum.SETTLEMENT || b.type() == BuildingEnum.CITY) {
                // collect coordinates of all incident edges to this settlement
                int vx = b.x();
                int vz = b.z();
                int vSide = Math.floorMod(b.side(), 12);

                // bring vertex into canonical 0/6 side so HexXXXUtil works
                switch (vSide) {
                    case 2 -> {
                        vx = b.x() + 1;
                        vz = b.z() - 1;
                        vSide = 6;
                    }
                    case 4 -> {
                        vz = b.z() + 1;
                        vSide = 0;
                    }
                    case 8 -> {
                        vx = b.x() - 1;
                        vz = b.z() + 1;
                        vSide = 0;
                    }
                    case 10 -> {
                        vz = b.z() - 1;
                        vSide = 6;
                    }
                }

                for (RoadKey rk :
                    HexTopologyUtil.enumerateRoadsAtVertex(vx, vz, vSide)) {
                    mySettlementEdgeCoords.addAll(endpointCoordSet(rk.x(), rk.z(), rk.side()));
                }
            }
        }

        // Placement rule
        return !Collections.disjoint(candidate, myRoadCoords)
            || !Collections.disjoint(candidate, mySettlementEdgeCoords);
    }

    public boolean validateBuildingPlacement(
        int x,
        int y,
        int z,
        int side,
        BuildingEnum buildingType
    ) {
        if (!(buildingType.equals(BuildingEnum.CITY) || buildingType.equals(
            BuildingEnum.SETTLEMENT))) {
            return false;
        }

        List<NeighborCheck> conflictingPositions = switch (side) {
            case 0 -> List.of(
                new NeighborCheck(x + 1, z - 2, 6),
                new NeighborCheck(x + 1, z - 1, 6),
                new NeighborCheck(x, z - 1, 6)
            );
            case 6 -> List.of(
                new NeighborCheck(x, z + 1, 0),
                new NeighborCheck(x - 1, z + 1, 0),
                new NeighborCheck(x - 1, z, 0)
            );
            default -> List.of(); // No conflicts for other sides
        };

        for (Building building : activeGameCache.getBuildings()) {
            for (NeighborCheck conflict : conflictingPositions) {
                if (building.x() == conflict.q() &&
                    building.z() == conflict.r() &&
                    building.side() == conflict.side()) {
                    return false;
                }
            }
        }

        return true;
    }

    /**
     * Validates whether a settlement (or city) can be placed at the given vertex according to the
     * game rules.  During the founding phase only the distance rule (no adjacent settlement) is
     * checked.  Afterwards the vertex must additionally be connected to at least one of the current
     * player's own roads.
     *
     * @param x             Cube X coord
     * @param y             Cube Y coord
     * @param z             Cube Z coord
     * @param side          REST side value (even) referring to the corner
     * @param foundingPhase {@code true} if the initial setup phase is still in progress
     * @return {@code true} if placement is legal
     */
    public boolean validateSettlementPlacement(
        int x,
        int y,
        int z,
        int side,
        boolean foundingPhase
    ) {
        // 1) distance rule – check neighbouring vertices explicitly

        // Convert to canonical vertex (side 0 or 6) for neighbour enumeration
        int vx = x;
        int vz = z;
        int vSide = Math.floorMod(side, 12);
        switch (vSide) {
            case 2 -> {
                vx = x + 1;
                vz = z - 1;
                vSide = 6;
            }
            case 4 -> {
                vz = z + 1;
                vSide = 0;
            }
            case 8 -> {
                vx = x - 1;
                vz = z + 1;
                vSide = 0;
            }
            case 10 -> {
                vz = z - 1;
                vSide = 6;
            }
        }

        List<VertexKey> neighbours =
            HexTopologyUtil.enumerateNeighbourVertices(vx, vz, vSide);

        for (Building b : activeGameCache.getBuildings()) {
            if (b.type() != BuildingEnum.SETTLEMENT && b.type() != BuildingEnum.CITY) {
                continue;
            }

            // Canonicalise existing settlement vertex key for comparison
            int ex = b.x();
            int ez = b.z();
            int eSide = Math.floorMod(b.side(), 12);
            switch (eSide) {
                case 2 -> {
                    ex = b.x() + 1;
                    ez = b.z() - 1;
                    eSide = 6;
                }
                case 4 -> {
                    ez = b.z() + 1;
                    eSide = 0;
                }
                case 8 -> {
                    ex = b.x() - 1;
                    ez = b.z() + 1;
                    eSide = 0;
                }
                case 10 -> {
                    ez = b.z() - 1;
                    eSide = 6;
                }
            }

            for (VertexKey nv : neighbours) {
                if (nv.x() == ex && nv.z() == ez && nv.side() == eSide) {
                    return false; // adjacent settlement found
                }
            }
        }

        if (foundingPhase) {
            // No further conditions during setup
            return true;
        }

        // 2) Must connect to one of the current player's own roads
        String ownPlayerId = activeGameCache.getCurrentPlayerProperty().get().userId();

        // vx, vz, vSide already canonicalised earlier – reuse them

        List<RoadKey> incident =
            HexTopologyUtil.enumerateRoadsAtVertex(vx, vz, vSide);

        for (Building b : activeGameCache.getBuildings()) {
            if (b.type() != BuildingEnum.ROAD || !ownPlayerId.equals(b.owner())) {
                continue;
            }
            for (RoadKey rk : incident) {
                if (rk.x() == b.x() && rk.y() == b.y() && rk.z() == b.z()
                    && rk.side() == b.side()) {
                    return true; // connected to own road
                }
            }
        }

        return false;
    }

    private record NeighborCheck(int q, int r, int side) {
    }
}
