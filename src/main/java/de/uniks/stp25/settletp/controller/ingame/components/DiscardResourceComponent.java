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
    @Inject
    public DiscardResourceComponent() {
    }

    /* __________ Methods __________ */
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

    public void updateButtonsVisibility() {
        subtractButton.setDisable(!(count.get() > 0));
        addButton.setDisable(!(count.get() < maxAmount && parent.getCurrentDiscardedCount() < parent.getResourcesToDiscardCount()));
    }

    public int getCount() {
        return count.get();
    }

    public void setCount(int value) {
        count.set(value);
    }

    public Resources getResource() {
        return resource;
    }
}
