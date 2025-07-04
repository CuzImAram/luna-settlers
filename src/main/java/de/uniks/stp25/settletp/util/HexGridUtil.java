package de.uniks.stp25.settletp.util;

import de.uniks.stp25.settletp.model.Building;
import de.uniks.stp25.settletp.model.Player;
import de.uniks.stp25.settletp.model.Tile;
import de.uniks.stp25.settletp.model.cache.ActiveGameCache;
import de.uniks.stp25.settletp.model.enums.BuildingEnum;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.function.IntFunction;
import java.util.stream.Collectors;
import javafx.geometry.Point2D;
import org.jetbrains.annotations.NotNull;

/**
 * HexGridUtil implements the core conversions and relationships for a Catan-like hex grid based on
 * the Red Blob Games approach.
 * <p>
 * - Axial coordinates (q, r) and Cube coordinates (x, y, z) - Conversion Hex ↔ Pixel (Point2D) -
 * Calculation of neighbors, corners, and edges - Catan-specific relationships (which corners/edges
 * belong to which hex)
 */
public class HexGridUtil {

    public static final AppLogger log = AppLogger.of(HexGridUtil.class);

    public static final double BORDER_WIDTH_PX = 4.0;


    /**
     * Represents a pair (q, r) of axial coordinates.
     */
    public record Axial(int q, int r) {

        @Override
        public String toString() {
            return "Axial(" + q + ", " + r + ")";
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) {
                return true;
            }
            if (!(o instanceof Axial(int q1, int r1))) {
                return false;
            }
            return this.q == q1 && this.r == r1;
        }

        /**
         * Converts to cube coordinates: x = q, z = r, y = –x – z.
         */
        public Cube toCube() {
            int x = q;
            int z = r;
            int y = -x - z;
            return new Cube(x, y, z);
        }
    }

    /**
     * Cube coordinates (x, y, z), where x + y + z = 0.
     */
    public record Cube(int x, int y, int z) {

        public Cube {
            if (x + y + z != 0) {
                throw new IllegalArgumentException("Cube coordinates must satisfy x + y + z = 0");
            }
        }

        @Override
        public String toString() {
            return "Cube(" + x + ", " + y + ", " + z + ")";
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) {
                return true;
            }
            if (!(o instanceof Cube(int x1, int y1, int z1))) {
                return false;
            }
            return this.x == x1 && this.y == y1 && this.z == z1;
        }

        /**
         * Converts back to axial: q = x, r = z.
         */
        public Axial toAxial() {
            return new Axial(x, z);
        }
    }

    // ------------------------------------------------------------------------
    // Basic neighbor offsets in axial coordinates (pointy-top orientation)
    //
    // From Red Blob Games:
    // q-r neighbors: [(+1,  0), (+1, −1), ( 0, −1),
    //                 (−1,  0), (−1, +1), ( 0, +1)]
    // ------------------------------------------------------------------------
    private static final Axial[] AXIAL_DIRECTIONS = {
        new Axial(+1, 0),  // East
        new Axial(+1, -1),  // Northeast
        new Axial(0, -1),  // Northwest
        new Axial(-1, 0),  // West
        new Axial(-1, +1),  // Southwest
        new Axial(0, +1)   // Southeast
    };

    /**
     * Returns the six neighbors of a hex in axial coordinates. Example: getNeighbors(new
     * Axial(0,0)) → [(1,0), (1,−1), (0,−1), (−1,0), (−1,1), (0,1)]
     */
    public static List<Axial> getNeighbors(Axial hex) {
        List<Axial> result = new ArrayList<>(6);
        for (Axial dir : AXIAL_DIRECTIONS) {
            result.add(new Axial(hex.q + dir.q, hex.r + dir.r));
        }
        return result;
    }

    // ------------------------------------------------------------------------
    // Pixel ↔ Axial conversion (Pointy‐Top Hex)
    //
    // Formulas (see Red Blob Games “Hex to Pixel”, “Pixel to Hex”):
    //   x_pixel = size * (√3 * q + √3/2 * r)
    //   y_pixel = size * (3/2 * r)
    //
    //   q = (√3/3 * x_pixel – 1/3 * y_pixel) / size
    //   r = (2/3 * y_pixel) / size
    //
    // size = “radius” of the hex (distance from center to any corner).
    // ------------------------------------------------------------------------
    public static final double SQRT3 = Math.sqrt(3.0);

    /**
     * Converts an axial hex coordinate into pixel coordinates.
     *
     * @param hex  Axial coordinate (q, r)
     * @param size Hex radius (distance from center to a corner)
     * @return Point2D containing (x_pixel, y_pixel)
     */
    public static Point2D axialToPixel(Axial hex, double size) {
        double x = size * (SQRT3 * hex.q + (SQRT3 / 2) * hex.r);
        double y = size * (3.0 / 2 * hex.r);
        return new Point2D(x, y);
    }

    /**
     * Converts pixel coordinates back into axial coordinates, rounding to the nearest hex.
     *
     * @param point Pixel coordinate in the same coordinate system
     * @param size  Hex radius
     * @return The nearest axial hex coordinate
     */
    public static Axial pixelToAxial(Point2D point, double size) {
        double px = point.getX();
        double py = point.getY();
        double q = ((SQRT3 / 3) * px - (1.0 / 3) * py) / size;
        double r = ((2.0 / 3) * py) / size;

        // Convert to fractional cube, round, then convert back to axial
        Cube cubeF = new CubeFractional(q, -q - r, r).round();
        return cubeF.toAxial();
    }

    /**
     * Helper class for fractional cube coordinates, used to round when converting from pixel to
     * hex.
     */
    private record CubeFractional(double x, double y, double z) {

        /**
         * Rounds to integer cube coordinates using the standard algorithm (see Red Blob Games).
         */
        public Cube round() {
            double rx = Math.round(x);
            double ry = Math.round(y);
            double rz = Math.round(z);

            double xDiff = Math.abs(rx - x);
            double yDiff = Math.abs(ry - y);
            double zDiff = Math.abs(rz - z);

            if (xDiff > yDiff && xDiff > zDiff) {
                rx = -ry - rz;
            } else if (yDiff > zDiff) {
                ry = -rx - rz;
            } else {
                rz = -rx - ry;
            }
            return new Cube((int) rx, (int) ry, (int) rz);
        }
    }

    // ------------------------------------------------------------------------
    // Corner (Vertex) and Edge calculations
    //
    // Each hex tile has six corners. We want pixel positions for the polygon vertices:
    //   (center_x + size * cos(θ_i), center_y + size * sin(θ_i))
    // with θ_i = 90° − 60°·i, ordered clockwise starting at the top (0 o'clock).
    // ------------------------------------------------------------------------

    /**
     * Returns the six corner points (in pixels) of a hexagon, ordered clockwise, starting at the
     * top (0 o'clock) corner and proceeding every 60°.
     * <p>
     * Corner indices around the hex: 0 → 0 o'clock (top) 1 → 2 o'clock (upper-right) 2 → 4 o'clock
     * (lower-right) 3 → 6 o'clock (bottom) 4 → 8 o'clock (lower-left) 5 → 10 o'clock (upper-left)
     *
     * @param hexCenter Pixel coordinate of the hex center
     * @param size      Hex radius
     * @return Array of 6 Point2D (corner 0 … 5)
     */
    public static Point2D[] getHexCorners(Point2D hexCenter, double size) {
        Point2D[] corners = new Point2D[6];
        for (int i = 0; i < 6; i++) {
            double angleRad = Math.toRadians(90 - 60 * i);
            double x = hexCenter.getX() + size * Math.cos(angleRad);
            double y = hexCenter.getY() + size * Math.sin(angleRad);
            corners[i] = new Point2D(x, y);
        }
        return corners;
    }

    public static List<Player> adjacentOwners(Tile tile, ActiveGameCache activeGameCache) {

        int q = tile.x();
        int r = tile.z();
        // get all vertices
        List<HexGridUtil.VertexKey> vertices =
            HexGridUtil.enumerateAdjacentVertices(q, r);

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
     * {@link HexGridUtil.VertexKey}. A single physical vertex can be referenced by six different
     * API side values (0,2,4,6,8,10).  The board topology list uses only sides 0 and 6 to describe
     * vertices uniquely.  This helper therefore remaps the incoming coordinate (x,y,z,side) to the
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
     * Returns the pixel position of an edge's midpoint between two adjacent corners i and (i + 1) %
     * 6. Commonly used for a road.
     *
     * @param hexCenter Center of the hex in pixels
     * @param size      Hex radius
     * @param edgeIndex Index of the edge (0 … 5). Edge i is between corner i and corner (i + 1) %
     *                  6.
     * @return Point2D, the midpoint of that edge
     */
    public static Point2D getEdgeCenter(Point2D hexCenter, double size, int edgeIndex) {
        Point2D[] corners = getHexCorners(hexCenter, size);
        Point2D a = corners[edgeIndex % 6];
        Point2D b = corners[(edgeIndex + 1) % 6];
        return new Point2D((a.getX() + b.getX()) / 2, (a.getY() + b.getY()) / 2);
    }

    // ------------------------------------------------------------------------
    // API side index mapping helpers
    // ------------------------------------------------------------------------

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

    /* ------------------------------------------------------------------------
     *  Convenience helpers for Catan-style vertex handling
     * --------------------------------------------------------------------- */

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
    public static java.util.List<VertexKey> enumerateAdjacentVertices(int q, int r) {
        /*
         * Liefert alle sechs physischen Vertexe (Ecken) der Kachel in ihrer kanonischen
         * Repräsentation.  „Kanonisch“ bedeutet:
         *   • Der Side-Wert ist immer 0 (12-Uhr-Ecke) oder 6 (6-Uhr-Ecke).
         *   • Für Seiten 2,4,8,10 wird der Referenz-Hex so verschoben, dass der obige Punkt erfüllt
         *     ist.  Dadurch existiert jede Ecke des gesamten Boards exakt einmal und die
         *     Platzhalter-Liste kann ohne weitere Dubletten-Prüfung verwendet werden.
         *
         * Diese Vorgehensweise entspricht der Methode enumerateAdjacentRoads() (dort wird jede der
         * sechs Kanten genau einmal geliefert) und behebt den bisherigen Rand-Bug: die 6-Uhr-Ecken
         * der untersten drei Hexes – side 6 auf dem gleichen Hex – waren schlicht nicht Teil der
         * Rückgabe­liste und erhielten deshalb keine Hitbox.
         */

        java.util.Set<String> seen = new java.util.LinkedHashSet<>(6);
        java.util.List<VertexKey> result = new java.util.ArrayList<>(6);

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
                // obere-rechte Ecke ⇒ Nachbar (q+1,r-1)  mit side 6
                int xx = q + 1;
                int zz = r - 1;
                int yy = -xx - zz;
                vk = new VertexKey(xx, yy, zz, 6);
            }
            case 4 -> {
                // untere-rechte Ecke ⇒ Nachbar (q, r+1)  mit side 0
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
                // untere-linke Ecke ⇒ Nachbar (q-1, r+1)  mit side 0
                int xx = q - 1;
                int zz = r + 1;
                int yy = -xx - zz;
                vk = new VertexKey(xx, yy, zz, 0);
            }
            case 10 -> {
                // obere-linke Ecke ⇒ Nachbar (q, r-1)  mit side 6
                int xx = q;
                int zz = r - 1;
                int yy = -xx - zz;
                vk = new VertexKey(xx, yy, zz, 6);
            }
            default -> throw new IllegalStateException("Unexpected side " + side);
        }
        return vk;
    }

    /* ------------------------------------------------------------------------
     *  Road helpers
     * --------------------------------------------------------------------- */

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

    /**
     * Returns the six adjacent road positions (REST coordinate form) that surround the tile with
     * axial coordinate <code>(q,r)</code>.
     * <p>
     * The list follows the explicit order specified in the design requirements:
     * <pre>
     * (q,r) → [(q+1,r-1,s7), (q,r,s3), (q,r-1,s11), (q,r,s7), (q-1,r,s3), (q,r,s11)]
     * </pre>
     * Jede physische Straße erscheint exakt einmal im gesamten Board: Die Kante wird immer dem
     * jenigen der beiden angrenzenden Hexes zugeordnet, dessen Cube-Koordinaten in numerischer
     * lexikografischer Ordnung (x → y → z) nicht größer sind.  Dadurch entfallen Dubletten und die
     * fragwürdige „side-7-Verschiebung“.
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

    /* ------------------------------------------------------------------------------------
     *  Road enumeration for a given vertex (corner)
     * ---------------------------------------------------------------------------------- */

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
        java.util.List<RoadKey> roads = new java.util.ArrayList<>(3);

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

        List<VertexKey> res = new java.util.ArrayList<>(3);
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
        Axial neigh = getNeighbors(axial).get(baseEdge);
        int nx = neigh.q;
        int nz = neigh.r;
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
     * Numeric lexicographic comparison of two cube coordinate triples. Returns
     * a negative value if (x1,y1,z1) is smaller, zero if equal, and a positive
     * value if greater.
     */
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

    /* ------------------------------------------------------------------------
     * Convenience helpers for rendering roads – centralised here so renderers
     * can stay lightweight and consistent.
     * --------------------------------------------------------------------- */

    /**
     * Returns the exact geometric midpoint of a road (edge) in pixel coordinates. The centre is
     * calculated purely from the two corner positions; no additional offset is applied anymore. An
     * earlier version shifted the centre for the three “drawn” edges (indices&nbsp;1, 3, 5) by half
     * the road width towards the hex centre, which turned out to misalign the road graphics and the
     * associated coordinate labels. Removing this offset restores the correct placement for all six
     * edges.
     */
    public static Point2D roadCenter(Point2D hexCenter,
        double size,
        int edgeIdx,
        double roadWidth) {
        Point2D edgeCenter = getEdgeCenter(hexCenter, size, edgeIdx);

        /*
         * Previous implementation shifted the midpoint for the three “drawn” edges (indices
         * 1, 3 and 5) half a road width towards the hex centre so that the road supposedly stayed
         * inside the owning hex.  In practice this moved the whole road a few pixels away from its
         * true geometric position causing a visible mis-alignment between the road graphics and
         * the underlying edge (as well as the debug coordinate labels).
         *
         * The exact centre between the two corners already guarantees that the road sits flush on
         * the common edge of the adjacent hexes.  Therefore we no longer apply any additional
         * offset – the returned Point2D is now always the pure edge midpoint for all six edges.
         */
        return edgeCenter;
    }

    /**
     * Returns the rotation angle (degrees) for a given edge index so that a horizontal line (local
     * X-Achse) aligns with the road direction.
     */
    public static double roadOrientationDeg(int edgeIdx) {
        return switch (Math.floorMod(edgeIdx, 6)) {
            case 0 -> -30;
            case 1 -> -90;
            case 2 -> -150;
            case 3 -> 150;
            case 4 -> 90;
            case 5 -> 30;
            default -> 0;
        };
    }

}