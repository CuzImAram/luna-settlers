package de.uniks.stp25.settletp.controller.menu;

import de.uniks.stp25.settletp.App;
import de.uniks.stp25.settletp.controller.SimpleController;
import de.uniks.stp25.settletp.controller.menu.components.EditMenuComponent;
import de.uniks.stp25.settletp.model.HarborTemplate;
import de.uniks.stp25.settletp.model.MapTemplate;
import de.uniks.stp25.settletp.model.TileTemplate;
import de.uniks.stp25.settletp.model.dto.CreateMapTemplateDto;
import de.uniks.stp25.settletp.model.token.TokenProvider;
import de.uniks.stp25.settletp.network.websocket.WebSocketBus;
import de.uniks.stp25.settletp.services.rest.MapTemplatesService;
import de.uniks.stp25.settletp.util.AppLogger;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.ListView;
import javafx.scene.input.MouseEvent;
import org.fulib.fx.annotation.controller.Controller;
import org.fulib.fx.annotation.controller.Title;
import org.fulib.fx.annotation.event.OnDestroy;
import org.fulib.fx.annotation.event.OnInit;
import org.fulib.fx.annotation.event.OnRender;

import javax.inject.Inject;
import javax.inject.Provider;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

import static de.uniks.stp25.settletp.util.ControllerUtil.configureListView;
import static de.uniks.stp25.settletp.util.ControllerUtil.subscribeEvent;

@Title("Luna Settlers - Edit Menu")
@Controller
public class EditMenuController extends SimpleController {

    public static final AppLogger logger = AppLogger.of(EditMenuController.class);

    /* __________ FXML Elements __________ */
    @FXML public Button newMapButton;
    @FXML public ListView<MapTemplate> mapListView;
    @FXML public Button backButton;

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
    private ObservableList<MapTemplate> mapList = FXCollections.observableArrayList();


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
                                   for(MapTemplate m: maps){
                                       if (m.createdBy().equals(tokenProvider.getCurrentUser()._id())){
                                           mapList.add(m);
                                       }
                                   }
                               },
                                 error -> {
                                      logger.error("EDIT","Error loading map templates: " + error.getMessage());
                                 }
                       )
        );

        disposables.subscribe(
                subscribeEvent(webSocketBus.mapTemplateEvents(map -> map.data().createdBy().equals(this.tokenProvider.getCurrentUser()._id())),
                        addevt -> this.mapList.add(addevt.data()),
                        updateEvt -> {
                            this.mapList.removeIf(map -> map._id().equals(updateEvt.data()._id()));
                            this.mapList.add(updateEvt.data());
                        },
                        deleteEvt -> this.mapList.removeIf(map -> map._id().equals(deleteEvt.data()._id())),
                        error -> logger.error("EDIT", "WebSocket error: " + error.getMessage()))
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
                 mapTemp -> app.initAndRender(editMenuComponentProvider.get(),Map.of("item", mapTemp, "currentUserId", tokenProvider.getCurrentUser()._id())),
                Comparator.<MapTemplate, Boolean>comparing(
                        map -> !map.createdBy().equals(tokenProvider.getCurrentUser()._id())
                ),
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
        CreateMapTemplateDto dto = new CreateMapTemplateDto(
                "Untitled Map",
                null,            // icon (maybe base64 or URL later)
                "Hello World",            // description
                emptyTiles,     // tiles (empty list instead of null)
                emptyHarbors      // harbors (empty list instead of null)
        );
        disposables.subscribe(
                this.mapTemplatesService.createMapTemplate(dto)
                        .observeOn(fx_Scheduler)
                        .subscribe(
                                response -> {
                                    logger.info("EDIT", "Created new map template:"+response.name() );
                                },
                                error -> logger.error("EDIT", "Error creating map template: " + error.getMessage())
                        )
        );
    }

    @OnDestroy
    public void destroy() {
        this.disposables.dispose();
    }

}
