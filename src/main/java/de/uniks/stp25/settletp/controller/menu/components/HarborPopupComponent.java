package de.uniks.stp25.settletp.controller.menu.components;

import de.uniks.stp25.settletp.model.Harbor;
import de.uniks.stp25.settletp.model.enums.Resources;
import de.uniks.stp25.settletp.services.MapEditorService;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.layout.VBox;
import org.fulib.fx.annotation.controller.Component;
import org.fulib.fx.annotation.event.OnInit;
import org.fulib.fx.annotation.event.OnRender;

/**
 * Popup that allows the user to assign a {@link Resources} type to a {@link Harbor} in the map
 * editor. The layout is defined in {@code HarborPopupComponent.fxml}.
 */
@Component(view = "HarborPopupComponent.fxml")
public class HarborPopupComponent extends VBox {

    @FXML
    public Button generalButton;
    @FXML
    public Button grainButton;
    @FXML
    public Button woolButton;
    @FXML
    public Button lumberButton;
    @FXML
    public Button brickButton;
    @FXML
    public Button oreButton;

    private MapEditorService editorService;

    private Harbor targetHarbor;

    public HarborPopupComponent() {
        // needed for DI
    }

    @OnInit
    public void init() {
        setVisible(false); // initially hidden – it is shown by the map editor when required
    }

    // --- FXML action handlers ---------------------------------------------------------
    @FXML
    public void handleGeneral() {
        applySelection(null);
    }

    @FXML
    public void handleGrain() {
        applySelection(Resources.GRAIN);
    }

    @FXML
    public void handleWool() {
        applySelection(Resources.WOOL);
    }

    @FXML
    public void handleLumber() {
        applySelection(Resources.LUMBER);
    }

    @FXML
    public void handleBrick() {
        applySelection(Resources.BRICK);
    }

    @FXML
    public void handleOre() {
        applySelection(Resources.ORE);
    }

    private void applySelection(Resources res) {
        if (editorService != null && targetHarbor != null) {
            editorService.setHarborResource(targetHarbor, res);
        }
        hidePopup();
    }

    /**
     * Displays the popup and sets the harbor whose resource should be edited.
     */
    public void showForHarbor(Harbor harbor, MapEditorService service) {
        this.targetHarbor = harbor;
        this.editorService = service;
        setVisible(true);
        toFront();
    }

    /**
     * Hides the popup without changing anything.
     */
    public void hidePopup() {
        setVisible(false);
        this.targetHarbor = null;
    }
}
