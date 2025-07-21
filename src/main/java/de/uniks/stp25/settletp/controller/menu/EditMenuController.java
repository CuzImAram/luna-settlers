package de.uniks.stp25.settletp.controller.menu;

import de.uniks.stp25.settletp.App;
import de.uniks.stp25.settletp.controller.SimpleController;
import de.uniks.stp25.settletp.controller.menu.components.EditMenuComponent;
import de.uniks.stp25.settletp.model.MapTemplate;
import de.uniks.stp25.settletp.model.token.TokenProvider;
import de.uniks.stp25.settletp.services.rest.MapTemplatesService;
import de.uniks.stp25.settletp.util.AppLogger;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.ListView;
import org.fulib.fx.annotation.controller.Controller;
import org.fulib.fx.annotation.controller.Title;
import org.fulib.fx.annotation.event.OnDestroy;
import org.fulib.fx.annotation.event.OnInit;
import org.fulib.fx.annotation.event.OnRender;

import javax.inject.Inject;
import javax.inject.Provider;

import java.util.Comparator;
import java.util.Map;

import static de.uniks.stp25.settletp.util.ControllerUtil.configureListView;
import static de.uniks.stp25.settletp.util.ControllerUtil.subscribeEvent;

@Title("Luna Settlers")
@Controller
public class EditMenuController extends SimpleController {

    public static final AppLogger logger = AppLogger.of(EditMenuController.class);

    /* __________ FXML Elements __________ */
    @FXML public Button newMapButton;
    @FXML public ListView<MapTemplate> mapListView;

    /* __________ Injects __________ */
    @Inject
    MapTemplatesService mapTemplatesService;
    @Inject
    public Provider<EditMenuComponent> editMenuComponentProvider;
    @Inject
    TokenProvider tokenProvider;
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
                                   this.mapList.addAll(maps);
                               },
                                 error -> {
                                      logger.error("EDIT","Error loading map templates: " + error.getMessage());
                                 }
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
                 mapTemp -> app.initAndRender(editMenuComponentProvider.get(),Map.of("item", mapTemp, "currentUserId", tokenProvider.getCurrentUser()._id())),
                Comparator.<MapTemplate, Boolean>comparing(
                        map -> !map.createdBy().equals(tokenProvider.getCurrentUser()._id())
                ),
                false


        );
    }
    @OnDestroy
    public void destroy() {
        // This method is called when the controller is destroyed.
        // You can add any cleanup logic here if needed.
    }
}
