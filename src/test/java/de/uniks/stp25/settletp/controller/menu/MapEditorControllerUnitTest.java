package de.uniks.stp25.settletp.controller.menu;

import de.uniks.stp25.settletp.model.Harbor;
import de.uniks.stp25.settletp.model.Tile;
import de.uniks.stp25.settletp.model.enums.TileType;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.List;
import org.junit.jupiter.api.Test;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.is;

/**
 * Pure *unit* tests for the private radius calculation helper inside {@link MapEditorController}.
 * <p>
 * We intentionally bypass the public constructor via {@code sun.misc.Unsafe} so the JavaFX call to
 * {@code Platform.runLater} inside the original constructor is *not* executed – this keeps the
 * test free from JavaFX-thread requirements and enables fast head-less execution.
 */
class MapEditorControllerUnitTest {

    /** Obtain a "raw" (uninitialised) instance of MapEditorController */
    private static MapEditorController newControllerWithoutConstructor() throws Exception {
        Field f = sun.misc.Unsafe.class.getDeclaredField("theUnsafe");
        f.setAccessible(true);
        sun.misc.Unsafe unsafe = (sun.misc.Unsafe) f.get(null);
        MapEditorController ctrl = (MapEditorController) unsafe.allocateInstance(MapEditorController.class);

        // Manually initialise the (otherwise null) collections that the real constructor would have
        // created. We need them for the radius calculation logic below.
        Field tilesF = MapEditorController.class.getDeclaredField("tiles");
        tilesF.setAccessible(true);
        tilesF.set(ctrl, new java.util.ArrayList<>());

        Field harborsF = MapEditorController.class.getDeclaredField("harbors");
        harborsF.setAccessible(true);
        harborsF.set(ctrl, new java.util.ArrayList<>());

        return ctrl;
    }

    /** Reflectively invoke the private method under test */
    private static int computeRadius(MapEditorController ctrl) throws Exception {
        Method m = MapEditorController.class.getDeclaredMethod("computeBoardRadius");
        m.setAccessible(true);
        return (int) m.invoke(ctrl);
    }

    @Test
    void emptyLists_resultIsMinimumFour() throws Exception {
        MapEditorController ctrl = newControllerWithoutConstructor();
        int radius = computeRadius(ctrl);
        assertThat(radius, is(4)); // minimum enforced by implementation
    }

    @Test
    void tilesAndHarbors_influenceRadiusCorrectly() throws Exception {
        MapEditorController ctrl = newControllerWithoutConstructor();

        // populate internal collections (package-private access)
        ctrl.tiles.addAll(List.of(
            new Tile(5, -1, -4, TileType.FIELDS, 0),  // |x| = 5 ⇒ expected radius 6 (+1)
            new Tile(-3, 0, 3, TileType.HILLS, 0)
        ));

        // Harbor farther away: |z| = 7 ⇒ expected radius 8 (+1)
        ctrl.harbors.add(new Harbor(0, 0, -7, null, 0));

        int radius = computeRadius(ctrl);
        assertThat(radius, is(8));
    }
}
