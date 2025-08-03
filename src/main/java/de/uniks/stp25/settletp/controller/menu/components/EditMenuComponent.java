package de.uniks.stp25.settletp.controller.menu.components;

import de.uniks.stp25.settletp.model.MapTemplate;
import de.uniks.stp25.settletp.services.rest.MapTemplatesService;
import de.uniks.stp25.settletp.util.AppLogger;

import java.time.Instant;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Map;

import de.uniks.stp25.settletp.util.MapTemplateUtil;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.image.ImageView;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.HBox;
import javax.inject.Inject;
import org.fulib.fx.FulibFxApp;
import org.fulib.fx.annotation.controller.Component;
import org.fulib.fx.annotation.event.OnDestroy;
import org.fulib.fx.annotation.event.OnRender;
import org.fulib.fx.annotation.param.Param;
import org.fulib.fx.controller.Subscriber;

@Component(view = "EditMenuComponent.fxml")
public class EditMenuComponent extends HBox {

    private static final AppLogger log = AppLogger.of(EditMenuComponent.class);
    /* __________ FXML Elements __________ */
    @FXML
    public Label nameLabel;
    @FXML
    public Label createdLabel;
    @FXML
    public ImageView iconImageView;
    @FXML
    public Button editButton;
    @FXML
    public Button deleteButton;

    /* __________ Injects __________ */
    @Inject
    Subscriber subscriber;
    @Inject
    MapTemplatesService mapTemplatesService;
    @Inject
    FulibFxApp app;
    /* __________ Params __________ */
    @Param("item")
    public MapTemplate mapTemplate;
    @Param("currentUserId")
    public String currentUserId;


    @Inject
    public EditMenuComponent() {
        // Default constructor
    }

    @OnRender
    public void render() {
        nameLabel.setText(mapTemplate.name().toLowerCase());
        createdLabel.setText(mapTemplate.createdAt());
        Instant instant = Instant.parse(mapTemplate.createdAt());
        ZonedDateTime zonedDateTime = instant.atZone(ZoneId.of("Europe/Berlin"));

        // Format as desired
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm");

        String formatted = zonedDateTime.format(formatter);
        createdLabel.setText(formatted);

        this.deleteButton.setOnMouseClicked(this::handleDelete);
        this.editButton.setOnMouseClicked(this::handleEdit);
        this.iconImageView.setImage(MapTemplateUtil.loadMapTemplate(mapTemplate.icon(),128,128));

    }

    private void handleDelete(MouseEvent event) {
        this.subscriber.subscribe(
            this.mapTemplatesService.deleteMapTemplate(mapTemplate._id())
                .observeOn(FulibFxApp.FX_SCHEDULER)
                .subscribe(
                    res -> log.info("EDIT", "Deleted map template: " + mapTemplate.name()),
                    error -> log.error("EDIT",
                        "Failed to delete map template: " + mapTemplate.name(), error)
                )
        );
    }

    private void handleEdit(MouseEvent event) {
        log.info("EDIT", "Edit button clicked for map template: " + mapTemplate.name());
        app.show("/editMenu/map", Map.of("map", mapTemplate));

    }

    @OnDestroy
    public void destroy() {
        log.info("EDIT", "Destroying EditMenuComponent for map template: " + mapTemplate.name());
        this.subscriber.dispose();
    }
}
