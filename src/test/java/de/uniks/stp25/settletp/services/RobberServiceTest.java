package de.uniks.stp25.settletp.services;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyDouble;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import de.uniks.stp25.settletp.model.Point3D;
import de.uniks.stp25.settletp.model.Tile;
import de.uniks.stp25.settletp.model.cache.ActiveGameCache;
import de.uniks.stp25.settletp.model.enums.TileType;
import de.uniks.stp25.settletp.util.HexGridUtil;
import de.uniks.stp25.settletp.util.RobberService;
import java.util.concurrent.CountDownLatch;
import javafx.application.Platform;
import javafx.beans.property.SimpleDoubleProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.embed.swing.JFXPanel;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.Pane;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.MockedStatic;
import org.mockito.Mockito;

class RobberServiceTest {

    /* ───────────────────────── bootstrap JavaFX once ───────────────────── */
    private static volatile boolean fxStarted;

    @BeforeAll
    static void initFx() {
        if (!fxStarted) {
            new JFXPanel();                       // head-less FX init
            Platform.setImplicitExit(false);
            fxStarted = true;
        }
    }

    /* ───────────────────────────── test fields ──────────────────────────── */
    private RobberService service;
    private ActiveGameCache cache;
    private ActiveGameService gameSvc;
    private BoardGeometryService geometry;
    private Pane board;
    private Runnable robberDrawCb;

    /* ───────────────────────────── set-up ───────────────────────────────── */
    @BeforeEach
    void setUp() {
        cache = mock(ActiveGameCache.class);
        gameSvc = mock(ActiveGameService.class);
        geometry = mock(BoardGeometryService.class);

        when(geometry.hexSizeProperty()).thenReturn(new SimpleDoubleProperty(100));
        when(cache.getLastRob()).thenReturn(new Point3D(1, 0, -1));

        when(cache.getBuildings()).thenReturn(FXCollections.observableArrayList());

        board = new Pane();
        board.setPrefSize(400, 400);
        board.resize(400, 400);

        service = new RobberService();
        service.activeGameCache = cache;
        service.activeGameService = gameSvc;
        service.geometryService = geometry;

        runOnFxAndWait(() -> service.initRobber(board));

        // capture draw-callback
        ArgumentCaptor<Runnable> cap = ArgumentCaptor.forClass(Runnable.class);
        verify(cache).setRobberDrawCallback(cap.capture());
        robberDrawCb = cap.getValue();
    }

    /* ───────────────────────────── tests ────────────────────────────────── */
    @Test
    void callbackDrawsRobber() {
        runOnFxAndWait(robberDrawCb);

        long iv = board.getChildren().stream()
            .filter(n -> n.getClass().getSimpleName().equals("ImageView"))
            .count();
        Assertions.assertTrue(iv >= 2, "Robber + highlight ImageViews expected");
    }

    @Test
    void clickWithoutNeighboursCallsRobPlayer() {
        runOnFxAndWait(robberDrawCb); // bring internal robberPos in sync

        Tile tile = new Tile(0, 0, 0, TileType.DESERT, 0);
        ObservableList<Tile> tiles = FXCollections.observableArrayList(tile);
        when(cache.getTiles()).thenReturn(tiles);

        try (MockedStatic<HexGridUtil> util =
            Mockito.mockStatic(HexGridUtil.class, Mockito.CALLS_REAL_METHODS)) {

            util.when(() -> HexGridUtil.pixelToAxial(any(), anyDouble()))
                .thenReturn(new HexGridUtil.Axial(0, 0));

            util.when(() -> HexGridUtil.adjacentOwners(any(), any()))
                .thenReturn(java.util.Collections.emptyList());

            MouseEvent click = new MouseEvent(MouseEvent.MOUSE_CLICKED,
                200, 200, 200, 200,
                MouseButton.PRIMARY, 1,
                false, false, false, false,
                true, false, false, false,
                true, false, null);

            runOnFxAndWait(() -> service.onBoardClick(click));

            verify(gameSvc).robPlayer(isNull(), eq(0), eq(0), eq(0));
        }
    }

    @Test
    void cleanDoesNotThrow() {
        runOnFxAndWait(service::clean);
    }

    /* ───────────────────────── helper: run on FX thread synchronously ──── */
    private static void runOnFxAndWait(Runnable action) {
        if (Platform.isFxApplicationThread()) {
            action.run();
            return;
        }
        CountDownLatch latch = new CountDownLatch(1);
        Platform.runLater(() -> {
            try {
                action.run();
            } finally {
                latch.countDown();
            }
        });
        try {
            latch.await();
        } catch (InterruptedException ignored) {
        }
    }
}