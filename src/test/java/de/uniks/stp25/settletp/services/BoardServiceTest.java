package de.uniks.stp25.settletp.services;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import de.uniks.stp25.settletp.*;
import de.uniks.stp25.settletp.controller.*;
import de.uniks.stp25.settletp.controller.ingame.components.*;
import de.uniks.stp25.settletp.model.*;
import de.uniks.stp25.settletp.model.cache.*;
import de.uniks.stp25.settletp.model.enums.*;
import de.uniks.stp25.settletp.model.token.*;
import java.lang.reflect.*;
import java.util.*;
import javafx.beans.property.*;
import javafx.collections.*;
import javafx.scene.layout.*;
import javafx.scene.paint.*;
import javax.inject.*;
import org.junit.jupiter.api.*;
import org.mockito.*;

class BoardServiceTest {

    @InjectMocks
    BoardService boardService;

    @Mock
    BoardGeometryService geometryService;
    @Mock
    ActiveGameCache activeGameCache;
    @Mock
    ActiveGameService activeGameService;
    @Mock
    GameOverCache gameOverCache;
    @Mock
    BoardCanvasService boardCanvasService;
    @Mock
    TokenProvider tokenProvider;
    @Mock
    Provider<RoadComponent> roadProvider;
    @Mock
    Provider<BuildingComponent> buildingProvider;
    @Mock
    BoardMappingService mappingService;
    @Mock
    RobberService robberService;
    @Mock
    App app;

    @Mock
    Game mockGame;

    Pane mockPane;

    @BeforeAll
    static void initFX() {
        new javafx.embed.swing.JFXPanel();
    }

    @BeforeEach
    void setUp() {
        mockPane = new Pane();
        MockitoAnnotations.openMocks(this);
        boardService = new BoardService();
        set("geometryService", geometryService);
        set("activeGameCache", activeGameCache);
        set("activeGameService", activeGameService);
        set("gameOverCache", gameOverCache);
        set("boardCanvasService", boardCanvasService);
        set("tokenProvider", tokenProvider);
        set("roadProvider", roadProvider);
        set("buildingProvider", buildingProvider);
        set("mappingService", mappingService);
        set("robberService", robberService);
        set("app", app);
        int[] foundingOriginVertex = {0, 0, 0, 2};
        set("foundingOriginVertex", foundingOriginVertex);
        when(geometryService.hexSizeProperty()).thenReturn(new SimpleDoubleProperty(42));
        when(activeGameCache.getCurrentPlayerProperty()).thenReturn(new SimpleObjectProperty<>(
            TestConstants.PLAYER));
    }

    private void set(String field, Object value) {
        try {
            Field f = BoardService.class.getDeclaredField(field);
            f.setAccessible(true);
            f.set(boardService, value);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    private void invokePrivate(String methodName) {
        try {
            Method m = BoardService.class.getDeclaredMethod(methodName);
            m.setAccessible(true);
            m.invoke(boardService);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    @Test
    void testSetupBoardRendering() {
        when(mockGame.started()).thenReturn(true);
        when(activeGameCache.getMap()).thenReturn(
            new javafx.beans.property.SimpleObjectProperty<>());
        set("game", mockGame);
        set("boardPane", mockPane);

        boardService.setupBoardRendering();
        boardService.setupBoardRendering(); // second call shouldn't duplicate
    }


    @Test
    void testUpdateHexSizeBinding() {
        when(geometryService.hexSizeProperty()).thenReturn(
            new javafx.beans.property.SimpleDoubleProperty());
        set("boardPane", mock(Pane.class));
        boardService.updateHexSizeBinding();
    }

    @Test
    void testComputeOptimalHexSize_empty() {
        when(geometryService.hexSizeProperty()).thenReturn(
            new javafx.beans.property.SimpleDoubleProperty(42));
        when(activeGameCache.getTiles()).thenReturn(FXCollections.observableArrayList());
        double size = boardService.computeOptimalHexSize();
        assertEquals(42, size);
    }

    @Test
    void testDestroy_idempotent() {
        set("boardPane", new Pane());
        set("destroyed", false);
        boardService.destroy();
        boardService.destroy(); // second call must not fail
    }

    @Test
    void testActivateDeactivateSettlementPreview() {
        set("vertexComponentsByKey", new HashMap<>());
        BuildingComponent bc = mock(BuildingComponent.class);

        when(bc.isEmpty()).thenReturn(true);
        java.util.Map<String, BuildingComponent> map = new HashMap<>();
        map.put("key", bc);
        set("vertexComponentsByKey", map);

        boardService.activateSettlementPreview(null, null);
        boardService.deactivateSettlementPreview();
    }

    @Test
    void testActivateDeactivateCityPreview() {
        Player p = mock(Player.class);
        when(p.remainingBuildings()).thenReturn(java.util.Map.of(BuildingEnum.CITY, 1));
        when(p.userId()).thenReturn("1");
        when(p.color()).thenReturn("#0000FF");
        javafx.beans.property.SimpleObjectProperty<Player> cp = new javafx.beans.property.SimpleObjectProperty<>(
            p);
        when(activeGameCache.getCurrentPlayerProperty()).thenReturn(cp);

        java.util.Map<String, BuildingComponent> map = new HashMap<>();
        BuildingComponent bc = mock(BuildingComponent.class);
        bc.building = new Building(0, 0, 0, "1", 0, BuildingEnum.SETTLEMENT,
            TestConstants.PLAYER.gameId(), TestConstants.PLAYER.userId());
        map.put("key", bc);
        set("vertexComponentsByKey", map);

        boardService.activateCityPreview();
        boardService.deactivateCityPreview();
    }

    @Test
    void testPrivateUpdateRoadVisuals() {
        when(activeGameCache.getBuildings()).thenReturn(FXCollections.observableArrayList());
        when(activeGameCache.getPlayers()).thenReturn(FXCollections.observableArrayList());
        invokePrivate("updateRoadVisuals");
    }

    @Test
    void testPrivateRenderBoard() {
        set("tiles", new ArrayList<>());
        set("boardPane", new Pane());
        set("roadPreviewActive", false);
        set("settlementPreviewActive", false);
        invokePrivate("renderBoard");
    }

    @Test
    void testPrivateReapplyRoadPreview() {
        set("roadPreviewActive", true);
        set("currentFoundingAction", "founding-road-1");
        set("foundingOriginVertex", new int[]{0, 0, 0, 0});
        set("roadPreviewColor", Color.BLUE);

        RoadComponent mockRoad = mock(RoadComponent.class);
        when(mockRoad.isEmpty()).thenReturn(true);
        when(mockRoad.getUserData()).thenReturn(new int[]{0, 0, 0, 0});
        java.util.Map<String, RoadComponent> roads = new HashMap<>();
        roads.put("0", mockRoad);
        set("roadComponentsByKey", roads);

        when(activeGameService.validateRoadPlacement(anyInt(), anyInt(), anyInt(),
            eq(BuildingEnum.ROAD))).thenReturn(true);

        invokePrivate("reapplyRoadPreview");
    }

    @Test
    void testDeactivateRoadPreview() {
        RoadComponent mockRoad = mock(RoadComponent.class);
        when(mockRoad.isInPreview()).thenReturn(true);

        java.util.Map<String, RoadComponent> map = new HashMap<>();
        map.put("key", mockRoad);
        set("roadComponentsByKey", map);
        set("roadPreviewActive", true);

        boardService.deactivateRoadPreview();
        verify(mockRoad).disablePreview();
        verify(mockRoad).showEmptyHitbox();
        verify(mockRoad).disableInteraction();
    }

    @Test
    void testActivateRoadPreviewNoPredicate() {
        RoadComponent mockRoad = mock(RoadComponent.class);
        when(mockRoad.isEmpty()).thenReturn(true);
        when(mockRoad.getUserData()).thenReturn(new int[]{0, 0, 0, 0});

        java.util.Map<String, RoadComponent> map = new HashMap<>();
        map.put("key", mockRoad);
        set("roadComponentsByKey", map);

        Player player = mock(Player.class);
        when(player.userId()).thenReturn("1");
        when(player.color()).thenReturn("#00ff00");
        when(activeGameCache.getPlayers()).thenReturn(FXCollections.observableArrayList(player));

        User user = mock(User.class);
        when(user._id()).thenReturn("1");
        when(tokenProvider.getCurrentUser()).thenReturn(user);

        when(activeGameService.validateRoadPlacement(anyInt(), anyInt(), anyInt(),
            eq(BuildingEnum.ROAD))).thenReturn(true);

        boardService.activateRoadPreview("founding", true);
    }
}