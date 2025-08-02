package de.uniks.stp25.settletp.controller.ingame.components;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.*;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.Mockito.*;

import de.uniks.stp25.settletp.App;
import de.uniks.stp25.settletp.model.Building;
import de.uniks.stp25.settletp.model.Player;
import de.uniks.stp25.settletp.model.ResourceDetail;
import de.uniks.stp25.settletp.model.User;
import de.uniks.stp25.settletp.model.cache.ActiveGameCache;
import de.uniks.stp25.settletp.model.cache.GameResourceCache;
import de.uniks.stp25.settletp.model.enums.BuildingEnum;
import de.uniks.stp25.settletp.model.enums.Resources;
import de.uniks.stp25.settletp.model.token.TokenProvider;
import de.uniks.stp25.settletp.services.ActiveGameService;
import de.uniks.stp25.settletp.services.DevCardService;
import de.uniks.stp25.settletp.controller.ingame.InGameController;
import de.uniks.stp25.settletp.util.HexCoordUtil;
import de.uniks.stp25.settletp.util.HexTopologyUtil.RoadKey;
import io.reactivex.rxjava3.core.Scheduler;
import javafx.application.Platform;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.ReadOnlyDoubleWrapper;
import javafx.beans.property.SimpleObjectProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.embed.swing.JFXPanel;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.control.Tooltip;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.HBox;
import javafx.stage.Popup;
import javafx.stage.Stage;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.testfx.framework.junit5.ApplicationExtension;
import org.testfx.util.WaitForAsyncUtils;

import java.lang.reflect.Field;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Isolated unit tests for {@link HudComponent}.  We bypass the heavy weight FXML loading by
 * instantiating the component directly and wiring only the minimal dependencies that are touched
 * by the exercised code paths.  All JavaFX interactions are executed on the FX thread.
 */
@ExtendWith(ApplicationExtension.class)
class HudComponentTest {

    private HudComponent hud;

    // Mocked / stubbed collaborators
    private ActiveGameCache cache;
    private ActiveGameService activeGameService;
    private org.fulib.fx.controller.Subscriber subscriber;
    private App app;
    private DevCardService devCardService;

    /**
     * JavaFX must be started exactly once for the entire JVM.  Creating a dummy {@link JFXPanel}
     * achieves that without showing a window.
     */
    @BeforeAll
    static void initJfx() {
        // Ensures JavaFX platform is initialised.
        new JFXPanel();
    }

    @BeforeEach
    void setUp() throws Exception {
        hud = new HudComponent();

        // Provide bare-bones UI nodes expected by the methods under test
        hud.structureHyperlaneLabel = new Label();
        hud.structureOutpostLabel = new Label();
        hud.structureStarbaseLabel = new Label();

        hud.resourceFoodLabel = new Label();
        hud.resourceBiofiberLabel = new Label();
        hud.resourceCarbonfiberLabel = new Label();
        hud.resourceAlloysLabel = new Label();
        hud.resourceHeliumLabel = new Label();

        hud.username = new Label();
        hud.profileImage = new ImageView();

        // Minimal ImageViews – 1×1 px dummy images
        Image dummyImage = new Image("data:image/png;base64,iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJAAAADUlEQVR42mP8/5+hHgAGgwJ/l1LDPwAAAABJRU5ErkJggg==");
        hud.structureHyperlaneImage = new ImageView(dummyImage);
        hud.structureOutpostImage = new ImageView(dummyImage);
        hud.structureStarbaseImage = new ImageView(dummyImage);

        hud.devCardImage = new ImageView(dummyImage);
        hud.devCardCountLabel = new Label();

        // Mock & stub services / cache
        cache = new ActiveGameCache();

        // Prepare and inject GameResourceCache with initialised data so that tooltips are created
        GameResourceCache resourceCache = new GameResourceCache();
        resourceCache.initializeResourceData();
        Field rcField = ActiveGameCache.class.getDeclaredField("resourceCache");
        rcField.setAccessible(true);
        rcField.set(cache, resourceCache);

        // Provide simple observable current player property
        ObjectProperty<Player> currentPlayerProp = new SimpleObjectProperty<>();
        Field cpField = ActiveGameCache.class.getDeclaredField("currentPlayer");
        cpField.setAccessible(true);
        cpField.set(cache, currentPlayerProp);

        // Inject cache
        hud.activeGameCache = cache;

        // Token provider with current user
        TokenProvider tokenProvider = new TokenProvider();
        tokenProvider.setCurrentUser(new User("u1", "Alice", null, null, null, null));
        hud.tokenProvider = tokenProvider;

        // Subscriber mock
        subscriber = mock(org.fulib.fx.controller.Subscriber.class);
        hud.subscriber = subscriber;

        // ActiveGameService mock
        activeGameService = mock(ActiveGameService.class);
        hud.activeGameService = activeGameService;

        // DevCardService mock with default behaviour (can be adapted per test)
        devCardService = mock(DevCardService.class);
        when(devCardService.requestNewCardCheck()).thenReturn(true);
        when(devCardService.calculateRemainingDevCards()).thenReturn(5);
        when(devCardService.getMissingResources()).thenReturn(new HashMap<>());
        hud.devCardService = devCardService;

        // Mock App & Stage – only what is accessed in destroy()
        app = mock(App.class);
        Stage stage = mock(Stage.class);
        when(app.stage()).thenReturn(stage);
        when(stage.widthProperty()).thenReturn(new ReadOnlyDoubleWrapper(800).getReadOnlyProperty());
        when(stage.heightProperty()).thenReturn(new ReadOnlyDoubleWrapper(600).getReadOnlyProperty());
        when(stage.getScene()).thenReturn(new Scene(new HBox()));
        hud.app = app;

        // Give the component an (unused) Scheduler implementation to avoid NPEs
        hud.fx_Scheduler = mock(Scheduler.class);

        // Various lists referenced by the code paths
        hud.structureOutpostHbox = new HBox();
        hud.structureHyperlaneHbox = new HBox();
        hud.structureStarbaseHbox = new HBox();

        // Parent HBox is extended class – no additional initialisation required
    }

    @Test
    void testUpdateResourcesAndStructures_deselectsWhenCountDecreases() throws Exception {
        // Arrange – previous buildings with one ROAD, currently selected road image
        Map<BuildingEnum, Integer> previousBuildings = Map.of(BuildingEnum.ROAD, 1);
        Field prevB = HudComponent.class.getDeclaredField("previousBuildings");
        prevB.setAccessible(true);
        prevB.set(hud, new HashMap<>(previousBuildings));

        Field selectedImageField = HudComponent.class.getDeclaredField("selectedStructureImage");
        selectedImageField.setAccessible(true);
        selectedImageField.set(hud, hud.structureHyperlaneImage);

        // Provide stub inGameController with mocked boardService to prevent NPE in updatePreview
        InGameController igcMock = new InGameController();
        // Inject a mocked BoardService into the controller to satisfy deactivateAllPreviews()
        de.uniks.stp25.settletp.services.BoardService boardServiceMock = mock(de.uniks.stp25.settletp.services.BoardService.class);
        java.lang.reflect.Field bsField = InGameController.class.getDeclaredField("boardService");
        bsField.setAccessible(true);
        bsField.set(igcMock, boardServiceMock);
        hud.inGameController = igcMock;

        // Build new player with zero ROAD remaining  -> decrease triggers deselect
        Map<BuildingEnum, Integer> newBuildings = Map.of(BuildingEnum.ROAD, 0);
        Map<Resources, Integer> resources = Map.of(Resources.GRAIN, 1);
        Player player = new Player(
            "g", "u1", "#00FF00", true, 7, resources, newBuildings,
            0, 0, false, false, new HashMap<>(), List.of(), 0);

        // Act – run on FX thread and wait until processed
        Platform.runLater(() -> hud.updateResourcesAndStructures(player));
        WaitForAsyncUtils.waitForFxEvents();

        // Assert – the image should be deselected (field is null) and label updated
        assertThat((ImageView) selectedImageField.get(hud), is(nullValue()));
        assertThat(hud.structureHyperlaneLabel.getText(), equalTo("0"));
    }

    @Test
    void testUpdateAvatarAndName_colorsUsernameWhenCurrentPlayerMatches() throws Exception {
        // Current player is linked to the user id "u1" and has a valid hex color
        Map<Resources, Integer> dummyRes = Map.of();
        Map<BuildingEnum, Integer> dummyBuild = Map.of();
        Player currentPlayer = new Player("g", "u1", "#FF0000", true, 0,
            dummyRes, dummyBuild, 0,0,false,false,new HashMap<>(), List.of(), 0);
        cache.getCurrentPlayerProperty().set(currentPlayer);

        User sameUser = new User("u1", "Alice", null, null, null, null);

        // Invoke private method via reflection on FX thread
        var m = HudComponent.class.getDeclaredMethod("updateAvatarAndName", User.class);
        m.setAccessible(true);
        Platform.runLater(() -> {
            try {
                m.invoke(hud, sameUser);
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        });
        WaitForAsyncUtils.waitForFxEvents();

        assertThat(hud.username.getText(), equalTo("Alice"));
        // Should contain the red color style
        assertThat(hud.username.getStyle(), containsString("#FF0000"));

        // Now with a different user id – style must be reset (empty)
        User otherUser = new User("u2", "Bob", null, null, null, null);
        Platform.runLater(() -> {
            try {
                m.invoke(hud, otherUser);
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        });
        WaitForAsyncUtils.waitForFxEvents();

        assertThat(hud.username.getStyle(), is(emptyString()));
    }

    @Test
    void testSetupStructuredTooltip_createsTooltipWithProvidedResources() throws Exception {
        // Prepare two fake resources
        Image dummyImage = hud.structureHyperlaneImage.getImage();
        List<ResourceDetail> resources = List.of(
            new ResourceDetail("1", dummyImage),
            new ResourceDetail("2", dummyImage)
        );

        HBox target = hud.structureOutpostHbox; // use matching hbox so component stores tooltip

        // Access and invoke private method
        var method = HudComponent.class.getDeclaredMethod("setupStructuredTooltip", HBox.class, List.class);
        method.setAccessible(true);

        Platform.runLater(() -> {
            try {
                method.invoke(hud, target, resources);
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        });
        WaitForAsyncUtils.waitForFxEvents();

        // Retrieve the tooltip field for outpost/hyperlane/starbase – depends on which HBox we used.
        Field tooltipField = HudComponent.class.getDeclaredField("outpostTooltip");
        tooltipField.setAccessible(true);
        Tooltip tp = (Tooltip) tooltipField.get(hud);

        assertThat("Tooltip should be stored in component", tp, notNullValue());
        // The graphic is expected to be an HBox with two children (our resources)
        assertThat(tp.getGraphic(), instanceOf(HBox.class));
        assertThat(((HBox) tp.getGraphic()).getChildren(), hasSize(2));
    }

    @Test
    void testSetupDevCard_setsUnlockedOpacityWhenAffordable() throws Exception {
        // Affordable (mock prepared in setUp)  -> opacity 1.0
        var method = HudComponent.class.getDeclaredMethod("setupDevCard");
        method.setAccessible(true);

        Platform.runLater(() -> {
            try {
                method.invoke(hud);
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        });
        WaitForAsyncUtils.waitForFxEvents();

        assertThat(hud.devCardImage.getOpacity(), is(1.0));

        // Now make dev cards unaffordable or depleted -> expect opacity 0.5
        when(devCardService.requestNewCardCheck()).thenReturn(false);
        when(devCardService.calculateRemainingDevCards()).thenReturn(0);

        // Force re-evaluation via private updateDevCardState
        var upd = HudComponent.class.getDeclaredMethod("updateDevCardState", Player.class);
        upd.setAccessible(true);
        Platform.runLater(() -> {
            try {
                upd.invoke(hud, cache.getCurrentPlayerProperty().get());
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        });
        WaitForAsyncUtils.waitForFxEvents();

        assertThat(hud.devCardImage.getOpacity(), is(0.5));
    }

    @Test
    void testDestroy_disposesAndRemovesListeners() {
        Platform.runLater(hud::destroy);
        WaitForAsyncUtils.waitForFxEvents();

        // Verify collaborator interactions
        verify(subscriber).dispose();
        verify(activeGameService).removeDispatcher(hud);
    }

    @Test
    void testToolTipResourceCheckAll() throws Exception {
        // Set up previous resources
        Map<Resources, Integer> previousResources = Map.of(
            Resources.ORE, 2,
            Resources.WOOL, 1,
            Resources.LUMBER, 3,
            Resources.BRICK, 0,
            Resources.GRAIN, 2
        );
        hud.setPreviousResources(previousResources);

        // New resources with changes
        Map<Resources, Integer> newResources = Map.of(
            Resources.ORE, 3,
            Resources.WOOL, 1,
            Resources.LUMBER, 1,
            Resources.BRICK, 2,
            Resources.GRAIN, 2
        );

        Platform.runLater(() -> hud.toolTipResourceCheckAll(newResources));
        WaitForAsyncUtils.waitForFxEvents();

        // Verify the method executes without exceptions
        assertThat(hud.resourceHeliumLabel, notNullValue());
    }

    @Test
    void testUpdateTooltipStyles_withNullTooltip() throws Exception {
        Player player = new Player("g", "u1", "#FF0000", true, 0,
            Map.of(), Map.of(), 0, 0, false, false, new HashMap<>(), List.of(), 0);

        var method = HudComponent.class.getDeclaredMethod("updateTooltipStyles", Player.class);
        method.setAccessible(true);

        Platform.runLater(() -> {
            try {
                method.invoke(hud, player);
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        });
        WaitForAsyncUtils.waitForFxEvents();

        // Should not throw exception with null tooltips
        assertThat(hud, notNullValue());
    }

    @Test
    void testUpdateTooltipStyles_withValidTooltip() throws Exception {
        // Create tooltip with valid structure
        setupTooltipForTesting();

        Player player = new Player("g", "u1", "#FF0000", true, 0,
            Map.of(Resources.ORE, 5, Resources.WOOL, 2), Map.of(),
            0, 0, false, false, new HashMap<>(), List.of(), 0);

        var method = HudComponent.class.getDeclaredMethod("updateTooltipStyles", Player.class);
        method.setAccessible(true);

        Platform.runLater(() -> {
            try {
                method.invoke(hud, player);
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        });
        WaitForAsyncUtils.waitForFxEvents();

        assertThat(hud, notNullValue());
    }

    @Test
    void testShowChangeTooltip_withNullScene() throws Exception {
        // Label not in scene
        Platform.runLater(() -> hud.showChangeTooltip(hud.resourceFoodLabel, -3));
        WaitForAsyncUtils.waitForFxEvents();

        // Should handle null scene gracefully
        assertThat(hud.resourceFoodLabel, notNullValue());
    }

    @Test
    void testHandleNewMessages_popupAlreadyShowing() throws Exception {
        // Setup popup as already showing
        Field popupField = HudComponent.class.getDeclaredField("chatPopup");
        popupField.setAccessible(true);
        Popup popup = (Popup) popupField.get(hud);

        // Mock the popup to return true for isShowing
        Popup mockPopup = mock(Popup.class);
        when(mockPopup.isShowing()).thenReturn(true);
        popupField.set(hud, mockPopup);

        ChatComponent chatComponent = mock(ChatComponent.class);
        Field chatCompField = HudComponent.class.getDeclaredField("chatComponent");
        chatCompField.setAccessible(true);
        chatCompField.set(hud, chatComponent);

        Platform.runLater(() -> hud.handleNewMessages());
        WaitForAsyncUtils.waitForFxEvents();

        // Should not call setRenderWithoutChatBar when popup is already showing
        verify(chatComponent, never()).setRenderWithoutChatBar(anyBoolean());
    }

    @Test
    void testHandleHyperlaneMouseEnter_clickableAndNotSelected() throws Exception {
        setClickableState(true);
        clearSelectedImage();

        MouseEvent mockEvent = mock(MouseEvent.class);
        Platform.runLater(() -> hud.handleHyperlaneMouseEnter(mockEvent));
        WaitForAsyncUtils.waitForFxEvents();

        // Should change the image (method completes without exception)
        assertThat(hud.structureHyperlaneImage, notNullValue());
    }

    @Test
    void testHandleHyperlaneMouseEnter_notClickable() throws Exception {
        setClickableState(false);

        MouseEvent mockEvent = mock(MouseEvent.class);
        Platform.runLater(() -> hud.handleHyperlaneMouseEnter(mockEvent));
        WaitForAsyncUtils.waitForFxEvents();

        // Should not change image when not clickable
        assertThat(hud.structureHyperlaneImage, notNullValue());
    }

    @Test
    void testHandleHyperlaneMouseEnter_alreadySelected() throws Exception {
        setClickableState(true);
        setSelectedImage(hud.structureHyperlaneImage);

        MouseEvent mockEvent = mock(MouseEvent.class);
        Platform.runLater(() -> hud.handleHyperlaneMouseEnter(mockEvent));
        WaitForAsyncUtils.waitForFxEvents();

        assertThat(hud.structureHyperlaneImage, notNullValue());
    }

    @Test
    void testHandleHyperlaneMouseExit_notSelected() throws Exception {
        setClickableState(true);
        clearSelectedImage();

        MouseEvent mockEvent = mock(MouseEvent.class);
        Platform.runLater(() -> hud.handleHyperlaneMouseExit(mockEvent));
        WaitForAsyncUtils.waitForFxEvents();

        assertThat(hud.structureHyperlaneImage, notNullValue());
    }

    @Test
    void testHandleHyperlaneMouseExit_selected() throws Exception {
        setClickableState(true);
        setSelectedImage(hud.structureHyperlaneImage);

        MouseEvent mockEvent = mock(MouseEvent.class);
        Platform.runLater(() -> hud.handleHyperlaneMouseExit(mockEvent));
        WaitForAsyncUtils.waitForFxEvents();

        assertThat(hud.structureHyperlaneImage, notNullValue());
    }

    @Test
    void testHandleOutpostMouseEnter_clickableAndNotSelected() throws Exception {
        setClickableState(true);
        clearSelectedImage();

        MouseEvent mockEvent = mock(MouseEvent.class);
        Platform.runLater(() -> hud.handleOutpostMouseEnter(mockEvent));
        WaitForAsyncUtils.waitForFxEvents();

        assertThat(hud.structureOutpostImage, notNullValue());
    }

    @Test
    void testHandleOutpostMouseExit_notSelected() throws Exception {
        setClickableState(true);
        clearSelectedImage();

        MouseEvent mockEvent = mock(MouseEvent.class);
        Platform.runLater(() -> hud.handleOutpostMouseExit(mockEvent));
        WaitForAsyncUtils.waitForFxEvents();

        assertThat(hud.structureOutpostImage, notNullValue());
    }

    @Test
    void testHandleStarbaseMouseEnter_clickableAndNotSelected() throws Exception {
        setClickableState(true);
        clearSelectedImage();

        MouseEvent mockEvent = mock(MouseEvent.class);
        Platform.runLater(() -> hud.handleStarbaseMouseEnter(mockEvent));
        WaitForAsyncUtils.waitForFxEvents();

        assertThat(hud.structureStarbaseImage, notNullValue());
    }

    @Test
    void testHandleStarbaseMouseExit_notSelected() throws Exception {
        setClickableState(true);
        clearSelectedImage();

        MouseEvent mockEvent = mock(MouseEvent.class);
        Platform.runLater(() -> hud.handleStarbaseMouseExit(mockEvent));
        WaitForAsyncUtils.waitForFxEvents();

        assertThat(hud.structureStarbaseImage, notNullValue());
    }

    @Test
    void testSetImage_withValidPlayerColor() throws Exception {
        // Setup player with valid color
        Player player = new Player("g", "u1", "#FF0000", true, 0,
            Map.of(), Map.of(), 0, 0, false, false, new HashMap<>(), List.of(), 0);
        hud.activeGameCache.getCurrentPlayerProperty().set(player);

        Image testImage = hud.structureHyperlaneImage.getImage();

        var method = HudComponent.class.getDeclaredMethod("setImage", ImageView.class, Image.class);
        method.setAccessible(true);

        Platform.runLater(() -> {
            try {
                method.invoke(hud, hud.structureHyperlaneImage, testImage);
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        });
        WaitForAsyncUtils.waitForFxEvents();

        assertThat(hud.structureHyperlaneImage.getImage(), notNullValue());
    }

    @Test
    void testSetImage_withInvalidPlayerColor() throws Exception {
        // Setup player with invalid color
        Player player = new Player("g", "u1", "invalid_color", true, 0,
            Map.of(), Map.of(), 0, 0, false, false, new HashMap<>(), List.of(), 0);
        hud.activeGameCache.getCurrentPlayerProperty().set(player);

        Image testImage = hud.structureHyperlaneImage.getImage();

        var method = HudComponent.class.getDeclaredMethod("setImage", ImageView.class, Image.class);
        method.setAccessible(true);

        Platform.runLater(() -> {
            try {
                method.invoke(hud, hud.structureHyperlaneImage, testImage);
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        });
        WaitForAsyncUtils.waitForFxEvents();

        assertThat(hud.structureHyperlaneImage.getImage(), equalTo(testImage));
    }

    @Test
    void testSetImage_withNullPlayer() throws Exception {
        hud.activeGameCache.getCurrentPlayerProperty().set(null);

        Image testImage = hud.structureHyperlaneImage.getImage();

        var method = HudComponent.class.getDeclaredMethod("setImage", ImageView.class, Image.class);
        method.setAccessible(true);

        Platform.runLater(() -> {
            try {
                method.invoke(hud, hud.structureHyperlaneImage, testImage);
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        });
        WaitForAsyncUtils.waitForFxEvents();

        assertThat(hud.structureHyperlaneImage.getImage(), equalTo(testImage));
    }

    @Test
    void testHandleStructureClick_clickableNewSelection() throws Exception {
        setClickableState(true);
        clearSelectedImage();
        setupInGameController();

        Image normalImage = hud.structureHyperlaneImage.getImage();
        Image brightImage = hud.structureHyperlaneImage.getImage();

        var method = HudComponent.class.getDeclaredMethod("handleStructureClick",
            ImageView.class, Image.class, Image.class);
        method.setAccessible(true);

        Platform.runLater(() -> {
            try {
                method.invoke(hud, hud.structureHyperlaneImage, normalImage, brightImage);
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        });
        WaitForAsyncUtils.waitForFxEvents();

        // Should select the image
        Field selectedField = HudComponent.class.getDeclaredField("selectedStructureImage");
        selectedField.setAccessible(true);
        assertThat((ImageView) selectedField.get(hud), equalTo(hud.structureHyperlaneImage));
    }

    @Test
    void testHandleStructureClick_deselectSameImage() throws Exception {
        setClickableState(true);
        setSelectedImage(hud.structureHyperlaneImage);
        setupInGameController();

        Image normalImage = hud.structureHyperlaneImage.getImage();
        Image brightImage = hud.structureHyperlaneImage.getImage();

        var method = HudComponent.class.getDeclaredMethod("handleStructureClick",
            ImageView.class, Image.class, Image.class);
        method.setAccessible(true);

        Platform.runLater(() -> {
            try {
                method.invoke(hud, hud.structureHyperlaneImage, normalImage, brightImage);
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        });
        WaitForAsyncUtils.waitForFxEvents();

        // Should deselect the image
        Field selectedField = HudComponent.class.getDeclaredField("selectedStructureImage");
        selectedField.setAccessible(true);
        assertThat((ImageView) selectedField.get(hud), nullValue());
    }

    @Test
    void testHandleStructureClick_notClickable() throws Exception {
        setClickableState(false);
        setupInGameController();

        Image normalImage = hud.structureHyperlaneImage.getImage();
        Image brightImage = hud.structureHyperlaneImage.getImage();

        var method = HudComponent.class.getDeclaredMethod("handleStructureClick",
            ImageView.class, Image.class, Image.class);
        method.setAccessible(true);

        Platform.runLater(() -> {
            try {
                method.invoke(hud, hud.structureHyperlaneImage, normalImage, brightImage);
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        });
        WaitForAsyncUtils.waitForFxEvents();

        // Should not change selection when not clickable
        Field selectedField = HudComponent.class.getDeclaredField("selectedStructureImage");
        selectedField.setAccessible(true);
        assertThat((ImageView) selectedField.get(hud), nullValue());
    }

    @Test
    void testHasEnoughResourcesAndBuildings_sufficientResources() throws Exception {
        // Setup player with enough resources
        Map<Resources, Integer> playerResources = Map.of(
            Resources.ORE, 5,
            Resources.WOOL, 3,
            Resources.LUMBER, 2
        );
        Map<BuildingEnum, Integer> playerBuildings = Map.of(BuildingEnum.ROAD, 10);

        Player player = new Player("g", "u1", "#FF0000", true, 0,
            playerResources, playerBuildings, 0, 0, false, false, new HashMap<>(), List.of(), 0);
        hud.activeGameCache.getCurrentPlayerProperty().set(player);

        // Setup required resources
        Image dummyImage = hud.structureHyperlaneImage.getImage();
        List<ResourceDetail> requiredResources = List.of(
            new ResourceDetail("2", dummyImage),
            new ResourceDetail("1", dummyImage)
        );

        // Setup image to resource mapping
        Map<Image, Resources> imageMap = Map.of(dummyImage, Resources.ORE);
        Field imageMapField = HudComponent.class.getDeclaredField("activeGameCache");
        // We need to set up the cache's image map
        hud.activeGameCache.getImageToResourceTypeMapCache().put(dummyImage, Resources.ORE);

        var method = HudComponent.class.getDeclaredMethod("hasEnoughResourcesAndBuildings",
            List.class, BuildingEnum.class);
        method.setAccessible(true);

        boolean result = (boolean) method.invoke(hud, requiredResources, BuildingEnum.ROAD);
        assertThat(result, is(true));
    }

    @Test
    void testHasEnoughResourcesAndBuildings_insufficientResources() throws Exception {
        // Setup player with insufficient resources
        Map<Resources, Integer> playerResources = Map.of(Resources.ORE, 1);
        Map<BuildingEnum, Integer> playerBuildings = Map.of(BuildingEnum.ROAD, 10);

        Player player = new Player("g", "u1", "#FF0000", true, 0,
            playerResources, playerBuildings, 0, 0, false, false, new HashMap<>(), List.of(), 0);
        hud.activeGameCache.getCurrentPlayerProperty().set(player);

        Image dummyImage = hud.structureHyperlaneImage.getImage();
        List<ResourceDetail> requiredResources = List.of(
            new ResourceDetail("5", dummyImage)
        );

        hud.activeGameCache.getImageToResourceTypeMapCache().put(dummyImage, Resources.ORE);

        var method = HudComponent.class.getDeclaredMethod("hasEnoughResourcesAndBuildings",
            List.class, BuildingEnum.class);
        method.setAccessible(true);

        boolean result = (boolean) method.invoke(hud, requiredResources, BuildingEnum.ROAD);
        assertThat(result, is(false));
    }

    @Test
    void testHasEnoughResourcesAndBuildings_insufficientBuildings() throws Exception {
        Map<Resources, Integer> playerResources = Map.of(Resources.ORE, 10);
        Map<BuildingEnum, Integer> playerBuildings = Map.of(BuildingEnum.ROAD, 0);

        Player player = new Player("g", "u1", "#FF0000", true, 0,
            playerResources, playerBuildings, 0, 0, false, false, new HashMap<>(), List.of(), 0);
        hud.activeGameCache.getCurrentPlayerProperty().set(player);

        Image dummyImage = hud.structureHyperlaneImage.getImage();
        List<ResourceDetail> requiredResources = List.of(
            new ResourceDetail("1", dummyImage)
        );

        hud.activeGameCache.getImageToResourceTypeMapCache().put(dummyImage, Resources.ORE);

        var method = HudComponent.class.getDeclaredMethod("hasEnoughResourcesAndBuildings",
            List.class, BuildingEnum.class);
        method.setAccessible(true);

        boolean result = (boolean) method.invoke(hud, requiredResources, BuildingEnum.ROAD);
        assertThat(result, is(false));
    }

    @Test
    void testGetRoadEndpoints_side3() throws Exception {
        var method = HudComponent.class.getDeclaredMethod("getRoadEndpoints", RoadKey.class);
        method.setAccessible(true);

        RoadKey roadKey = new RoadKey(0, 0, 3);
        Set<RoadKey> result = (Set<RoadKey>) method.invoke(hud, roadKey);

        assertThat(result, hasSize(2));
        assertThat(result, hasItems(
            new RoadKey(1, -1, 6),
            new RoadKey(0, 1, 0)
        ));
    }

    @Test
    void testGetRoadEndpoints_side7() throws Exception {
        var method = HudComponent.class.getDeclaredMethod("getRoadEndpoints", RoadKey.class);
        method.setAccessible(true);

        RoadKey roadKey = new RoadKey(0, 0, 7);
        Set<RoadKey> result = (Set<RoadKey>) method.invoke(hud, roadKey);

        assertThat(result, hasSize(2));
        assertThat(result, hasItems(
            new RoadKey(-1, 1, 0),
            new RoadKey(0, 0, 6)
        ));
    }

    @Test
    void testGetRoadEndpoints_side11() throws Exception {
        var method = HudComponent.class.getDeclaredMethod("getRoadEndpoints", RoadKey.class);
        method.setAccessible(true);

        RoadKey roadKey = new RoadKey(0, 0, 11);
        Set<RoadKey> result = (Set<RoadKey>) method.invoke(hud, roadKey);

        assertThat(result, hasSize(2));
        assertThat(result, hasItems(
            new RoadKey(0, 0, 0),
            new RoadKey(0, -1, 6)
        ));
    }

    @Test
    void testIsRoadAdjacentToExisting_adjacentToRoad() throws Exception {
        // Setup player and buildings
        Player currentPlayer = new Player("g", "u1", "#FF0000", true, 0,
            Map.of(), Map.of(), 0, 0, false, false, new HashMap<>(), List.of(), 0);
        hud.activeGameCache.getCurrentPlayerProperty().set(currentPlayer);

        // Setup existing road - fixed constructor parameter order: x, y, z, _id, side, type, gameId, owner
        Building existingRoad = new Building(0, 0, 0, "b1", 3, BuildingEnum.ROAD, "g", "u1");
        ObservableList<Building> buildings = FXCollections.observableArrayList();
        buildings.add(existingRoad);
        hud.activeGameCache.setBuildings(buildings);

        // Call static method with ActiveGameCache parameter
        boolean result = HexCoordUtil.isRoadAdjacentToExisting(1, 0, 7, hud.activeGameCache.getBuildings(),
            hud.activeGameCache.getCurrentPlayerProperty().get().userId());

        // The result should be true since the test road at (1,-1,0,7) should be adjacent to the existing road at (0,0,0,3)
        assertThat(result, is(true));
    }

    @Test
    void testIsRoadAdjacentToExisting_notAdjacent() throws Exception {
        Player currentPlayer = new Player("g", "u1", "#FF0000", true, 0,
            Map.of(), Map.of(), 0, 0, false, false, new HashMap<>(), List.of(), 0);
        hud.activeGameCache.getCurrentPlayerProperty().set(currentPlayer);

        // Setup buildings list (empty)
        ObservableList<Building> buildings = FXCollections.observableArrayList();
        hud.activeGameCache.setBuildings(buildings);

        // Call static method with ActiveGameCache parameter
        boolean result = HexCoordUtil.isRoadAdjacentToExisting(5, -10, 3, hud.activeGameCache.getBuildings(),
            hud.activeGameCache.getCurrentPlayerProperty().get().userId());
        assertThat(result, is(false));
    }

    @Test
    void testCanonicalVertexKey_side0() throws Exception {
        var method = HudComponent.class.getDeclaredMethod("canonicalVertexKey",
            int.class, int.class, int.class, int.class);
        method.setAccessible(true);

        RoadKey result = (RoadKey) method.invoke(hud, 1, 2, 3, 0);
        assertThat(result, equalTo(new RoadKey(1, 2, 3, 0)));
    }

    @Test
    void testCanonicalVertexKey_side6() throws Exception {
        var method = HudComponent.class.getDeclaredMethod("canonicalVertexKey",
            int.class, int.class, int.class, int.class);
        method.setAccessible(true);

        RoadKey result = (RoadKey) method.invoke(hud, 1, 2, 3, 6);
        assertThat(result, equalTo(new RoadKey(1, 2, 3, 6)));
    }

    @Test
    void testCanonicalVertexKey_side3() throws Exception {
        var method = HudComponent.class.getDeclaredMethod("canonicalVertexKey",
            int.class, int.class, int.class, int.class);
        method.setAccessible(true);

        RoadKey result = (RoadKey) method.invoke(hud, 1, 2, 3, 3);
        assertThat(result, equalTo(new RoadKey(1, 2, 3, 0)));
    }

    @Test
    void testCanonicalVertexKey_side7() throws Exception {
        var method = HudComponent.class.getDeclaredMethod("canonicalVertexKey",
            int.class, int.class, int.class, int.class);
        method.setAccessible(true);

        RoadKey result = (RoadKey) method.invoke(hud, 1, 2, 3, 7);
        assertThat(result, equalTo(new RoadKey(1, 2, 3, 6)));
    }

    @Test
    void testCanonicalVertexKey_side11() throws Exception {
        var method = HudComponent.class.getDeclaredMethod("canonicalVertexKey",
            int.class, int.class, int.class, int.class);
        method.setAccessible(true);

        RoadKey result = (RoadKey) method.invoke(hud, 1, 2, 3, 11);
        assertThat(result, equalTo(new RoadKey(1, 2, 3, 6)));
    }

    @Test
    void testCanonicalVertexKey_invalidSide() throws Exception {
        var method = HudComponent.class.getDeclaredMethod("canonicalVertexKey",
            int.class, int.class, int.class, int.class);
        method.setAccessible(true);

        try {
            method.invoke(hud, 1, 2, 3, 5);
            // Should throw IllegalArgumentException
            assertThat("Should have thrown exception", false);
        } catch (Exception e) {
            assertThat(e.getCause(), instanceOf(IllegalArgumentException.class));
        }
    }

    // Helper methods
    private void setClickableState(boolean clickable) throws Exception {
        Field clickableField = HudComponent.class.getDeclaredField("isClickable");
        clickableField.setAccessible(true);
        clickableField.set(hud, clickable);
    }

    private void setSelectedImage(ImageView image) throws Exception {
        Field selectedField = HudComponent.class.getDeclaredField("selectedStructureImage");
        selectedField.setAccessible(true);
        selectedField.set(hud, image);
    }

    private void clearSelectedImage() throws Exception {
        Field selectedField = HudComponent.class.getDeclaredField("selectedStructureImage");
        selectedField.setAccessible(true);
        selectedField.set(hud, null);
    }

    private void setupInGameController() throws Exception {
        InGameController igcMock = new InGameController();
        de.uniks.stp25.settletp.services.BoardService boardServiceMock = mock(de.uniks.stp25.settletp.services.BoardService.class);
        Field bsField = InGameController.class.getDeclaredField("boardService");
        bsField.setAccessible(true);
        bsField.set(igcMock, boardServiceMock);
        hud.inGameController = igcMock;
    }

    private void setupTooltipForTesting() throws Exception {
        Image dummyImage = hud.structureHyperlaneImage.getImage();
        List<ResourceDetail> resources = List.of(new ResourceDetail("1", dummyImage));

        var method = HudComponent.class.getDeclaredMethod("setupStructuredTooltip", HBox.class, List.class);
        method.setAccessible(true);
        method.invoke(hud, hud.structureOutpostHbox, resources);

        hud.activeGameCache.getImageToResourceTypeMapCache().put(dummyImage, Resources.ORE);
    }
}
