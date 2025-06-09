package de.uniks.stp25.settletp.controller.ingame.components;

import de.uniks.stp25.settletp.App;
import de.uniks.stp25.settletp.controller.ingame.InGameController;
import de.uniks.stp25.settletp.controller.menu.components.BurgerMenuComponent;
import de.uniks.stp25.settletp.model.token.TokenProvider;
import de.uniks.stp25.settletp.util.AppLogger;
import de.uniks.stp25.settletp.util.AvatarCache;
import java.util.Map;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javax.inject.Inject;
import javax.inject.Provider;
import org.fulib.fx.annotation.controller.Component;
import org.fulib.fx.annotation.event.OnRender;
import org.fulib.fx.annotation.param.Param;

@Component(view = "HudComponent.fxml")
public class HudComponent extends HBox {

    public static final AppLogger log = AppLogger.of(HudComponent.class);

    @FXML
    public HBox hudBarBox;
    @FXML
    public Button chatButton;
    @FXML
    public ImageView chatIcon;
    @FXML
    public CheckBox toggleSoundButton;
    @FXML
    public ImageView profileImage;
    @FXML
    public Label username;
    @FXML
    public Label resourceFoodLabel;
    @FXML
    public Label resourceBiofiberLabel;
    @FXML
    public Label resourceCarbonfiberLabel;
    @FXML
    public Label resourceAlloysLabel;
    @FXML
    public Label resourceHeliumLabel;
    @FXML
    public Label structureHyperlaneLabel;
    @FXML
    public Label structureOutpostLabel;
    @FXML
    public Label structureStarbaseLabel;
    @FXML
    public Button burgerMenuButton;

    @Inject
    public Provider<BurgerMenuComponent> burgerMenuComponentProvider;
    @Inject
    public TokenProvider tokenProvider;
    @Inject
    App app;

    @Param("parentOverlay")
    public StackPane parentStackPane;
    @Param("parent")
    public VBox parentVBox;

    @Inject
    HudComponent() {
    }

    @OnRender
    public void render() {
        parentVBox.getChildren().addFirst(this);
    }

    @OnRender(1)
    public void renderBurgerMenu() {
        BurgerMenuComponent burgerMenuComponent = burgerMenuComponentProvider.get();
        app.initAndRender(burgerMenuComponent, Map.of(
            "parent", parentStackPane,
            "button", burgerMenuButton
        ));
        burgerMenuComponent.prepare();
    }

    @OnRender(1)
    public void renderAvatarAndNameHud() {
        if (tokenProvider.getCurrentUser() != null
            && tokenProvider.getCurrentUser().avatar() != null) {
            profileImage.setImage(AvatarCache.get(
                tokenProvider.getCurrentUser().avatar(),
                64,
                64));
        }
        username.setText(
            tokenProvider.getCurrentUser() != null ? tokenProvider.getCurrentUser().name()
                : "Guest");
    }

    @OnRender(2)
    public void renderSoundToggle() {
        toggleSoundButton.setSelected(tokenProvider.isMuted());
        toggleSoundButton.setOnAction(this::handleSoundButton);
    }

    private void handleSoundButton(ActionEvent event) {
        boolean muted = toggleSoundButton.isSelected();
        tokenProvider.setMuted(muted);
        log.info("Sound toggled: {}", muted ? "Muted" : "Unmuted");
    }

}
