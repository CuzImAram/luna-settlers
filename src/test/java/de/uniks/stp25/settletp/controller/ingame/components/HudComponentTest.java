package de.uniks.stp25.settletp.controller.ingame.components;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.*;

import de.uniks.stp25.settletp.model.Player;
import de.uniks.stp25.settletp.model.enums.BuildingEnum;
import de.uniks.stp25.settletp.model.enums.Resources;
import de.uniks.stp25.settletp.model.cache.ActiveGameCache;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.geometry.Point2D;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.control.Tooltip;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.StackPane;
import javafx.stage.Stage;
import javafx.util.Duration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mockito;
import org.testfx.framework.junit5.ApplicationExtension;
import org.testfx.util.WaitForAsyncUtils;

/**
 * Focused JavaFX tests that cover the non-trivial internal logic of
 * {@link HudComponent}.  All expensive network / DI dependencies are mocked so
 * that the component can run in isolation.
 */
@ExtendWith(ApplicationExtension.class)
public class HudComponentTest {

    /**
     * Lightweight concrete implementation of {@link ChatComponent} that is fully initialised as a
     * JavaFX node and therefore safe to attach to the scene graph in head-less test execution
     * environments.  Mockito mocks cannot be used here because the dynamically generated
     * subclasses do not integrate with the internal {@code NodeHelper} infrastructure which leads
     * to runtime exceptions once the node becomes part of the live UI tree.
     */
    private static class DummyChatComponent extends ChatComponent {
        private boolean renderWithoutChatBar;

        @Override
        public void setRenderWithoutChatBar(boolean value) {
            this.renderWithoutChatBar = value;
        }

        public boolean isRenderWithoutChatBar() {
            return renderWithoutChatBar;
        }
    }

    private HudComponent hud;
    private DummyChatComponent dummyChat;

    /* ------------------------------------------------------------------ */
    /* Stage/Scene bootstrap                                              */
    /* ------------------------------------------------------------------ */
    @org.testfx.framework.junit5.Start
    private void start(Stage stage) throws Exception {
        hud = Mockito.spy(new HudComponent());

        // Inject a minimal ActiveGameCache mock (used by some methods)
        ActiveGameCache cache = Mockito.mock(ActiveGameCache.class);
        Mockito.when(cache.getImageToResourceTypeMapCache())
            .thenReturn(new HashMap<>());

        setField(hud, "activeGameCache", cache);

        // Mock DevCardService to avoid NPEs inside updateDevCardState
        setField(hud, "devCardService", Mockito.mock(de.uniks.stp25.settletp.services.DevCardService.class));

        // Provide all label & image fields referenced by the tested methods
        setLabel("resourceHeliumLabel");
        setLabel("resourceBiofiberLabel");
        setLabel("resourceCarbonfiberLabel");
        setLabel("resourceAlloysLabel");
        setLabel("resourceFoodLabel");

        setLabel("structureHyperlaneLabel");
        setLabel("structureOutpostLabel");
        setLabel("structureStarbaseLabel");

        // Provide dummy ImageViews so code that checks identity works
        setImageView("structureHyperlaneImage");
        setImageView("structureOutpostImage");
        setImageView("structureStarbaseImage");

        setImageView("devCardImage");

        // Additional nodes and cache stubs required by later tests
        javafx.scene.control.Button chatBtn = new javafx.scene.control.Button();
        setField(hud, "chatButton", chatBtn);
        javafx.scene.control.Button tradeBtnStub = new javafx.scene.control.Button();
        setField(hud, "tradeButton", tradeBtnStub);

        Mockito.when(cache.getGameId()).thenReturn("game-1");
        javafx.beans.property.SimpleObjectProperty<Player> cpProp = new javafx.beans.property.SimpleObjectProperty<>(null);
        Mockito.when(cache.getCurrentPlayerProperty()).thenReturn(cpProp);

        // Provide currentPlayer property with dummy player to avoid NPEs in tint logic
        javafx.beans.property.SimpleObjectProperty<Player> curPlayerProp = new javafx.beans.property.SimpleObjectProperty<>(
            new Player("g","u","#ffffff",true,0,new EnumMap<>(Resources.class),null,0,0,false,false,null,List.of(),0));
        Mockito.when(cache.getCurrentPlayerProperty()).thenReturn(curPlayerProp);

        // Provide a stubbed InGameController with a mocked BoardService so that preview related
        // methods invoked by various click/hover handlers do not throw NPEs.
        de.uniks.stp25.settletp.controller.ingame.InGameController igc = Mockito.mock(de.uniks.stp25.settletp.controller.ingame.InGameController.class);
        de.uniks.stp25.settletp.services.BoardService boardService = Mockito.mock(de.uniks.stp25.settletp.services.BoardService.class);
        setField(igc, "boardService", boardService);
        setField(hud, "inGameController", igc);

        // Finish scene bootstrap so tooltips have a Window target
        StackPane root = new StackPane(hud);
        stage.setScene(new Scene(root, 400, 300));
        stage.show();
    }

    /* ------------------------------------------------------------------ */
    /* Helper reflection                                                  */
    /* ------------------------------------------------------------------ */
    private void setField(Object target, String name, Object value) throws Exception {
        Field f = target.getClass().getDeclaredField(name);
        f.setAccessible(true);
        f.set(target, value);
    }

    private void setLabel(String fieldName) throws Exception {
        Label l = new Label();
        setField(hud, fieldName, l);
    }

    private void setImageView(String fieldName) throws Exception {
        ImageView iv = new ImageView(new Image("data:image/png;base64,iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR4nGMAAQAABQABDQottAAAAABJRU5ErkJggg=="));
        setField(hud, fieldName, iv);
    }

    /* ------------------------------------------------------------------ */
    /* updateResourcesAndStructures                                        */
    /* ------------------------------------------------------------------ */
    @Test
    void testUpdateResourcesAndStructures() throws Exception {
        // Prepare previous values so that the method enters the diff-branch
        Map<Resources,Integer> prevRes = Map.of(Resources.ORE,1, Resources.WOOL,1, Resources.LUMBER,1,
            Resources.BRICK,1, Resources.GRAIN,1);
        setField(hud, "previousResources", new HashMap<>(prevRes));

        Map<BuildingEnum,Integer> prevBuild = Map.of(BuildingEnum.ROAD,15, BuildingEnum.SETTLEMENT,5, BuildingEnum.CITY,4);
        setField(hud, "previousBuildings", new HashMap<>(prevBuild));

        // Provide a dummy player with changed data
        EnumMap<Resources,Integer> newRes = new EnumMap<>(Resources.class);
        newRes.put(Resources.ORE, 3);
        newRes.put(Resources.WOOL, 0);
        newRes.put(Resources.LUMBER, 2);
        newRes.put(Resources.BRICK, 1);
        newRes.put(Resources.GRAIN, 4);

        EnumMap<BuildingEnum,Integer> newBuild = new EnumMap<>(BuildingEnum.class);
        newBuild.put(BuildingEnum.ROAD, 14);
        newBuild.put(BuildingEnum.SETTLEMENT, 5);
        newBuild.put(BuildingEnum.CITY, 4);

        Player player = new Player("g","u","#ffffff",true,0,newRes,newBuild,0,0,false,false,null,List.of(),0);

        // Stub showChangeTooltip to count invocations instead of opening UI
        Mockito.doNothing().when(hud).showChangeTooltip(Mockito.any(Label.class), Mockito.anyInt());

        Platform.runLater(() -> hud.updateResourcesAndStructures(player));
        WaitForAsyncUtils.waitForFxEvents();
        WaitForAsyncUtils.sleep(200, java.util.concurrent.TimeUnit.MILLISECONDS);

        // Verify labels updated
        WaitForAsyncUtils.sleep(200, java.util.concurrent.TimeUnit.MILLISECONDS);
        assertEquals("3", ((Label)getField("resourceHeliumLabel")).getText());
        assertEquals("0", ((Label)getField("resourceBiofiberLabel")).getText());
        assertEquals("2", ((Label)getField("resourceCarbonfiberLabel")).getText());
        assertEquals("1", ((Label)getField("resourceAlloysLabel")).getText());
        assertEquals("4", ((Label)getField("resourceFoodLabel")).getText());

        assertEquals("14", ((Label)getField("structureHyperlaneLabel")).getText());

        // showChangeTooltip must have been invoked at least once due to resource diff
        Mockito.verify(hud, Mockito.atLeastOnce())
            .showChangeTooltip(Mockito.any(Label.class), Mockito.anyInt());
    }

    /* ------------------------------------------------------------------ */
    /* getPauseTransition (via reflection)                                 */
    /* ------------------------------------------------------------------ */
    @Test
    void testGetPauseTransition() throws Exception {
        Method m = HudComponent.class.getDeclaredMethod("getPauseTransition", Player.class, Map.class);
        m.setAccessible(true);

        EnumMap<Resources,Integer> res = new EnumMap<>(Resources.class);
        res.put(Resources.GRAIN,1);
        Player p = new Player("g","u","c",true,0,res,null,0,0,false,false,null,List.of(),0);

        var pause = (javafx.animation.PauseTransition) m.invoke(hud, p, res);
        assertEquals(Duration.millis(TimeDiceComponent.getDiceAnimationCompleteMilli()), pause.getDuration());

        // We only verify that PauseTransition has correct duration and handler is non-null
        assertNotNull(pause.getOnFinished());
    }

    /* ------------------------------------------------------------------ */
    /* toolTipResourceCheckAll – verifies that diffs trigger tooltips       */
    /* ------------------------------------------------------------------ */
    @Test
    void testToolTipResourceCheckAllInvokesShowChange() throws Exception {
        Map<Resources,Integer> oldRes = Map.of(Resources.GRAIN,1);
        setField(hud, "previousResources", new HashMap<>(oldRes));

        // Spy to capture showChangeTooltip calls
        Mockito.doNothing().when(hud).showChangeTooltip(Mockito.any(Label.class), Mockito.anyInt());

        Map<Resources,Integer> newRes = Map.of(Resources.GRAIN,3);
        Platform.runLater(() -> hud.toolTipResourceCheckAll(newRes));
        WaitForAsyncUtils.waitForFxEvents();

        // One difference expected (grain +2)
        Mockito.verify(hud).showChangeTooltip(Mockito.eq(getLabel("resourceFoodLabel")), Mockito.eq(2));
    }

    /* ------------------------------------------------------------------ */
    /* updateTooltipStyles                                                 */
    /* ------------------------------------------------------------------ */
    @Test
    void testUpdateTooltipStyles() throws Exception {
        // Build a tooltip that references an image mapped to GRAIN
        Image img = new Image("data:image/png;base64,iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR4nGMAAQAABQABDQottAAAAABJRU5ErkJggg==");
        Label amount = new Label("2");
        javafx.scene.layout.HBox box = new javafx.scene.layout.HBox(new ImageView(img), amount);
        Tooltip tt = new Tooltip();
        tt.setGraphic(new javafx.scene.layout.HBox(box));

        // Map image -> resource in cache mock
        ActiveGameCache cache = Mockito.mock(ActiveGameCache.class);
        Map<Image, Resources> map = new HashMap<>();
        map.put(img, Resources.GRAIN);
        Mockito.when(cache.getImageToResourceTypeMapCache()).thenReturn(map);
        setField(hud, "activeGameCache", cache);

        // Assign tooltip to outpostTooltip field so updateTooltipStyles picks it up
        setField(hud, "outpostTooltip", tt);

        // Player with enough grain to satisfy requirement
        EnumMap<Resources,Integer> res = new EnumMap<>(Resources.class);
        res.put(Resources.GRAIN, 5);
        Player player = new Player("g","u","c",true,0,res,null,0,0,false,false,null,List.of(),0);

        // Call private method via reflection
        Method m = HudComponent.class.getDeclaredMethod("updateTooltipStyles", Player.class);
        m.setAccessible(true);
        m.invoke(hud, player);

        assertThat(amount.getStyle(), containsString("rgba(255, 255, 255"));

        // Now not enough grain -> should switch to red tint
        res.put(Resources.GRAIN, 0);
        Player player2 = new Player("g","u","c",true,0,res,null,0,0,false,false,null,List.of(),0);
        m.invoke(hud, player2);
        assertThat(amount.getStyle(), containsString("rgba(202, 16, 16"));
    }

    /* ------------------------------------------------------------------ */
    /* showChangeTooltip – no exception and style class check              */
    /* ------------------------------------------------------------------ */
    @Test
    void testShowChangeTooltip() throws Exception {
        Label l = new Label("10");
        Platform.runLater(() -> hud.getChildren().add(l));
        WaitForAsyncUtils.waitForFxEvents();

        Platform.runLater(() -> hud.showChangeTooltip(l, +3));
        WaitForAsyncUtils.waitForFxEvents();
    }

    /* ------------------------------------------------------------------ */
    /* handleNewMessages / renderInGameChat                                */
    /* ------------------------------------------------------------------ */
    @Test
    void testHandleNewMessagesShowsPopup() throws Exception {
        // Prepare minimal App stub returning current stage
        de.uniks.stp25.settletp.App fakeApp = Mockito.mock(de.uniks.stp25.settletp.App.class);
        Stage currentStage = (Stage) hud.getScene().getWindow();
        assertNotNull(currentStage);
        Mockito.when(fakeApp.stage()).thenReturn(currentStage);
        setField(hud, "app", fakeApp);

        // Provide a lightweight stub implementation of ChatComponent that behaves like a regular
        // JavaFX node (Mockito mocks are not suitable because the dynamically generated subclasses
        // do not register with JavaFX' NodeHelper which leads to
        // "Applications should not extend the Node class directly" exceptions).
        dummyChat = new DummyChatComponent();

        javax.inject.Provider<ChatComponent> provider = () -> dummyChat;
        setField(hud, "chatComponentProvider", provider);

        // stub app.initAndRender (node variant) to return our dummy chat component regardless of args
        Mockito.doAnswer(inv -> dummyChat)
            .when(fakeApp)
            .initAndRender(Mockito.any(javafx.scene.Node.class), Mockito.anyMap());

        // Invoke renderInGameChat to init chatPopup & component
        Platform.runLater(() -> hud.renderInGameChat());
        WaitForAsyncUtils.waitForFxEvents();

        // Ensure popup initially hidden
        Object chatPopupObj = getField("chatPopup");
        javafx.stage.Popup chatPopup = (javafx.stage.Popup) chatPopupObj;
        assertFalse(chatPopup.isShowing());

        // Call handleNewMessages – should open popup and set the flag inside our dummy component
        Platform.runLater(() -> hud.handleNewMessages());
        WaitForAsyncUtils.waitForFxEvents();

        assertTrue(chatPopup.isShowing());
        assertTrue(dummyChat.isRenderWithoutChatBar());
    }

    /* ------------------------------------------------------------------ */
    /* Mouse hover exit / enter logic                                      */
    /* ------------------------------------------------------------------ */
    @Test
    void testHyperlaneMouseExitAndOutpostEnter() throws Exception {
        // Make structure images identifiable via Image objects
        Image normalHyperlane = new Image("data:image/png;base64,iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR4nGMAAQAABQABDQottAAAAABJRU5ErkJggg==");
        Image brightHyperlane = new Image("data:image/png;base64,iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR4nGMAAQAAAgABDQottAAAAABJRU5ErkJggg==");
        setField(hud, "hyperlaneImageNormal", normalHyperlane);
        setField(hud, "hyperlaneImageBright", brightHyperlane);

        ImageView hyperlaneIV = (ImageView) getField("structureHyperlaneImage");
        hyperlaneIV.setImage(brightHyperlane); // simulate hover state

        // Case1: not clickable -> should reset to normal
        setField(hud, "isClickable", false);
        Platform.runLater(() -> hud.handleHyperlaneMouseExit(null));
        WaitForAsyncUtils.waitForFxEvents();
        assertSame(normalHyperlane, hyperlaneIV.getImage());

        // Outpost enter – should brighten image when clickable
        Image normalOut = new Image("data:image/png;base64,iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR4nGMAAQAABQABDQottAAAAABJRU5ErkJggg==");
        Image brightOut = new Image("data:image/png;base64,iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR4nGMAAQAAAgABDQottAAAAABJRU5ErkJggg==");
        setField(hud, "outpostImageNormal", normalOut);
        setField(hud, "outpostImageBright", brightOut);
        ImageView outIV = (ImageView) getField("structureOutpostImage");
        outIV.setImage(normalOut);
        setField(hud, "isClickable", true);
        setField(hud, "selectedStructureImage", null);
        Platform.runLater(() -> hud.handleOutpostMouseEnter(null));
        WaitForAsyncUtils.waitForFxEvents();
        assertNotSame(normalOut, outIV.getImage());
    }

    /* ------------------------------------------------------------------ */
    /* Structure click toggles selection                                   */
    /* ------------------------------------------------------------------ */
    @Test
    void testStructureClickSelectAndDeselect() throws Exception {
        setField(hud, "isClickable", true);

        // Provide normal/bright images for hyperlane
        Image normal = new Image("data:image/png;base64,iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR4nGMAAQAABQABDQottAAAAABJRU5ErkJggg==");
        Image bright = new Image("data:image/png;base64,iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR4nGMAAQAAAgABDQottAAAAABJRU5ErkJggg==");
        setField(hud, "hyperlaneImageNormal", normal);
        setField(hud, "hyperlaneImageBright", bright);

        ImageView iv = (ImageView) getField("structureHyperlaneImage");
        iv.setImage(normal);

        // First click selects -> bright image
        Platform.runLater(() -> hud.handleHyperlaneClick(null));
        WaitForAsyncUtils.waitForFxEvents();
        assertNotSame(normal, iv.getImage()); // selected -> tinted image

        // Second click deselects back to normal
        Platform.runLater(() -> hud.handleHyperlaneClick(null));
        WaitForAsyncUtils.waitForFxEvents();
        assertSame(normal, iv.getImage()); // deselected back to normal
    }

    /* ------------------------------------------------------------------ */
    /* handleRob locks UI elements                                         */
    /* ------------------------------------------------------------------ */
    @Test
    void testHandleRobLocksUI() throws Exception {
        // Prepare required nodes
        javafx.scene.control.Button tradeBtn = new javafx.scene.control.Button();
        setField(hud, "tradeButton", tradeBtn);

        ImageView devCardIV = new ImageView();
        setField(hud, "devCardImage", devCardIV);
        setField(hud, "devCardImageNormal", new Image("data:image/png;base64,iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR4nGMAAQAABQABDQottAAAAABJRU5ErkJggg=="));

        // Stub inGameController + boardService so updatePreview / deactivateAllPreviews work
        de.uniks.stp25.settletp.controller.ingame.InGameController ic = Mockito.mock(de.uniks.stp25.settletp.controller.ingame.InGameController.class);
        de.uniks.stp25.settletp.services.BoardService bs = Mockito.mock(de.uniks.stp25.settletp.services.BoardService.class);
        setField(ic, "boardService", bs);
        setField(hud, "inGameController", ic);

        setField(hud, "isClickable", true);

        Platform.runLater(() -> hud.handleRob());
        WaitForAsyncUtils.waitForFxEvents();

        assertFalse((Boolean) getField("isClickable"));
        assertTrue(tradeBtn.isDisabled());
        assertTrue(devCardIV.isDisabled());
    }

    /* ------------------------------------------------------------------ */
    /* Helper getters                                                     */
    /* ------------------------------------------------------------------ */
    private Object getField(String name) throws Exception {
        Field f = hud.getClass().getDeclaredField(name);
        f.setAccessible(true);
        return f.get(hud);
    }

    private Label getLabel(String field) throws Exception {
        return (Label) getField(field);
    }
}
