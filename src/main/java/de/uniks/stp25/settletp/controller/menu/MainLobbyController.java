package de.uniks.stp25.settletp.controller.menu;

import de.uniks.stp25.settletp.controller.SimpleController;
import de.uniks.stp25.settletp.model.User;
import de.uniks.stp25.settletp.network.websocket.WebSocketClient;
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
    WebSocketClient webSocketClient;

    @Inject
    public MainLobbyController() {
    }

    @OnInit
    public void initController() {
        super.init();
        /*
        disposables.add(
                webSocketClient.listen("users.*.*", User.class)
                        .observeOn(fx_Scheduler)
                        .subscribe(event -> {
                            User user = event.data;
                            reload(user);
                        }, throwable -> {
                        })
        );*/
    }

    private void reload(User user) {
        System.out.println("Mongo"+user.name());
    }

    @OnRender
    public void prepareBurgerMenu() {
        burgerMenuComponent.prepare(overlayPane, burgerMenuButton);
    }

    @FXML
    public void createGameButtonClicked(){
        app.show("/login/mainLobby/gameLobby");
    }
    
    @OnDestroy
    public void destroyController() {
        super.dispose();
    }
}
