package de.uniks.stp25.settletp.util;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import javafx.geometry.Point2D;

/**
 * HexGridUtil implements the core conversions and relationships for a Catan-like hex grid based on
 * the Red Blob Games approach.
 * <p>
 * - Axial coordinates (q, r) and Cube coordinates (x, y, z) - Conversion Hex ↔ Pixel (Point2D) -
 * Calculation of neighbors, corners, and edges - Catan-specific relationships (which corners/edges
 * belong to which hex)
 */
public class HexGridUtil {

    /**
     * Represents a pair (q, r) of axial coordinates.
     */
    public static class Axial {

        public final int q;
        public final int r;

        public Axial(int q, int r) {
            this.q = q;
            this.r = r;
        }

        @Override
        public String toString() {
            return "Axial(" + q + ", " + r + ")";
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) {
                return true;
            }
            if (!(o instanceof Axial)) {
                return false;
            }
            Axial other = (Axial) o;
            return this.q == other.q && this.r == other.r;
        }

        @Override
        public int hashCode() {
            return 31 * q + r;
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
    public static class Cube {

        public final int x;
        public final int y;
        public final int z;

        public Cube(int x, int y, int z) {
            if (x + y + z != 0) {
                throw new IllegalArgumentException("Cube coordinates must satisfy x + y + z = 0");
            }
            this.x = x;
            this.y = y;
            this.z = z;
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
            if (!(o instanceof Cube)) {
                return false;
            }
            Cube other = (Cube) o;
            return this.x == other.x && this.y == other.y && this.z == other.z;
        }

        @Override
        public int hashCode() {
            return 31 * x + 17 * y + z;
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
    private static class CubeFractional {

        final double x, y, z;

        CubeFractional(double x, double y, double z) {
            this.x = x;
            this.y = y;
            this.z = z;
        }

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

    /**
     * Inverse of {@link #apiSideToCornerIndex(int)}. Converts an internal corner index (0…5) to the
     * REST-API side value (0,2,4,6,8,10).
     */
    public static int cornerIndexToApiSide(int cornerIdx) {
        // Inverse of the above rotation: rotate back by 3 positions and multiply by two.
        return ((Math.floorMod(cornerIdx, 6) + 3) % 6) * 2;
    }

    /* ------------------------------------------------------------------------
     *  Convenience helpers for Catan-style vertex handling
     * --------------------------------------------------------------------- */

    /**
     * Immutable record describing a vertex/“node” in its canonical form: a reference hex
     * (cube coordinates) plus the REST-API side value (only 0 or 6 are used for vertices).
     * <p>
     * The canonical representation ensures that every physical vertex on the board is described
     * exactly once, regardless of which of the three adjacent hexes was chosen as reference.
     */
    public record VertexKey(int x, int y, int z, int side) {

        public VertexKey(int x, int y, int z, int side) {
            this.x = x;
            this.y = y;
            this.z = z;
            this.side = side;
        }

        @Override
        public String toString() {
            return x + "," + y + "," + z + ",s" + side;
        }
    }

    /**
     * Returns a list of canonical vertex keys that are adjacent to the hex at axial coordinate
     * {@code (q,r)}.  The algorithm enumerates the two canonical vertices (side&nbsp;0 and side&nbsp;6)
     * of the current tile and of its four axial neighbours that share those vertices.  Duplicates
     * may occur and have to be filtered by the caller if uniqueness is desired.
     * <p>
     * The generated list is equivalent to the sequence given in the design document:
     * <pre>
     * [(q,r,s0), (q+1,r-1,s6), (q,r+1,s0), (q,r,s0), (q-1,r+1,s0), (q,r-1,s6)]
     * </pre>
     *
     * @implNote Only sides {@code 0} and {@code 6} are used for vertices as they are sufficient
     *           to cover every physical corner exactly once across the whole board.
     */
    public static java.util.List<VertexKey> enumerateAdjacentVertices(int q, int r) {
        java.util.List<VertexKey> res = new java.util.ArrayList<>(6);

        // Helper to convert axial to cube coordinates
        java.util.function.BiFunction<Integer, Integer, VertexKey> vk0 = (qq, rr) -> {
            int xx = qq;
            int zz = rr;
            int yy = -xx - zz;
            return new VertexKey(xx, yy, zz, 0);
        };
        java.util.function.BiFunction<Integer, Integer, VertexKey> vk6 = (qq, rr) -> {
            int xx = qq;
            int zz = rr;
            int yy = -xx - zz;
            return new VertexKey(xx, yy, zz, 6);
        };

        // Sequence exactly as specified (duplicates intentionally kept)
        res.add(vk0.apply(q, r));                // (q,r,s0)
        res.add(vk6.apply(q + 1, r - 1));        // (q+1,r-1,s6)
        res.add(vk0.apply(q, r + 1));            // (q,r+1,s0)
        res.add(vk0.apply(q, r));                // duplicate as given in spec
        res.add(vk0.apply(q - 1, r + 1));        // (q-1,r+1,s0)
        res.add(vk6.apply(q, r - 1));            // (q,r-1,s6)

        return res;
    }

    /* ------------------------------------------------------------------------
     *  Road helpers
     * --------------------------------------------------------------------- */

    /**
     * Immutable record describing a road (edge) in its canonical REST format: reference hex (x,y,z)
     * and the API side value (3, 7 or 11) indicating the orientation.
     */
    public record RoadKey(int x, int y, int z, int side) {
        public RoadKey(int x, int y, int z, int side) {
            this.x = x;
            this.y = y;
            this.z = z;
            this.side = side;
        }

        @Override
        public String toString() {
            return x + "," + y + "," + z + ",s" + side;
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
     *jenigen der beiden angrenzenden Hexes zugeordnet, dessen Cube-Koordinaten in numerischer
     *lexikografischer Ordnung (x → y → z) nicht größer sind.  Dadurch entfallen Dubletten und die
     *fragwürdige „side-7-Verschiebung“.
     */
    public static java.util.List<RoadKey> enumerateAdjacentRoads(int q, int r) {
        java.util.List<RoadKey> res = new java.util.ArrayList<>(6);

        // ------------------------------------------------------------------
        // Kanonischer Owner-Algorithmus
        // Für jede der sechs Kanten wird genau ein RoadKey erzeugt und dem
        //jenigen Hex zugeordnet, dessen Cube-Koordinaten numerisch (x→y→z)
        //lexikographisch kleiner oder gleich dem Nachbarn sind. Dadurch gibt
        //es pro physikalischer Straße exakt einen RoadKey im gesamten Board
        //und keine handcodierten Spezialfälle mehr.
        // ------------------------------------------------------------------

        Cube selfCube = new Cube(q, -q - r, r);
        Axial selfAxial = new Axial(q, r);

        for (int edgeIdx = 0; edgeIdx < 6; edgeIdx++) {
            int apiSide = edgeIndexToApiSide(edgeIdx);

            Axial neighAx = getNeighbors(selfAxial).get(edgeIdx);
            Cube neighCube = neighAx.toCube();

            int cmp = compareCubeCoords(selfCube.x, selfCube.y, selfCube.z,
                neighCube.x, neighCube.y, neighCube.z);

            int tx, ty, tz;
            if (cmp <= 0) {
                // current tile is canonical owner
                tx = selfCube.x;
                ty = selfCube.y;
                tz = selfCube.z;
            } else {
                // neighbour owns this road
                tx = neighCube.x;
                ty = neighCube.y;
                tz = neighCube.z;
            }

            res.add(new RoadKey(tx, ty, tz, apiSide));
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
     * Converts an internal edgeIndex (0 … 5) back to the REST API side value (3, 7, 11).
     * Each physical road orientation corresponds to exactly one of these three API side values.
     * We therefore map both edges of the same orientation (180° apart) to the same side:
     *   edgeIdx 1 / 4  → 3   (horizontal E–W)
     *   edgeIdx 5 / 2  → 7   (NE–SW)
     *   edgeIdx 3 / 0  → 11  (NW–SE)
     */
    public static int edgeIndexToApiSide(int edgeIdx) {
        return switch (Math.floorMod(edgeIdx, 6)) {
            case 1, 4 -> 3;   // orientation East–West
            case 5, 2 -> 7;   // orientation NE–SW
            case 3, 0 -> 11;  // orientation NW–SE
            default -> -1;    // should never occur
        };
    }

    /* =====================================================================
     * Vertex helpers
     * ===================================================================== */

    /**
     * Immutable value object that represents a single corner (vertex) adjacent to a hex tile. Each
     * corner is identified by the cube coordinates of the <em>reference</em> tile (the tile on
     * whose circumference the corner lies) and the local {@code cornerIdx} (0‥5).  For
     * convenience the corresponding REST-API {@code side} value (0,2,4,6,8,10) is pre-calculated
     * and exposed via {@link #apiSide()}.
     */
    public record Corner(int tileX, int tileY, int tileZ, int cornerIdx, int apiSide) {
        public Corner(int tileX, int tileY, int tileZ, int cornerIdx) {
            this(tileX, tileY, tileZ, Math.floorMod(cornerIdx, 6),
                cornerIndexToApiSide(cornerIdx));
        }

        public String asKey() {
            return tileX + "_" + tileY + "_" + tileZ + "_" + apiSide;
        }
    }

    /**
     * Returns all six corners (vertices) that touch the given hex tile specified by its cube
     * coordinates. The order of the list corresponds to the internal {@code cornerIdx} numbering
     * (0&nbsp;…&nbsp;5, starting at the 6-oʼclock corner and increasing clockwise).
     *
     * <pre>
     *           2
     *        1     3
     *           *
     *        0     4
     *           5
     * </pre>
     *
     * For every entry the helper returns a {@link Corner} record that contains
     * – the cube coordinates of the <em>reference</em> tile (i.e. the input tile)
     * – the local cornerIdx (0‥5)
     * – the corresponding REST-API side value (0,2,…,10)
     */
    public static java.util.List<Corner> cornersOfTile(int x, int y, int z) {
        java.util.List<Corner> list = new java.util.ArrayList<>(6);
        for (int ci = 0; ci < 6; ci++) {
            list.add(new Corner(x, y, z, ci));
        }
        return java.util.Collections.unmodifiableList(list);
    }

    /**
     * Given a REST-API road side (3,7,11) and the cube coordinates of the tile that references this
     * road, this helper deduces the *unique* internal edge index (0‥5) that actually belongs to the
     * provided tile.  For each orientation the API distinguishes only a single side value so two
     * opposite edges on adjacent tiles share the same side.  Which of the two edges is correct
     * therefore depends on whether the current tile is the lexicographically smaller or larger of
     * the two adjacent tiles that share the road.
     *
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
     * Numeric lexicographic comparison of two cube coordinate triples. Returns
     * a negative number if (x1,y1,z1) is smaller, zero if equal, positive if
     * greater.  The comparison order is (x, then y, then z).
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
     * the road width towards the hex centre, which turned out to misalign the road graphics and
     * the associated coordinate labels. Removing this offset restores the correct placement for
     * all six edges.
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

    // ------------------------------------------------------------------------
    // Catan‐specific relationships
    //
    // Each edge (edgeIndex) or corner (cornerIndex) is uniquely defined by (hex, index).
    // We want to find:
    //  - Which (hex, edgeIndex) pairs share the same road
    //  - Which (hex, cornerIndex) pairs share the same settlement/city position
    //  - From a hex (Axial): all corner coordinates (pixel) and edge coordinates (pixel) …
    // ------------------------------------------------------------------------

    /**
     * Returns all (Axial, edgeIndex) pairs that represent the same road in Catan. In Catan, each
     * road position is shared by two adjacent hex tiles. If you know the hex and its edgeIndex, the
     * “opposite” hex = neighbor(edgeIndex), and opposite edgeIndex' = (edgeIndex + 3) % 6.
     *
     * @param hex       The starting hex
     * @param edgeIndex The index of the edge on this hex (0 … 5)
     * @return A list of exactly two pairs: [(hex, edgeIndex), (neighborHex, (edgeIndex + 3) % 6)]
     */
    public static List<AxialEdge> getRoadNeighbors(Axial hex, int edgeIndex) {
        Axial neighborHex = getNeighbors(hex).get(edgeIndex % 6);
        int oppositeEdge = (edgeIndex + 3) % 6;
        return Arrays.asList(
            new AxialEdge(hex, edgeIndex),
            new AxialEdge(neighborHex, oppositeEdge)
        );
    }

    /**
     * Returns all (Axial, cornerIndex) pairs that represent the same settlement/city position. Each
     * corner belongs to three hexes (except at the board edge fewer). You must compute the three
     * adjacent hexes and their cornerIndex values.
     * <p>
     * The corner indices in clockwise order (cornerIndex 0 … 5) correspond to: 0: top (neighbors:
     * current, dir=1, dir=2) 1: top-right (neighbors: current, dir=1, dir=0) 2: bottom-right
     * (neighbors: current, dir=0, dir=5) 3: bottom (neighbors: current, dir=5, dir=4) 4:
     * bottom-left (neighbors: current, dir=4, dir=3) 5: top-left (neighbors: current, dir=2,
     * dir=3)
     *
     * @param hex         The starting hex
     * @param cornerIndex The index of the corner on this hex (0 … 5)
     * @return A list of all (Axial, cornerIndex) for the same building position
     */
    public static List<AxialCorner> getBuildingNeighbors(Axial hex, int cornerIndex) {
        List<AxialCorner> result = new ArrayList<>();
        // Always include the starting pair
        result.add(new AxialCorner(hex, cornerIndex));

        // Depending on the cornerIndex, derive the two neighbor hexes and their cornerIndex
        switch (cornerIndex % 6) {
            case 0:
                // Corner 0 (top): neighbor direction 1 (NE) → cornerIndex 3;
                //                 neighbor direction 2 (NW) → cornerIndex 2
                result.add(new AxialCorner(getNeighbors(hex).get(1), 3));
                result.add(new AxialCorner(getNeighbors(hex).get(2), 2));
                break;
            case 1:
                // Corner 1 (top-right): neighbor dir=1 (NE) → cornerIndex 4;
                //                       neighbor dir=0 (E)  → cornerIndex 3
                result.add(new AxialCorner(getNeighbors(hex).get(1), 4));
                result.add(new AxialCorner(getNeighbors(hex).get(0), 3));
                break;
            case 2:
                // Corner 2 (bottom-right): neighbor dir=0 (E)  → cornerIndex 5;
                //                          neighbor dir=5 (SE) → cornerIndex 4
                result.add(new AxialCorner(getNeighbors(hex).get(0), 5));
                result.add(new AxialCorner(getNeighbors(hex).get(5), 4));
                break;
            case 3:
                // Corner 3 (bottom): neighbor dir=5 (SE) → cornerIndex 0;
                //                     neighbor dir=4 (SW) → cornerIndex 5
                result.add(new AxialCorner(getNeighbors(hex).get(5), 0));
                result.add(new AxialCorner(getNeighbors(hex).get(4), 5));
                break;
            case 4:
                // Corner 4 (bottom-left): neighbor dir=4 (SW) → cornerIndex 1;
                //                          neighbor dir=3 (W)  → cornerIndex 0
                result.add(new AxialCorner(getNeighbors(hex).get(4), 1));
                result.add(new AxialCorner(getNeighbors(hex).get(3), 0));
                break;
            case 5:
                // Corner 5 (top-left): neighbor dir=2 (NW) → cornerIndex 1;
                //                       neighbor dir=3 (W)  → cornerIndex 2
                result.add(new AxialCorner(getNeighbors(hex).get(2), 1));
                result.add(new AxialCorner(getNeighbors(hex).get(3), 2));
                break;
        }
        return result;
    }

    // ------------------------------------------------------------------------
    // Helper classes to represent (hex, edgeIndex) and (hex, cornerIndex) as objects
    // ------------------------------------------------------------------------
    public static class AxialEdge {

        public final Axial hex;
        public final int edgeIndex;

        public AxialEdge(Axial hex, int edgeIndex) {
            this.hex = hex;
            this.edgeIndex = edgeIndex;
        }

        @Override
        public String toString() {
            return "(Hex=" + hex + ", edge=" + edgeIndex + ")";
        }

        @Override
        public boolean equals(Object o) {
            if (!(o instanceof AxialEdge other)) {
                return false;
            }
            return this.edgeIndex == other.edgeIndex && this.hex.equals(other.hex);
        }

        @Override
        public int hashCode() {
            return 31 * hex.hashCode() + edgeIndex;
        }
    }

    public static class AxialCorner {

        public final Axial hex;
        public final int cornerIndex;

        public AxialCorner(Axial hex, int cornerIndex) {
            this.hex = hex;
            this.cornerIndex = cornerIndex;
        }

        @Override
        public String toString() {
            return "(Hex=" + hex + ", corner=" + cornerIndex + ")";
        }

        @Override
        public boolean equals(Object o) {
            if (!(o instanceof AxialCorner other)) {
                return false;
            }
            return this.cornerIndex == other.cornerIndex && this.hex.equals(other.hex);
        }

        @Override
        public int hashCode() {
            return 17 * hex.hashCode() + cornerIndex;
        }
    }
}