package de.uniks.stp25.settletp.controller.ingame.components;

import de.uniks.stp25.settletp.App;
import de.uniks.stp25.settletp.model.enums.DevelopmentCardType;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.event.EventHandler;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Tooltip;
import javafx.scene.image.ImageView;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import org.fulib.fx.annotation.controller.Component;
import org.fulib.fx.annotation.event.OnRender;
import org.fulib.fx.annotation.param.Param;

import javax.inject.Inject;
import javax.inject.Provider;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;

@Component(view = "DevelopmentCardMenuComponent.fxml")
public class DevelopmentCardMenuComponent extends StackPane {

    @FXML
    private StackPane menuStackPane;
    @FXML
    private Button openMenuButton;
    @FXML
    public HBox devCardContainer;
    @FXML
    public Button checkBox;

    @Param("parentOverlay")
    public StackPane parentOverlay;

    @Inject
    App app;

    @Inject
    Provider<DevCardComponent> devCardComponentProvider;

    private final ObjectProperty<DevCardComponent> selectedComponent = new SimpleObjectProperty<>(null);
    private final ObjectProperty<DevCardComponent> hoveredComponent = new SimpleObjectProperty<>(null);

    private final EventHandler<MouseEvent> closeMenuHandler = event -> {
        // If the menu is visible and the click was outside of this component
        if (menuStackPane.isVisible() && !this.getBoundsInParent().contains(event.getX(), event.getY())) {
            menuStackPane.setVisible(false);
            openMenuButton.setVisible(true);
            if (selectedComponent.get() != null) {
                selectedComponent.set(null);
            }
        }
    };

    @Inject
    public DevelopmentCardMenuComponent() {
    }

    @OnRender
    public void render() {
        Tooltip acceptTooltip = new Tooltip("accept");
        acceptTooltip.getStyleClass().add("trade-pane");
        acceptTooltip.setShowDelay(javafx.util.Duration.seconds(0.5));
        checkBox.setTooltip(acceptTooltip);

        openMenuButton.setOnAction(event -> {
            openMenuButton.setVisible(false);
            menuStackPane.setVisible(true);
        });

        parentOverlay.addEventFilter(MouseEvent.MOUSE_CLICKED, closeMenuHandler);


        parentOverlay.getChildren().add(this);
        StackPane.setAlignment(this, Pos.BOTTOM_LEFT);
        StackPane.setMargin(this, new Insets(0, 0, 10, 10));

        List<DevelopmentCardType> cardTypes = new ArrayList<>(Arrays.asList(DevelopmentCardType.values()));
        Collections.reverse(cardTypes);

        for (DevelopmentCardType type : cardTypes) {
            if (type != DevelopmentCardType.UNKNOWN && type != DevelopmentCardType.NEW) {
                DevCardComponent component = devCardComponentProvider.get();
                devCardContainer.getChildren().addFirst(app.initAndRender(component, Map.of(
                    "cardType", type,
                    "selection", selectedComponent,
                    "hovered", hoveredComponent
                )));
            }
        }

        selectedComponent.addListener((obs, oldVal, newVal) -> {
            boolean selected = newVal != null;
            checkBox.setDisable(!selected);
            ((ImageView) checkBox.getGraphic()).setImage(DevelopmentCardType.getCheckboxImage(selected));
        });
    }

    public void destroy() {
        parentOverlay.getChildren().remove(this);
        parentOverlay.removeEventFilter(MouseEvent.MOUSE_CLICKED, closeMenuHandler);
    }
}
