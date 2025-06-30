package de.uniks.stp25.settletp.controller.ingame.components;

import de.uniks.stp25.settletp.App;
import de.uniks.stp25.settletp.model.cache.ActiveGameCache;
import de.uniks.stp25.settletp.model.enums.Resources;
import de.uniks.stp25.settletp.model.token.TokenProvider;
import de.uniks.stp25.settletp.services.ActiveGameService;
import de.uniks.stp25.settletp.util.AppLogger;
import de.uniks.stp25.settletp.util.SoundUtil;
import javafx.beans.property.IntegerProperty;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.image.ImageView;
import javafx.scene.layout.VBox;
import javax.inject.Inject;
import org.fulib.fx.annotation.controller.Component;
import org.fulib.fx.annotation.event.OnInit;
import org.fulib.fx.annotation.event.OnRender;
import org.fulib.fx.annotation.param.Param;

@Component(view = "DiscardResourceComponent.fxml")
public class DiscardResourceComponent extends VBox {

    /* __________ Logger __________ */
    public static final AppLogger log = AppLogger.of(DiscardResourceComponent.class);

    /* __________ FXML Elements __________ */
    @FXML
    public Button addButton;
    @FXML
    public Button subtractButton;
    @FXML
    public ImageView resourceImage;
    @FXML
    Label resourceCountLabel;

    /* __________ Injects __________ */
    @Inject
    App app;
    @Inject
    public TokenProvider tokenProvider;
    @Inject
    public ActiveGameCache activeGameCache;
    @Inject
    public ActiveGameService activeGameService;

    /* __________ Params __________ */
    @Param("resource")
    Resources resource;
    @Param("maxAmount")
    Integer maxAmount;
    @Param("parent")
    DiscardComponent parent;


    /* __________ Vars __________ */
    private final IntegerProperty count = new SimpleIntegerProperty(0);


    /* __________ Constructor __________ */
    /**
     * Constructs a new DiscardResourceComponent.
     */
    @Inject
    public DiscardResourceComponent() {
    }

    /* __________ Methods __________ */
    /**
     * Renders the component, setting up the resource image, count label, and button actions.
     */
    @OnRender
    public void render() {
        resourceImage.setImage(Resources.textureFor(resource));

        resourceCountLabel.textProperty().bind(count.asString());

        addButton.setOnAction(event -> {
            if (count.get() < maxAmount && parent.getCurrentDiscardedCount() < parent.getResourcesToDiscardCount()) {
                count.set(count.get() + 1);
                parent.updateDiscardButtonState();
            }
        });

        subtractButton.setOnAction(event -> {
            if (count.get() > 0) {
                count.set(count.get() - 1);
                parent.updateDiscardButtonState();
            }
        });

        updateButtonsVisibility();
    }

    /**
     * Updates the visibility of the add and subtract buttons based on the current count and limits.
     */
    public void updateButtonsVisibility() {
        subtractButton.setDisable(!(count.get() > 0));
        addButton.setDisable(!(count.get() < maxAmount && parent.getCurrentDiscardedCount() < parent.getResourcesToDiscardCount()));
    }

    /**
     * Returns the current count of the resource to be discarded.
     *
     * @return The current count.
     */
    public int getCount() {
        return count.get();
    }

    /**
     * Sets the count of the resource to be discarded.
     *
     * @param value The new count value.
     */
    public void setCount(int value) {
        count.set(value);
    }

    /**
     * Returns the resource type of this component.
     *
     * @return The resource type.
     */
    public Resources getResource() {
        return resource;
    }
}
