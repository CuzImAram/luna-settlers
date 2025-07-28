package de.uniks.stp25.settletp.controller.menu;

import static de.uniks.stp25.settletp.util.ControllerUtil.*;

import de.uniks.stp25.settletp.*;
import de.uniks.stp25.settletp.controller.*;
import de.uniks.stp25.settletp.controller.menu.components.*;
import de.uniks.stp25.settletp.model.*;
import de.uniks.stp25.settletp.model.dto.*;
import de.uniks.stp25.settletp.model.token.*;
import de.uniks.stp25.settletp.network.websocket.*;
import de.uniks.stp25.settletp.services.rest.*;
import de.uniks.stp25.settletp.util.*;
import java.util.*;
import java.util.Map;
import javafx.collections.*;
import javafx.fxml.*;
import javafx.scene.control.*;
import javafx.scene.input.*;
import javax.inject.*;
import org.fulib.fx.annotation.controller.*;
import org.fulib.fx.annotation.event.*;

@Title("Luna Settlers - Edit Menu")
@Controller
public class EditMenuController extends SimpleController {

    public static final AppLogger logger = AppLogger.of(EditMenuController.class);

    /* __________ FXML Elements __________ */
    @FXML
    public Button newMapButton;
    @FXML
    public ListView<MapTemplate> mapListView;
    @FXML
    public Button backButton;

    /* __________ Injects __________ */
    @Inject
    MapTemplatesService mapTemplatesService;
    @Inject
    public Provider<EditMenuComponent> editMenuComponentProvider;
    @Inject
    TokenProvider tokenProvider;
    @Inject
    WebSocketBus webSocketBus;
    /* __________ Params __________ */
    private final ObservableList<MapTemplate> mapList = FXCollections.observableArrayList();


    @Inject
    public EditMenuController() {
        // Default constructor for Dagger injection
    }

    @OnInit
    public void init() {
        disposables.subscribe(
            this.mapTemplatesService
                .getMapTemplates()
                .observeOn(fx_Scheduler)
                .subscribe(
                    maps -> {
                        logger.info("EDIT", "Loaded map templates: " + maps.size());
                        for (MapTemplate m : maps) {
                            if (m.createdBy().equals(tokenProvider.getCurrentUser()._id())) {
                                mapList.add(m);
                            }
                        }
                    },
                    error -> logger.error("EDIT",
                        "Error loading map templates: " + error.getMessage())
                )
        );
    }

    @OnRender
    public void render() {
        // This method is called when the controller is rendered.
        // You can add any logic here that needs to be executed when the view is displayed.
        configureListView(
            (App) app,
            mapListView,
            mapList,
            mapTemp -> app.initAndRender(editMenuComponentProvider.get(),
                Map.of("item", mapTemp, "currentUserId", tokenProvider.getCurrentUser()._id())),
            Comparator.comparing(MapTemplate::updatedAt, Comparator.reverseOrder()),
            false

        );

        this.newMapButton.setOnMouseClicked(this::handleNewMapButton);
        this.backButton.setOnMouseClicked(this::handleBackButton);
    }

    private void handleBackButton(MouseEvent mouseEvent) {
        app.show("/login/mainMenu");
    }

    private void handleNewMapButton(MouseEvent mouseEvent) {
        List<TileTemplate> emptyTiles = new ArrayList<>();
        List<HarborTemplate> emptyHarbors = new ArrayList<>();
        String mapPicture = MapTemplateUtil.getBase64MapTemplate(null);
        CreateMapTemplateDto dto = new CreateMapTemplateDto(
            "Untitled Map",
            mapPicture,            // icon (maybe base64 or URL later)
            "Hello World",            // description
            emptyTiles,     // tiles (empty list instead of null)
            emptyHarbors      // harbors (empty list instead of null)
        );
        disposables.subscribe(
            this.mapTemplatesService.createMapTemplate(dto)
                .observeOn(fx_Scheduler)
                .subscribe(
                    response -> logger.info("EDIT", "Created new map template:" + response.name()),
                    error -> logger.error("EDIT",
                        "Error creating map template: " + error.getMessage())
                )
        );
    }

    @OnDestroy
    public void destroy() {
        this.disposables.dispose();
    }

}
