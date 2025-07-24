package de.uniks.stp25.settletp.util;

import de.uniks.stp25.settletp.model.Building;
import de.uniks.stp25.settletp.model.Player;
import de.uniks.stp25.settletp.model.Tile;
import de.uniks.stp25.settletp.model.cache.ActiveGameCache;
import de.uniks.stp25.settletp.model.enums.BuildingEnum;
import de.uniks.stp25.settletp.util.HexCoordUtil.Axial;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.function.IntFunction;
import java.util.stream.Collectors;
import org.jetbrains.annotations.NotNull;

public final class HexTopologyUtil {

    public static final AppLogger log = AppLogger.of(HexTopologyUtil.class);

    public static final double BORDER_WIDTH_PX = 4.0;

    public static List<Player> adjacentOwners(Tile tile, ActiveGameCache activeGameCache) {

        int q = tile.x();
        int r = tile.z();
        // get all vertices
        List<VertexKey> vertices =
            enumerateAdjacentVertices(q, r);

        // optimize comparison
        Set<String> vertexKeyStrings = vertices.stream()
            .map(v -> v.x() + "," + v.y() + "," + v.z() + "|" + v.side())
            .collect(Collectors.toSet());

        Set<String> ownerIds = new HashSet<>();

        for (Building b : activeGameCache.getBuildings()) {
            if (b.type() != BuildingEnum.SETTLEMENT &&
                b.type() != BuildingEnum.CITY) {
                continue;
            }

            // check canonical key of building vertex
            String buildingVertexKey = canonicalVertexKey(b);

            if (vertexKeyStrings.contains(buildingVertexKey)) {
                ownerIds.add(b.owner()); // add owner to list
            }
        }

        if (ownerIds.isEmpty()) {
            return null; // there was no settlement or city
        }

        // make list of players

        return activeGameCache.getPlayers().stream()
            .filter(p -> ownerIds.contains(p.userId()))
            .collect(Collectors.toList());
    }

    /**
     * Returns the canonical key for a vertex (building) so it matches the representation used in
     * {@link VertexKey}. A single physical vertex can be referenced by six different API side
     * values (0,2,4,6,8,10).  The board topology list uses only sides 0 and 6 to describe vertices
     * uniquely.  This helper therefore remaps the incoming coordinate (x,y,z,side) to the
     * equivalent canonical tuple where {@code side ∈ {0,6}} and the {@code (x,y,z)} cube coordinate
     * refers to the hex that owns that canonical side.
     */
    public static String canonicalVertexKey(Building b) {
        if (b == null) {
            return "";
        }

        int x = b.x();
        int z = b.z();
        int y = b.y();
        int side = b.side();

        // Helper to build key string
        IntFunction<String> keyWithSide = canonSide ->
            String.format("%d,%d,%d|%d", x, y, z, canonSide);

        switch (Math.floorMod(side, 12)) {
            case 0:
                return keyWithSide.apply(0);
            case 6:
                return keyWithSide.apply(6);

            case 2: { // upper-right corner → neighbour (q+1,r-1), side 6
                int nx = x + 1;
                int nz = z - 1;
                int ny = -nx - nz;
                return String.format("%d,%d,%d|6", nx, ny, nz);
            }
            case 4: { // lower-right corner → neighbour (q,r+1), side 0
                int nz = z + 1;
                int ny = -x - nz;
                return String.format("%d,%d,%d|0", x, ny, nz);
            }
            case 8: { // lower-left corner → neighbour (q-1,r+1), side 0
                int nx = x - 1;
                int nz = z + 1;
                int ny = -nx - nz;
                return String.format("%d,%d,%d|0", nx, ny, nz);
            }
            case 10: { // upper-left corner → neighbour (q,r-1), side 6
                int nz = z - 1;
                int ny = -x - nz;
                return String.format("%d,%d,%d|6", x, ny, nz);
            }
            default:
                // Fallback – should not occur but keeps behaviour stable if server sends odd side
                return String.format("%d,%d,%d|%d", x, y, z, side);
        }
    }

    /**
     * Converts the REST-API side value used for settlements / cities (0, 2, 4, 6, 8, 10) to the
     * internal cornerIndex (0 … 5) expected by the rendering utilities.
     * <p>
     * Corner side values around the hex in clockwise order: 0  → 0 o'clock (cornerIndex 0) 2  → 2
     * o'clock (cornerIndex 1) 4  → 4 o'clock (cornerIndex 2) 6  → 6 o'clock (cornerIndex 3) 8  → 8
     * o'clock (cornerIndex 4) 10  → 10 o'clock (cornerIndex 5)
     * <p>
     * The REST API defines side 0 at 12 o'clock and increases clockwise in steps of 2. Our internal
     * corner index, however, starts at 6 o'clock (bottom) and increases clockwise. Therefore, the
     * indices are rotated by 3 positions (180°).
     * <p>
     * API side  →  internal cornerIdx 0  →  3 2  →  4 4  →  5 6  →  0 8  →  1 10  →  2
     */
    public static int apiSideToCornerIndex(int side) {
        // The REST-API starts counting its corner sides at 12 o'clock (value 0) and increases
        // clockwise in steps of two.  Our internal corner indices, however, start at 6 o'clock
        // (index 0) and also increase clockwise.  This is effectively a 180-degree rotation (3
        // positions) between the two systems.
        //
        //          API side  →  internal cornerIdx
        //                0  →  3
        //                2  →  4
        //                4  →  5
        //                6  →  0
        //                8  →  1
        //               10  →  2
        //
        int idx = Math.floorMod(side, 12) / 2 % 6;
        return (idx + 3) % 6; // rotate by 180°
    }

    /**
     * Returns a list of canonical vertex keys that are adjacent to the hex at axial coordinate
     * {@code (q,r)}.  The algorithm enumerates the two canonical vertices (side&nbsp;0 and
     * side&nbsp;6) of the current tile and of its four axial neighbours that share those vertices.
     * Duplicates may occur and have to be filtered by the caller if uniqueness is desired.
     * <p>
     * The generated list is equivalent to the sequence given in the design document:
     * <pre>
     * [(q,r,s0), (q+1,r-1,s6), (q,r+1,s0), (q,r,s0), (q-1,r+1,s0), (q,r-1,s6)]
     * </pre>
     *
     * @implNote Only sides {@code 0} and {@code 6} are used for vertices as they are sufficient to
     * cover every physical corner exactly once across the whole board.
     */
    public static List<VertexKey> enumerateAdjacentVertices(int q, int r) {
        Set<String> seen = new java.util.LinkedHashSet<>(6);
        List<VertexKey> result = new java.util.ArrayList<>(6);

        for (int side = 0; side < 12; side += 2) { // 0,2,4,6,8,10
            VertexKey vk = getVertexKey(q, r, side);

            String key = vk.x() + "," + vk.y() + "," + vk.z() + "|" + vk.side();
            if (seen.add(key)) {
                result.add(vk);
            }
        }

        return result;
    }

    @NotNull
    private static VertexKey getVertexKey(int q, int r, int side) {
        VertexKey vk;
        switch (side) {
            case 0 -> {
                int xx = q;
                int zz = r;
                int yy = -xx - zz;
                vk = new VertexKey(xx, yy, zz, 0);
            }
            case 2 -> {
                int xx = q + 1;
                int zz = r - 1;
                int yy = -xx - zz;
                vk = new VertexKey(xx, yy, zz, 6);
            }
            case 4 -> {
                int xx = q;
                int zz = r + 1;
                int yy = -xx - zz;
                vk = new VertexKey(xx, yy, zz, 0);
            }
            case 6 -> {
                int xx = q;
                int zz = r;
                int yy = -xx - zz;
                vk = new VertexKey(xx, yy, zz, 6);
            }
            case 8 -> {
                int xx = q - 1;
                int zz = r + 1;
                int yy = -xx - zz;
                vk = new VertexKey(xx, yy, zz, 0);
            }
            case 10 -> {
                int xx = q;
                int zz = r - 1;
                int yy = -xx - zz;
                vk = new VertexKey(xx, yy, zz, 6);
            }
            default -> throw new IllegalStateException("Unexpected side " + side);
        }
        return vk;
    }

    /**
     * Returns the six adjacent road positions (REST coordinate form) that surround the tile with
     * axial coordinate <code>(q,r)</code>.
     * <p>
     * The list follows the explicit order specified in the design requirements:
     * <pre>
     * (q,r) → [(q+1,r-1,s7), (q,r,s3), (q,r-1,s11), (q,r,s7), (q-1,r,s3), (q,r,s11)]
     * </pre>
     */
    public static List<RoadKey> enumerateAdjacentRoads(int q, int r) {
        // compute the cube‐coordinates for each axial pair
        java.util.function.BiFunction<Integer, Integer, int[]> toCube = (qq, rr) -> {
            int xx = qq;
            int zz = rr;
            int yy = -xx - zz;
            return new int[]{xx, yy, zz};
        };

        List<RoadKey> res = new ArrayList<>(6);

        // Removed early return that limited enumeration to (0,0); now every
        // tile contributes its six adjacent roads.
        // 0: (q+1,r-1,s7)

        {
            int[] c = toCube.apply(q + 1, r - 1);
            res.add(new RoadKey(c[0], c[1], c[2], 7));
        }

        // 1: (q,r,s3)
        {
            int[] c = toCube.apply(q, r);
            res.add(new RoadKey(c[0], c[1], c[2], 3));
        }
        // 2: (q,r-1,s11)
        {
            int[] c = toCube.apply(q, r + 1);
            res.add(new RoadKey(c[0], c[1], c[2], 11));
        }
        // 3: (q,r,s7)
        {
            int[] c = toCube.apply(q, r);
            res.add(new RoadKey(c[0], c[1], c[2], 7));
        }
        // 4: (q-1,r,s3)
        {
            int[] c = toCube.apply(q - 1, r);
            res.add(new RoadKey(c[0], c[1], c[2], 3));
        }
        // 5: (q,r,s11)
        {
            int[] c = toCube.apply(q, r);
            res.add(new RoadKey(c[0], c[1], c[2], 11));
        }

        return res;
    }

    /**
     * Returns the three road positions (REST coordinate form) that are incident to the specified
     * vertex (corner). The vertex must be supplied in its canonical representation where
     * {@code side} is either {@code 0} (12-o'clock corner) or {@code 6} (6-o'clock corner). Use
     * {@code apiSideToCornerIndex(side)} / canonical conversion helpers beforehand if you need to
     * normalise an arbitrary side value (2,4,8,10 → 0/6).
     * <p>
     * The returned {@link RoadKey} tuples are identical to the ones produced by
     * {@link #enumerateAdjacentRoads(int, int)} so they can directly be compared against existing
     * building coordinates.  No duplicates are generated; each of the three physical edges appears
     * exactly once.
     * <p>
     * Mapping (q,r correspond to cube x,z):
     * <pre>
     * side 0 (top corner):  [(q,r-1,s3), (q+1,r-1,s7), (q,r,s11)]
     * side 6 (bottom corner): [(q,r+1,s11), (q-1,r+1,s3), (q,r,s7)]
     * </pre>
     */
    public static List<RoadKey> enumerateRoadsAtVertex(int x, int z, int side) {
        // Accept only canonical sides 0 or 6 (top / bottom). If different, caller must convert.
        int canonSide = Math.floorMod(side, 12);
        if (canonSide != 0 && canonSide != 6) {
            throw new IllegalArgumentException(
                "Vertex side must be canonical (0 or 6). Was " + side);
        }

        // Cube coordinate y can be derived if needed but is not required for road keys
        List<RoadKey> roads = new ArrayList<>(3);

        switch (canonSide) {
            case 0 -> {
                // (q,r-1,s3)
                roads.add(new RoadKey(x, -x - (z - 1), z - 1, 3));
                // (q+1,r-1,s7)
                roads.add(new RoadKey(x + 1, -(x + 1) - (z - 1), z - 1, 7));
                // (q,r,s11)
                roads.add(new RoadKey(x, -x - z, z, 11));
            }
            case 6 -> {
                // (q,r+1,s11)
                roads.add(new RoadKey(x, -x - (z + 1), z + 1, 11));
                // (q-1,r+1,s3)
                roads.add(new RoadKey(x - 1, -(x - 1) - (z + 1), z + 1, 3));
                // (q,r,s7)
                roads.add(new RoadKey(x, -x - z, z, 7));
            }
        }

        return roads;
    }

    /**
     * Returns the three neighbouring vertices (distance 1) of the given vertex. The vertex must be
     * supplied in canonical form (side 0 or 6).  The neighbours are also returned in canonical
     * representation so the side value is either 0 or 6.
     * <p>
     * Game rule: A new settlement must keep a distance of at least one vertex.  Therefore a
     * settlement is illegal if another settlement/city already occupies <em>any</em> of these
     * neighbouring vertices.
     */
    public static List<VertexKey> enumerateNeighbourVertices(int x, int z, int side) {
        int canonSide = Math.floorMod(side, 12);
        if (canonSide != 0 && canonSide != 6) {
            throw new IllegalArgumentException("Vertex side must be canonical (0 or 6)");
        }

        List<VertexKey> res = new ArrayList<>(3);
        switch (canonSide) {
            case 0 -> {
                // neighbours: (q,r,6) same hex lower corner, (q,r-1,6) upper-left neighbour lower
                // corner, (q+1,r-1,6) upper-right neighbour lower corner
                int q3 = x + 1;
                int r3 = z - 2;
                res.add(new VertexKey(q3, -q3 - r3, r3, 6));
                int q1 = x;
                int r1 = z - 1;
                res.add(new VertexKey(q1, -q1 - r1, r1, 6));
                int q2 = x + 1;
                int r2 = z - 1;
                res.add(new VertexKey(q2, -q2 - r2, r2, 6));
            }
            case 6 -> {
                // neighbours: (q,r,0) same hex top corner, (q,r+1,0) lower-right neighbour top
                // corner, (q-1,r+1,0) lower-left neighbour top corner
                int q3 = x - 1;
                int r3 = z + 2;
                res.add(new VertexKey(q3, -q3 - r3, r3, 0));
                int q1 = x;
                int r1 = z + 1;
                res.add(new VertexKey(q1, -q1 - r1, r1, 0));
                int q2 = x - 1;
                int r2 = z + 1;
                res.add(new VertexKey(q2, -q2 - r2, r2, 0));
            }
        }
        return res;
    }

    /**
     * Converts the REST-API side value for roads (3, 7, 11) to the internal edgeIndex (0 … 5).
     * <p>
     * Road side values represent edges between corner sides: 3  → edge between corners 10 and 2  (3
     * o'clock)  → edgeIndex 1 7  → edge between corners 6 and 10  (7 o'clock)  → edgeIndex 5 11 →
     * edge between corners 2 and 6  (11 o'clock) → edgeIndex 3
     */
    public static int apiSideToEdgeIndex(int side) {
        return switch (Math.floorMod(side, 12)) {
            case 3 -> 1; // unchanged
            case 7 -> 5; // matches rotation logic
            case 11 -> 3;
            default -> -1;
        };
    }

    /**
     * Given a REST-API road side (3,7,11) and the cube coordinates of the tile that references this
     * road, this helper deduces the *unique* internal edge index (0‥5) that actually belongs to the
     * provided tile.  For each orientation the API distinguishes only a single side value so two
     * opposite edges on adjacent tiles share the same side.  Which of the two edges is correct
     * therefore depends on whether the current tile is the lexicographically smaller or larger of
     * the two adjacent tiles that share the road.
     * <p>
     * The implementation replicates the canonical comparison used by BoardRendererOptimized when
     * generating the canonicalRoadKey: the lexicographically smaller cube coordinate triple
     * determines the canonical tile.  If the current tile is canonical we keep the default edge
     * mapping returned by {@link #apiSideToEdgeIndex(int)}.  Otherwise we pick the opposite edge
     * (index + 3) % 6.
     */
    public static int deduceEdgeIndex(int apiSide, int x, int y, int z) {
        int baseEdge = apiSideToEdgeIndex(apiSide);
        if (baseEdge < 0) {
            return baseEdge; // invalid side → propagate
        }

        Axial axial = new Axial(x, z);
        Axial neigh = HexCoordUtil.getNeighbors(axial).get(baseEdge);
        int nx = neigh.q();
        int nz = neigh.r();
        int ny = -nx - nz;

        // -------------------------------------------------------------------
        // Determine which of the two adjacent tiles (the current one or the
        // neighbour in the direction of <baseEdge>) is the *canonical* tile
        // that should “own” the shared road.  Earlier versions relied on a
        // lexicographic String comparison of the cube coordinate triples which
        // fails for negative numbers or different string lengths ("-2" < "-10"
        //   → "-10" < "-2" in lexicographic order).
        //
        // Instead we compare the integer tuples numerically: first by x, then
        // y, then z.  This yields a stable total ordering for all integer
        // triples and is independent of string length or sign.
        // -------------------------------------------------------------------

        int cmp = compareCubeCoords(x, y, z, nx, ny, nz);

        // If current tile is numerically smaller (canonical), keep baseEdge;
        // otherwise use the opposite edge relative to the neighbour.
        if (cmp <= 0) {
            return baseEdge;
        } else {
            return (baseEdge + 3) % 6;
        }
    }

    /**
     * Numeric lexicographic comparison of two cube coordinate triples. Returns a negative number if
     * (x1,y1,z1) is smaller, zero if equal, positive if greater.  The comparison order is (x, then
     * y, then z).
     */
    public static int compareCubeCoords(int x1, int y1, int z1, int x2, int y2, int z2) {
        if (x1 != x2) {
            return Integer.compare(x1, x2);
        }
        if (y1 != y2) {
            return Integer.compare(y1, y2);
        }
        return Integer.compare(z1, z2);
    }

    /**
     * Immutable record describing a vertex/“node” in its canonical form: a reference hex (cube
     * coordinates) plus the REST-API side value (only 0 or 6 are used for vertices).
     * <p>
     * The canonical representation ensures that every physical vertex on the board is described
     * exactly once, regardless of which of the three adjacent hexes was chosen as reference.
     */
    public record VertexKey(int x, int y, int z, int side) {

        @NotNull
        @Override
        public String toString() {
            return x + "," + y + "," + z + ",s" + side;
        }
    }

    /**
     * Immutable record describing a road (edge) in its canonical REST format: reference hex (x,y,z)
     * and the API side value (3, 7 or 11) indicating the orientation.
     */
    public record RoadKey(int x, int y, int z, int side) {

        public RoadKey(int x, int z, int side) {
            this(x, -x - z, z, side);
        }

        @NotNull
        @Override
        public String toString() {
            return "(" + x + "," + y + "," + z + ",s" + side + ")";
        }

        @Override
        public boolean equals(Object o) {
            if (!(o instanceof RoadKey roadKey)) {
                return false;
            }
            return x == roadKey.x && z == roadKey.z && side == roadKey.side;
        }

        @Override
        public int hashCode() {
            return Objects.hash(x, z, side);
        }
    }
}
