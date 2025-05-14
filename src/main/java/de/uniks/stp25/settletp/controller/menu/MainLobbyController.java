package de.uniks.stp25.settletp.controller.menu;

import de.uniks.stp25.settletp.controller.SimpleController;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javax.inject.Inject;
import org.fulib.fx.annotation.controller.Controller;
import org.fulib.fx.annotation.controller.SubComponent;
import org.fulib.fx.annotation.controller.Title;
import org.fulib.fx.annotation.event.OnDestroy;
import org.fulib.fx.annotation.event.OnInit;
import org.fulib.fx.annotation.event.OnRender;

@Title("SettleTP - Main Lobby")
@Controller
public class MainLobbyController extends SimpleController {

    public StackPane overlayPane;
    public Label welcomeLabel;
    public Button toggleSoundButton;
    public VBox playersContainer;
    public VBox gamesContainer;
    public Button createGameButton;
    public Button logoutButton;
    public Button burgerMenuButton;

    @Inject
    @SubComponent
    public BurgerMenuComponent burgerMenuComponent;

    @Inject
    @SubComponent
    public CreateGameComponent createGameComponent;

    @Inject
    public MainLobbyController() {
    }

    @OnInit
    public void initController() {
        super.init();
    }


    @OnRender
    public void prepareBurgerMenu() {
        burgerMenuComponent.prepare(overlayPane, burgerMenuButton);
    }

    /**
     * Bereitet das CreateGame-Overlay vor, indem es in den Overlay-Pane eingebunden wird und initial versteckt.
     */
    @OnRender
    public void prepareCreateGame() {
        createGameComponent.prepare(overlayPane);
    }

    @FXML
    public void createGameButtonClicked() {
        // Öffne das CreateGame-Overlay
        createGameComponent.open();
    }

    @OnDestroy
    public void destroyController() {
        super.dispose();
    }
}
