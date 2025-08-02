package de.uniks.stp25.settletp.util;


import de.uniks.stp25.settletp.model.Building;
import de.uniks.stp25.settletp.model.enums.BuildingEnum;
import de.uniks.stp25.settletp.util.HexTopologyUtil.RoadKey;
import java.util.*;
import javafx.geometry.*;
import org.jetbrains.annotations.*;

public final class HexCoordUtil {

    public static final AppLogger log = AppLogger.of(HexCoordUtil.class);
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
            result.add(new Axial(hex.q() + dir.q(), hex.r() + dir.r()));
        }
        return result;
    }

    /**
     * Converts an axial hex coordinate into pixel coordinates.
     *
     * @param hex  Axial coordinate (q, r)
     * @param size Hex radius (distance from center to a corner)
     * @return Point2D containing (x_pixel, y_pixel)
     */
    public static Point2D axialToPixel(Axial hex, double size) {
        double x = size * (SQRT3 * hex.q() + (SQRT3 / 2) * hex.r());
        double y = size * (3.0 / 2 * hex.r());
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
     * @param edgeIndex Index of the edge (0 … 5). Edge k is between corner k and corner (k + 1) %
     *                  6.
     * @return Point2D, the midpoint of that edge
     */
    public static Point2D getEdgeCenter(Point2D hexCenter, double size, int edgeIndex) {
        Point2D[] corners = getHexCorners(hexCenter, size);
        Point2D a = corners[edgeIndex % 6];
        Point2D b = corners[(edgeIndex + 1) % 6];
        return new Point2D((a.getX() + b.getX()) / 2, (a.getY() + b.getY()) / 2);
    }

    /**
     * Returns the exact geometric midpoint of a road (edge) in pixel coordinates. The centre is
     * calculated purely from the two corner positions; no additional offset is applied anymore. An
     * earlier version shifted the centre for the three “drawn” edges (indices&nbsp;1, 3, 5) by half
     * the road width towards the hex centre, which turned out misaligned the road graphics and the
     * associated coordinate labels. Removing this offset restores the correct placement for all six
     * edges.
     */
    public static Point2D roadCenter(Point2D hexCenter,
        double size,
        int edgeIdx) {

        /*
         * Previous implementation shifted the midpoint for the three “drawn” edges (indices
         * 1, 3 and 5) half a road width towards the hex centre so that the road supposedly stayed
         * inside the owning hex.  In practice this moved the whole road a few pixels away from its
         * true geometric position causing a visible mis-alignment between the road graphics and
         * the underlying edge (as well as the debug coordinate labels).
         *
         * The exact centre between the two corners already guarantees that the road sits flush on
         * the common edge of the adjacent hexes, therefore we no longer apply any additional
         * offset – the returned Point2D is now always the pure edge midpoint for all six edges.
         */
        return getEdgeCenter(hexCenter, size, edgeIdx);
    }

    /**
     * Returns the rotation angle (degrees) for a given edge index so that a horizontal line aligns
     * with the road direction.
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


    /**
     * Represents a pair (q, r) of axial coordinates.
     */
    public record Axial(int q, int r) {

        @Override
        public int q() {
            return q;
        }

        @Override
        public int r() {
            return r;
        }

        @NotNull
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

        @NotNull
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

    /**
     * Returns {@code true} if the candidate road described by the REST coordinate tuple
     * (x,z,side) shares at least one vertex with an already placed road <em>or</em> with a
     * settlement / city on the board. Ownership of the neighbouring building is ignored – the
     * method purely checks for physical adjacency.
     */
    public static boolean isRoadAdjacentToExisting(int x, int z, int side, Collection<Building> buildings, String currentPlayerId) {
        // candidate to test road endpoints
        Set<RoadKey> candidate = getRoadEndpoints(new RoadKey(x, z, side));

        for (Building b : buildings) {
            if (b == null || !currentPlayerId.equals(b.owner())) {
                continue;
            }

            if (b.type() == BuildingEnum.ROAD) {
                for (RoadKey end : getRoadEndpoints(new RoadKey(b.x(), b.z(), b.side()))) {
                    if (candidate.contains(end)) {
                        return true;
                    }
                }
            } else {
                // building is a settlement or city
                int by = -b.x() - b.z();
                RoadKey vert = canonicalVertexKey(b.x(), by, b.z(), b.side());
                if (candidate.contains(vert)) {
                    return true;
                }
            }
        }
        return false;
    }

    public static Set<RoadKey> getRoadEndpoints(RoadKey road) {
        Set<RoadKey> keys = new HashSet<>();
        int q = road.x();
        int r = road.z();
        switch (road.side()) {
            case 3 -> {
                keys.add(new RoadKey(q + 1, r - 1, 6));
                keys.add(new RoadKey(q, r + 1, 0));
            }

            case 7 -> {
                keys.add(new RoadKey(q - 1, r + 1, 0));
                keys.add(new RoadKey(q, r, 6));
            }

            case 11 -> {
                keys.add(new RoadKey(q, r, 0));
                keys.add(new RoadKey(q, r - 1, 6));
            }
        }
        return keys;
    }

    public static RoadKey canonicalVertexKey(int x, int y, int z, int side) {
        int s = Math.floorMod(side, 12);
        return switch (s) {
            case 0 -> new RoadKey(x, y, z, 0);
            case 6 -> new RoadKey(x, y, z, 6);
            case 3 ->
                // NE corner → keep on this hex as side 0
                new RoadKey(x, y, z, 0);
            case 7 ->
                // SW corner → keep on this hex as side 6
                new RoadKey(x, y, z, 6);
            case 11 ->
                // **NW corner → map to side 6 instead 0**
                new RoadKey(x, y, z, 6);
            // … rest …
            default -> throw new IllegalArgumentException("Invalid side: " + s);
        };
    }
}
