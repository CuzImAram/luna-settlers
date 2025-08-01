package de.uniks.stp25.settletp.controller.ingame.components;

import de.uniks.stp25.settletp.model.enums.Resources;
import javafx.beans.property.ObjectProperty;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.image.ImageView;
import javafx.scene.layout.StackPane;
import org.fulib.fx.annotation.controller.Component;
import org.fulib.fx.annotation.event.OnRender;
import org.fulib.fx.annotation.param.Param;

import javax.inject.Inject;

@Component(view = "ResourceSingleButtonComponent.fxml")
public class ResourceSingleButtonComponent extends StackPane {

    @FXML
    public ImageView resourceImage;
    @FXML
    public Label resourceCountLabel;

    @Param("resource")
    public Resources resource;
    @Param("selection")
    public ObjectProperty<ResourceSingleButtonComponent> selection;
    @Param("hovered")
    public ObjectProperty<ResourceSingleButtonComponent> hovered;

    private boolean selected = false;

    @Inject
    public ResourceSingleButtonComponent() {
    }

    @OnRender
    public void render() {
        // Set the resource image
        resourceImage.setImage(Resources.textureFor(resource));

        // Initially hide the count label
        resourceCountLabel.setVisible(false);

        // Handle click events
        this.setOnMouseClicked(event -> {
            setSelected(!selected);
            if (selected) {
                selection.set(this);
            } else {
                if (selection.get() == this) {
                    selection.set(null);
                }
            }
        });

        // Handle hover events - only show when nothing is selected
        this.hoverProperty().addListener((obs, oldVal, newVal) -> {
            if (selection.get() == null) { // Only when nothing is selected
                if (newVal) {
                    hovered.set(this);
                } else {
                    if (hovered.get() == this) {
                        hovered.set(null);
                    }
                }
            }
        });

        // Listen to selection changes
        selection.addListener((obs, oldSelection, newSelection) -> {
            if (newSelection != this && selected) {
                setSelected(false);
            }
            updateVisibility();
        });

        // Listen to hover changes
        hovered.addListener((obs, oldHover, newHover) -> updateVisibility());

        updateVisibility();
    }

    private void setSelected(boolean selected) {
        this.selected = selected;
        updateVisibility();
    }

    private void updateVisibility() {
        boolean showLabel = false;

        if (selected) {
            // Always show label when selected
            showLabel = true;
        } else if (selection.get() == null && hovered.get() == this) {
            // Show label when hovering, but only if nothing is selected
            showLabel = true;
        }

        resourceCountLabel.setVisible(showLabel);
    }

    public Resources getResource() {
        return resource;
    }

    public boolean isSelected() {
        return selected;
    }
}
