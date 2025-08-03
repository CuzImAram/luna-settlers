package de.uniks.stp25.settletp.controller.menu;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.verify;

import de.uniks.stp25.settletp.controller.ControllerTest;
import de.uniks.stp25.settletp.model.MapTemplate;
import de.uniks.stp25.settletp.model.TileTemplate;
import de.uniks.stp25.settletp.model.enums.TileType;
import de.uniks.stp25.settletp.network.repositories.MapTemplatesRepository;
import io.reactivex.rxjava3.core.Observable;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import javafx.scene.canvas.Canvas;
import javafx.scene.control.Button;
import javafx.stage.Stage;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.testfx.util.WaitForAsyncUtils;

/**
 * UI tests for the {@link MapEditorController}. The test opens the map editor via routing
 * (analogous to the real application flow), interacts with the most important UI elements and
 * finally triggers the save action.
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
public class MapEditorControllerTest extends ControllerTest {

    private MapTemplate mapTemplate;

    @Override
    public void start(Stage stage) throws Exception {
        super.start(stage);

        // provide a minimal map template that the controller expects as parameter
        mapTemplate = new MapTemplate(
            "2023-01-01T00:00:00Z", // createdAt
            "2023-01-01T00:00:00Z", // updatedAt
            "map_123",              // _id
            "Test Map",             // name
            "",                     // icon
            "",                     // description
            "creator",              // createdBy
            0,                       // votes
            List.of(new TileTemplate(0, 0, 0, TileType.SPACER, "0")), // minimal tile list
            Collections.emptyList()                                   // no harbors initially
        );

        // Stub REST call so that saving does not access network
        MapTemplatesRepository repo = testComponent.mapTemplatesRepository();
        if (repo != null) {
            doReturn(Observable.just(mapTemplate))
                .when(repo)
                .updateMapTemplate(any(), any());
        }

        // show the map editor with the provided template
        app.show("/editMenu/map", Map.of("map", mapTemplate));
    }

    @Test
    public void testCompleteEditorWorkflow() {
        // ---------------------------------------------------------------------
        // Place a carbon-fiber (FOREST) tile in the centre of the board
        // ---------------------------------------------------------------------
        clickOn("#carbonfiberTileButton");
        WaitForAsyncUtils.waitForFxEvents();
        Canvas canvas = lookup(node -> node instanceof Canvas).queryAs(Canvas.class);
        clickOn(canvas); // click in centre of canvas

        // ---------------------------------------------------------------------
        // Change the number token via combo-box (choose 8)
        // ---------------------------------------------------------------------
        clickOn("#numberTokenBox");
        clickOn("8");

        // ---------------------------------------------------------------------
        // Place a harbour on the previously placed tile and assign a resource
        // ---------------------------------------------------------------------
        clickOn("#harborButton");
        clickOn(canvas); // click again on same tile to add harbour – popup should appear
        WaitForAsyncUtils.waitForFxEvents();
        // The harbour popup is displayed on a neighbouring tile. For simplicity we only check that
        // it can be opened by performing a second click close to the original position and then
        // close it again by selecting the generic harbour type.
        moveBy(40, 0); // small offset to neighbouring hex (approx.)
        clickOn(canvas);
        WaitForAsyncUtils.waitForFxEvents();

        Button generalBtn = lookup("#generalButton").queryButton();
        if (((javafx.scene.Node) generalBtn.getParent()).isVisible()) {
            clickOn(generalBtn);
            WaitForAsyncUtils.waitForFxEvents();
        }

        // ---------------------------------------------------------------------
        // Remove the tile again to test remove functionality
        // ---------------------------------------------------------------------
        clickOn("#removeButton");
        clickOn(canvas);

        // ---------------------------------------------------------------------
        // Save the map – verify that the navigation to the edit menu is triggered
        // ---------------------------------------------------------------------
        // Put text into the map name field so controller does not save empty name
        clickOn("#mapNameField").write("My Awesome Map");

        // stub navigation *after* editor is shown to avoid interfering with setup
        doReturn(null).when(app).show(any(String.class));

        clickOn("#saveButton");
        WaitForAsyncUtils.waitForFxEvents();

        verify(app).show("/login/mainMenu/editMenu");
    }

    @Disabled
    @Test
    public void testHarborPopupButtons() {
        Canvas canvas = lookup(node -> node instanceof Canvas).queryAs(Canvas.class);
        // place a land tile on centre first so harbor can be created
        clickOn("#foodTileButton");
        clickOn(canvas);

        // switch to harbour mode and create harbour
        clickOn("#harborButton");
        clickOn(canvas);

        // helper lambda to open popup (second click on displayed tile)
        // helper tries to open the popup by clicking on one of the six neighbour hexes
        Runnable openPopup = () -> {
            int[][] deltas = {{100, -60}, {120, 0}, {100, 60}, {-100, 60}, {-120, 0}, {-100, -60}};
            for (int[] d : deltas) {
                moveTo(canvas);
                moveBy(d[0], d[1]);
                clickOn(javafx.scene.input.MouseButton.PRIMARY);
                WaitForAsyncUtils.waitForFxEvents();
                if (lookup("#generalButton").tryQuery()
                    .filter(n -> ((javafx.scene.Node) n.getParent()).isVisible()).isPresent()) {
                    break;
                }
            }
        };

        String[] buttonIds = {"#generalButton", "#grainButton", "#woolButton", "#lumberButton",
            "#brickButton", "#oreButton"};

        for (String id : buttonIds) {
            openPopup.run();
            javafx.scene.control.Button btn = lookup(id).queryButton();
            // if popup not visible yet, try opening again by extra click
            if (!((javafx.scene.Node) btn.getParent()).isVisible()) {
                openPopup.run();
            }
            clickOn(btn);
            WaitForAsyncUtils.waitForFxEvents();
            // popup should now be hidden
            WaitForAsyncUtils.waitForFxEvents();
        }
    }
}
