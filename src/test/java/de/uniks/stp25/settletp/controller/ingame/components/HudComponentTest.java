package de.uniks.stp25.settletp.controller.ingame.components;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.uniks.stp25.settletp.model.Building;
import de.uniks.stp25.settletp.model.Player;
import de.uniks.stp25.settletp.model.ResourceDetail;
import de.uniks.stp25.settletp.model.cache.ActiveGameCache;
import de.uniks.stp25.settletp.model.enums.BuildingEnum;
import de.uniks.stp25.settletp.model.enums.Resources;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.List;
import java.util.Map;
import javafx.embed.swing.JFXPanel;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.image.WritableImage;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

/**
 * Unit-tests for several private helper methods of {@link HudComponent}. The logic is covered via
 * reflection because the public API of the component is tightly coupled to JavaFX and Dagger. Only
 * pure logic branches are exercised – no UI is rendered.
 */
class HudComponentTest {

    private static Method hasEnoughMethod;
    private static Method isRoadAdjacentMethod;
    private static Method setImageMethod;

    @BeforeAll
    static void setUpReflection() throws Exception {
        // Ensure JavaFX runtime is initialised (needed for Image / ImageView usage)
        new JFXPanel(); // initialises JavaFX environment in headless mode

        hasEnoughMethod = HudComponent.class.getDeclaredMethod(
            "hasEnoughResourcesAndBuildings", List.class, BuildingEnum.class);
        hasEnoughMethod.setAccessible(true);

        isRoadAdjacentMethod = HudComponent.class.getDeclaredMethod(
            "isRoadAdjacentToExisting", int.class, int.class, int.class, int.class);
        isRoadAdjacentMethod.setAccessible(true);

        setImageMethod = HudComponent.class.getDeclaredMethod(
            "setImage", javafx.scene.image.ImageView.class, javafx.scene.image.Image.class);
        setImageMethod.setAccessible(true);
    }

    /**
     * Helper that constructs a fresh {@link HudComponent} instance with a prepared
     * {@link ActiveGameCache}. All other injected fields are left <code>null</code> because the
     * tested helper methods only rely on the cache.
     */
    private HudComponent newHudWithCache(ActiveGameCache cache) throws Exception {
        HudComponent hud = HudComponent.class.getDeclaredConstructor().newInstance();
        Field cacheField = HudComponent.class.getDeclaredField("activeGameCache");
        cacheField.setAccessible(true);
        cacheField.set(hud, cache);
        return hud;
    }

    @Test
    void testHasEnoughResourcesAndBuildings_success() throws Exception {
        // Prepare player with sufficient resources and remaining buildings
        Map<Resources, Integer> resources = Map.of(Resources.GRAIN, 3);
        Map<BuildingEnum, Integer> remaining = Map.of(BuildingEnum.SETTLEMENT, 2);
        Player player = new Player(
            "game",
            "me",
            "#FF0000FF",
            true,
            0,
            resources,
            remaining,
            0,
            0,false, false,
            Map.<Resources, Integer>of(),
            null,
            0);

        // ActiveGameCache with player and resource-image mapping
        ActiveGameCache cache = new ActiveGameCache();
        cache.getCurrentPlayerProperty().set(player);

        // Use a mocked Image instance as key inside the mapping
        Image imgMock = Mockito.mock(Image.class);
        cache.getImageToResourceTypeMapCache().put(imgMock, Resources.GRAIN);

        // Resource requirement: 2 grain
        List<ResourceDetail> req = List.of(new ResourceDetail("2", imgMock));

        HudComponent hud = newHudWithCache(cache);

        boolean result = (boolean) hasEnoughMethod.invoke(hud, req, BuildingEnum.SETTLEMENT);
        assertTrue(result, "Player owns enough resources and buildings – should return true");
    }

    @Test
    void testHasEnoughResourcesAndBuildings_notEnoughResources() throws Exception {
        // Player only has 1 grain – requirement will be 2
        Map<Resources, Integer> resources = Map.of(Resources.GRAIN, 1);
        Map<BuildingEnum, Integer> remaining = Map.of(BuildingEnum.SETTLEMENT, 5);
        Player player = new Player(
            "game",
            "me",
            "#00FF00",
            true,
            0,
            resources,
            remaining,
            0,
            0,false, false,
            Map.<Resources, Integer>of(),
            null,
            0);

        ActiveGameCache cache = new ActiveGameCache();
        cache.getCurrentPlayerProperty().set(player);

        Image imgMock = Mockito.mock(Image.class);
        cache.getImageToResourceTypeMapCache().put(imgMock, Resources.GRAIN);

        List<ResourceDetail> req = List.of(new ResourceDetail("2", imgMock));

        HudComponent hud = newHudWithCache(cache);

        boolean result = (boolean) hasEnoughMethod.invoke(hud, req, BuildingEnum.SETTLEMENT);
        assertFalse(result, "Insufficient resources must lead to 'false'");
    }

    @Test
    void testIsRoadAdjacentToExisting() throws Exception {
        ActiveGameCache cache = new ActiveGameCache();

        // Current player owning the road
        Player player = new Player(
            "game",
            "me",
            "#123456",
            true,
            0,
            Map.of(),
            Map.of(),
            0,
            0,false, false,
            Map.of(),
            null,
            0);
        cache.getCurrentPlayerProperty().set(player);

        // Existing road at (0,0,0) side 3 -> candidate (0,0,0,3) should be adjacent (same)
        Building existingRoad = new Building(0, 0, 0, "id", 3,
            BuildingEnum.ROAD, "game", "me");
        cache.getBuildings().add(existingRoad);

        HudComponent hud = newHudWithCache(cache);

        boolean adjacent = (boolean) isRoadAdjacentMethod.invoke(hud, 0, 0, 0, 3);
        assertTrue(adjacent, "Identical road position counts as adjacent");

        // Candidate far away – should be false
        boolean notAdjacent = (boolean) isRoadAdjacentMethod.invoke(hud, 5, -5, 0, 3);
        assertFalse(notAdjacent, "Distant road is not adjacent");
    }

    @Test
    void testSetImage_fallbackToBaseImageWhenNoTint() throws Exception {
        // Player with invalid colour – regex will fail and base image must be kept
        Player player = new Player(
            "game",
            "me",
            "invalidColor",
            true,
            0,
            Map.of(),
            Map.of(),
            0,
            0,false, false,
            Map.of(),
            null,
            0);

        ActiveGameCache cache = new ActiveGameCache();
        cache.getCurrentPlayerProperty().set(player);

        HudComponent hud = newHudWithCache(cache);

        WritableImage base = new WritableImage(1, 1); // simple 1×1 image
        ImageView view = new ImageView();

        // Pre-condition – imageView has no image yet
        assertNull(view.getImage());

        setImageMethod.invoke(hud, view, base);

        assertSame(base, view.getImage(), "With invalid colour the base image must be used");
    }
}
