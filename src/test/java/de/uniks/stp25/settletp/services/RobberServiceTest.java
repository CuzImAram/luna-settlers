package de.uniks.stp25.settletp.services;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.Mockito.CALLS_REAL_METHODS;
import static org.mockito.Mockito.any;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.eq;
import static org.mockito.Mockito.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import de.uniks.stp25.settletp.App;
import de.uniks.stp25.settletp.controller.ingame.components.RobberPopupComponent;
import de.uniks.stp25.settletp.model.Player;
import de.uniks.stp25.settletp.model.Point3D;
import de.uniks.stp25.settletp.model.Tile;
import de.uniks.stp25.settletp.model.cache.ActiveGameCache;
import de.uniks.stp25.settletp.model.enums.TileType;
import de.uniks.stp25.settletp.util.HexGridUtil;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import javafx.application.Platform;
import javafx.beans.property.SimpleObjectProperty;
import javafx.collections.FXCollections;
import javafx.embed.swing.JFXPanel;
import javafx.geometry.Point2D;
import javafx.scene.image.ImageView;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.Pane;
import javafx.stage.Stage;
import javax.inject.Provider;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

/**
 * Consolidated test class for RobberService – covers all public / private branches mainly for
 * line-coverage purposes.
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class RobberServiceTest {

    /* ---------------------------------------------------- */
    /*  Boot JavaFX once                                     */
    /* ---------------------------------------------------- */
    @BeforeAll
    static void bootFx() {
        new JFXPanel();
    }

    /* ---------------- mocks & SUT ----------------------- */
    @Mock
    ActiveGameCache cache;
    @Mock
    ActiveGameService agService;
    @Mock
    BoardGeometryService geometryService;
    @Mock
    Provider<App> appProvider;
    @Mock
    App app;
    @Mock
    Provider<RobberPopupComponent> popupProvider;

    BoardMappingService mapping = new BoardMappingService();

    @InjectMocks
    RobberService robber;

    /* ------------ reflection helper --------------------- */
    private static void set(String f, Object o, Object v) throws Exception {
        Field fd = o.getClass().getDeclaredField(f);
        fd.setAccessible(true);
        fd.set(o, v);
    }

    private static Object get(String f, Object o) throws Exception {
        Field fd = o.getClass().getDeclaredField(f);
        fd.setAccessible(true);
        return fd.get(o);
    }

    /* --------------- common stub ------------------------ */
    @BeforeEach
    void prepare() throws Exception {
        set("mappingService", robber, mapping);
        set("activeGameCache", robber, cache);

        var tiles = javafx.collections.FXCollections.observableArrayList(
            new Tile(0, 0, 0, TileType.DESERT, 0));
        when(cache.getTiles()).thenReturn(tiles);
        when(cache.getLastRob()).thenReturn(new Point3D(0, 0, 0));

        when(appProvider.get()).thenReturn(app);
        when(app.stage()).thenReturn(mock(Stage.class));
        when(app.initAndRender(any(RobberPopupComponent.class), anyMap())).thenReturn(
            mock(RobberPopupComponent.class));

        // generic popup instance so initRobberPopup() can run
        when(popupProvider.get()).thenReturn(mock(RobberPopupComponent.class));
    }

    /* =====================================================================
     * 1) drawRobber() – verifies pixel position
     * =================================================================== */
    @Test
    void drawRobber_placesSpriteAtCentre() throws Exception {

        mapping.updateLayout(20, 80, 40);

        set("boardPane", robber, new Pane());
        set("robberView", robber, new ImageView());
        set("highlightView", robber, new ImageView());
        set("robberPosX", robber, 0);
        set("robberPosY", robber, 0);
        set("robberPosZ", robber, 0);

        CountDownLatch l = new CountDownLatch(1);
        Platform.runLater(() -> {
            robber.updateLayout(20);
            l.countDown();
        });
        assertTrue(l.await(200, TimeUnit.MILLISECONDS));

        ImageView rv = (ImageView) get("robberView", robber);
        assertEquals(80 - rv.getFitWidth() / 2, rv.getLayoutX(), 0.1);
        assertEquals(40 - rv.getFitHeight() / 2, rv.getLayoutY(), 0.1);
    }

    /* =====================================================================
     * 2) onBoardClick() – ensures robPlayer() is reached
     * =================================================================== */
    @Test
    void onBoardClick_triggersRobPlayer() throws Exception {

        mapping.updateLayout(15, 0, 0);

        RobberService spy = Mockito.spy(robber);
        set("mappingService", spy, mapping);
        set("boardPane", spy, new Pane());
        set("highlightView", spy, new ImageView());
        set("robberView", spy, new ImageView());
        set("placeRobber", spy, true);
        set("robberPosX", spy, 9);
        set("robberPosY", spy, -9);
        set("robberPosZ", spy, 0);
        set("activeGameCache", spy, cache);

        Tile desert = cache.getTiles().get(0);

        try (var util = Mockito.mockStatic(HexGridUtil.class, CALLS_REAL_METHODS)) {
            util.when(() -> HexGridUtil.adjacentOwners(eq(desert), any())).thenReturn(List.of());

            BoardMappingService mapSpy = Mockito.spy(mapping);
            doReturn(desert).when(mapSpy).tileAtPixel(any(Point2D.class), any());
            set("mappingService", spy, mapSpy);

            MouseEvent click = new MouseEvent(MouseEvent.MOUSE_CLICKED, 4, 4, 4, 4,
                MouseButton.PRIMARY, 1, false, false, false, false, true, false, false, true, false,
                false, null);

            spy.onBoardClick(click);
            verify(agService).robPlayer(isNull(), eq(desert.x()), eq(desert.y()), eq(desert.z()));
        }
    }

    /* =====================================================================
     * 3) “Smoke” methods only for additional coverage
     * =================================================================== */
    @Test
    void remainingMethods_smoke() throws Exception {

        /* ---- initRobber() + destroy() ---------------- */
        Pane pane = new Pane();
        robber.initRobber(pane);
        assertEquals(2, pane.getChildren().size());

        /* ---- handleRobEvents() ----------------------- */
        when(cache.getLastRob()).thenReturn(new Point3D(1, -1, 0));
        invokePrivate(robber, "handleRobEvents");

        /* ---- onMouseMove() --------------------------- */
        mapping.updateLayout(10, 0, 0);
        MouseEvent mv = new MouseEvent(MouseEvent.MOUSE_MOVED, 0, 0, 0, 0, MouseButton.NONE, 1,
            false, false, false, false, false, false, false, false, false, false, null);
        invokePrivate(robber, "onMouseMove", mv);

        /* ---- initRobberToDesert() -------------------- */
        when(cache.getTiles()).thenReturn(javafx.collections.FXCollections.observableArrayList(
            new Tile(0, 0, 0, TileType.DESERT, 7)));
        invokePrivate(robber, "initRobberToDesert");
        verify(cache, atLeastOnce()).setLastRob(any(Point3D.class));

        /* ---- destroy() ------------------------------- */
        robber.destroy();
        assertNull(get("boardPane", robber));
    }

    /* =====================================================================
     * 4) updateRobberPos() – copies cube coordinates and calls drawRobber()
     * =================================================================== */
    @Test
    void updateRobberPos_updatesCoordsAndCallsDraw() throws Exception {

        // create a spy so we can verify drawRobber()
        RobberService spy = Mockito.spy(robber);
        set("mappingService", spy, mapping);      // inject real mapping
        set("boardPane", spy, new Pane());
        set("robberView", spy, new ImageView());

        // ActiveGameCache returns a new robber position
        when(cache.getLastRob()).thenReturn(new Point3D(2, -2, 0));

        // we only want to know that drawRobber() is invoked – no FX work
        doNothing().when(spy).drawRobber();

        // invoke the private method via reflection
        var m = RobberService.class.getDeclaredMethod("updateRobberPos");
        m.setAccessible(true);
        m.invoke(spy);

        // verify coordinates have been copied
        assertEquals(2, get("robberPosX", spy));
        assertEquals(-2, get("robberPosY", spy));
        assertEquals(0, get("robberPosZ", spy));

        // and drawRobber() was called exactly once
        verify(spy, times(1)).drawRobber();
    }

    /* =====================================================================
     * 5) initRobberToDesert() – fallback branch + listener
     * =================================================================== */
    @Test
    void initRobberToDesert_fallbackAndListener() throws Exception {

        // 1. Observable list ohne Desert
        var tiles = FXCollections.observableArrayList(new Tile(1, -1, 0, TileType.FOREST, 4));
        when(cache.getTiles()).thenReturn(tiles);

        // 2. Spy, damit wir verify(setLastRob)
        RobberService spy = Mockito.spy(robber);
        set("activeGameCache", spy, cache);

        // 3. Methode (privat) aufrufen
        var m = RobberService.class.getDeclaredMethod("initRobberToDesert");
        m.setAccessible(true);
        m.invoke(spy);

        // 3a. Fallback: should place robber on (0,0,0)
        verify(cache, times(1)).setLastRob(new Point3D(0, 0, 0));

        // 4. Jetzt Desert-Tile hinzufügen -> Listener soll feuern
        Tile desert = new Tile(2, -2, 0, TileType.DESERT, 7);

        CountDownLatch latch = new CountDownLatch(1);
        Platform.runLater(() -> {           // listener läuft auf FX-Thread
            tiles.add(desert);
            latch.countDown();
        });
        latch.await(200, TimeUnit.MILLISECONDS);

        // 5. Listener hat Koordinaten gesetzt
        verify(cache).setLastRob(new Point3D(desert.x(), desert.y(), desert.z()));
    }

    /* =====================================================================
     * 6) moveRobberPos – only user itself adjacent  -> robPlayer(null,…)
     * =================================================================== */
    @Test
    void moveRobberPos_onlyOwnPlayer_adjacent() throws Exception {

        // Spy so we can verify robPlayer()
        RobberService spy = Mockito.spy(robber);
        set("mappingService", spy, mapping);
        set("activeGameCache", spy, cache);
        set("placeRobber", spy, true);

        set("highlightView", spy, new ImageView());
        set("boardPane", spy, new Pane());

        // tile that will be passed to the method
        Tile target = new Tile(1, -1, 0, TileType.FIELDS, 5);

        // current robber position somewhere else
        set("robberPosX", spy, 5);
        set("robberPosY", spy, -5);
        set("robberPosZ", spy, 0);

        // current player property
        Player me = new Player(null, "me", null, false, 0, null, null, 0, 0, null, 0);
        when(cache.getCurrentPlayerProperty()).thenReturn(new SimpleObjectProperty<>(me));

        // adjacentOwners returns ONLY the same player
        Player same = new Player(null, "me", null, false, 0, null, null, 0, 0, null, 0);
        try (var util = Mockito.mockStatic(HexGridUtil.class, CALLS_REAL_METHODS)) {
            util.when(() -> HexGridUtil.adjacentOwners(eq(target), eq(cache)))
                .thenReturn(new ArrayList<>(List.of(same)));  // mutable list

            invokePrivate(spy, "moveRobberPos", target);

            // robPlayer() must be called with null (no enemy to rob)
            verify(agService).robPlayer(isNull(), eq(target.x()), eq(target.y()), eq(target.z()));
        }
    }

    /* =====================================================================
     * 7) moveRobberPos – exactly one foreign player adjacent
     * =================================================================== */
    @Test
    void moveRobberPos_singleForeignPlayer() throws Exception {

        RobberService spy = Mockito.spy(robber);
        set("mappingService", spy, mapping);
        set("activeGameCache", spy, cache);
        set("placeRobber", spy, true);

        set("highlightView", spy, new ImageView());
        set("boardPane", spy, new Pane());

        Tile target = new Tile(2, -2, 0, TileType.FIELDS, 4);
        set("robberPosX", spy, 9);
        set("robberPosY", spy, -9);
        set("robberPosZ", spy, 0);

        // own player
        Player me = new Player(null, "me", null, false, 0, null, null, 0, 0, null, 0);
        when(cache.getCurrentPlayerProperty()).thenReturn(new SimpleObjectProperty<>(me));

        // foreign player
        Player enemy = new Player(null, "enemy", null, false, 0, null, null, 0, 0, null, 0);

        try (var util = Mockito.mockStatic(HexGridUtil.class, CALLS_REAL_METHODS)) {
            util.when(() -> HexGridUtil.adjacentOwners(eq(target), eq(cache)))
                .thenReturn(new ArrayList<>(List.of(me, enemy))); // mutable list

            invokePrivate(spy, "moveRobberPos", target);

            // robPlayer() must be called with the enemy’s userId
            verify(agService).robPlayer(eq("enemy"), eq(target.x()), eq(target.y()),
                eq(target.z()));
        }
    }

    /* ---------------- modified helper ------------------ */
    private void invokePrivate(Object target, String name, Object... args) throws Exception {
        for (var m : target.getClass().getDeclaredMethods()) {
            if (!m.getName().equals(name) || m.getParameterCount() != args.length) {
                continue;
            }
            boolean match = true;
            Class<?>[] pts = m.getParameterTypes();
            for (int i = 0; i < pts.length; i++) {
                if (!pts[i].isAssignableFrom(args[i].getClass())) {
                    match = false;
                    break;
                }
            }
            if (match) {
                m.setAccessible(true);
                m.invoke(target, args);
                return;
            }
        }
        throw new NoSuchMethodException(name);
    }
}