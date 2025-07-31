package de.uniks.stp25.settletp.controller.ingame.components;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import de.uniks.stp25.settletp.App;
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
import io.reactivex.rxjava3.core.Scheduler;
import javafx.application.Platform;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.ReadOnlyDoubleWrapper;
import javafx.beans.property.SimpleObjectProperty;
import javafx.embed.swing.JFXPanel;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.control.Tooltip;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.stage.Stage;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mockito;
import org.testfx.framework.junit5.ApplicationExtension;
import org.testfx.util.WaitForAsyncUtils;

import java.lang.reflect.Field;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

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
}
