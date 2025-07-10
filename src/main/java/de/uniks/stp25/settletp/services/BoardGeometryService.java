package de.uniks.stp25.settletp.services;

import de.uniks.stp25.settletp.util.HexGridUtil;
import de.uniks.stp25.settletp.util.HexGridUtil.Axial;
import java.util.HashMap;
import java.util.Map;
import javafx.beans.property.DoubleProperty;
import javafx.beans.property.ReadOnlyObjectProperty;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.SimpleDoubleProperty;
import javafx.geometry.Point2D;
import javax.inject.Inject;
import javax.inject.Singleton;

/**
 * Central service that calculates and publishes all board geometry information (pixel positions,
 * orientations …) based on the current hex size.  The results are exposed via an immutable Geometry
 * DTO wrapped in a ReadOnlyObjectProperty so JavaFX components can bind to it and update
 * automatically whenever the hex size changes (e.g., on window resize).
 * <p>
 * Only the most essential data required for the initial migration is included: tile centre
 * coordinates.  Edge and vertex information can be added later without affecting existing
 * bindings.
 */
@Singleton
public final class BoardGeometryService {

    // Vorberechnete Axial-Koordinaten für das aktuelle BOARD_RADIUS. Da sich die Radius-Größe zur
    // Laufzeit nicht ändert, kann die Liste einmalig erzeugt und anschließend für alle weiteren
    // Geometry-Rechnungen wiederverwendet werden.  Bei einer späteren Änderung von BOARD_RADIUS
    // (Tests!) wird die Liste on-demand neu erstellt.
    private static int cachedRadius = Integer.MIN_VALUE;
    private static java.util.List<Axial> cachedAxials;

    /**
     * Radius of the standard Settlers board (= number of hexes from centre to edge).
     */
    public static int BOARD_RADIUS = 2;

    /**
     * Global scale factor that is multiplied onto every automatically calculated hex size. A value
     * greater than {@code 1.0} enlarges the tiles, a value below {@code 1.0} shrinks them. The
     * factor is kept in this central service so all callers (renderers, controllers, tests)
     * immediately profit from a single adjustment.
     */
    public static final double SIZE_FACTOR = 0.7;

    private final DoubleProperty hexSize = new SimpleDoubleProperty(100.0);

    private final ReadOnlyObjectWrapper<Geometry> geometry = new ReadOnlyObjectWrapper<>();

    @Inject
    public BoardGeometryService() {
        // Recompute geometry whenever size changes
        hexSize.addListener((obs, oldV, newV) -> geometry.set(computeGeometry(newV.doubleValue())));
        geometry.set(computeGeometry(hexSize.get()));
    }

    public DoubleProperty hexSizeProperty() {
        return hexSize;
    }

    public ReadOnlyObjectProperty<Geometry> geometryProperty() {
        return geometry.getReadOnlyProperty();
    }

    /**
     * Immutable DTO holding precalculated pixel positions.
     */
    public static final class Geometry {

        private final Map<Axial, Point2D> tileCentreMap;

        private Geometry(Map<Axial, Point2D> tileCentreMap) {
            this.tileCentreMap = tileCentreMap;
        }

        public Point2D centre(Axial hex) {
            return tileCentreMap.get(hex);
        }
    }

    /* ---------------------------------------------------- internal helpers ---------- */

    private Geometry computeGeometry(double size) {
        if (cachedRadius != BOARD_RADIUS || cachedAxials == null) {
            java.util.List<Axial> list = new java.util.ArrayList<>();
            for (int x = -BOARD_RADIUS; x <= BOARD_RADIUS; x++) {
                for (int y = -BOARD_RADIUS; y <= BOARD_RADIUS; y++) {
                    int z = -x - y;
                    if (Math.abs(z) > BOARD_RADIUS) {
                        continue;
                    }
                    list.add(new Axial(x, z));
                }
            }
            cachedAxials = java.util.Collections.unmodifiableList(list);
            cachedRadius = BOARD_RADIUS;
        }

        Map<Axial, Point2D> centres = new HashMap<>(cachedAxials.size());
        for (Axial axial : cachedAxials) {
            Point2D pixel = HexGridUtil.axialToPixel(axial, size);
            centres.put(axial, pixel);
        }
        return new Geometry(Map.copyOf(centres));
    }
}
