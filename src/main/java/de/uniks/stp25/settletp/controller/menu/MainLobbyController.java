package de.uniks.stp25.settletp.controller.menu;

import de.uniks.stp25.settletp.controller.SimpleController;
import javafx.animation.TranslateTransition;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.geometry.Point2D;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.util.Duration;
import javax.inject.Inject;
import org.fulib.fx.annotation.controller.Controller;
import org.fulib.fx.annotation.controller.SubComponent;
import org.fulib.fx.annotation.event.OnRender;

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


    private boolean menuVisible = false;

    @Inject
    @SubComponent
    public BurgerMenuComponent burgerMenuComponent;

    @Inject
    public MainLobbyController() {

    }

    @OnRender
    public void burgerMenuButton() {
        // Initial: außerhalb sichtbar platzieren (rechts)
        // Initial: außerhalb sichtbar platzieren (rechts)
        burgerMenuComponent.setTranslateX(
            burgerMenuComponent.prefWidth(-1));  // oder feste Breite, z.B. 150
        overlayPane.getChildren().add(burgerMenuComponent);
        this.burgerMenuButton.setOnAction(this::handleBurgerMenuButton);
    }

    private void handleBurgerMenuButton(ActionEvent actionEvent) {
        toggleMenu();
    }

    @FXML
    private void toggleMenu() {
        if (menuVisible) {
            // Menü ausblenden (nach rechts raus)
            TranslateTransition slideOut = new TranslateTransition(Duration.millis(200),
                burgerMenuComponent);
            slideOut.setToX(burgerMenuComponent.getPrefWidth());
            slideOut.setOnFinished(e -> {
                burgerMenuComponent.setVisible(false);
                burgerMenuComponent.setManaged(false);
            });
            slideOut.play();
        } else {
            // ➔ Berechne die Position des Buttons relativ zum Overlay (z.B. StackPane)
            Point2D buttonPosInScene = burgerMenuButton.localToScene(0,
                burgerMenuButton.getHeight());
            Point2D buttonPosInOverlay = overlayPane.sceneToLocal(buttonPosInScene);

            // ➔ Setze das Menü unterhalb des Buttons
            burgerMenuComponent.setLayoutX(buttonPosInOverlay.getX());
            burgerMenuComponent.setTranslateY(buttonPosInOverlay.getY());
            burgerMenuComponent.setVisible(true);
            burgerMenuComponent.setManaged(true);

            // FIX: Starte TranslateX mit Breite des Menüs, NICHT mit Breite des Buttons
            double menuWidth = burgerMenuComponent.prefWidth(-1);
            if (menuWidth <= 0) {
                menuWidth = 150;  // fallback falls prefWidth nicht gesetzt
            }
            burgerMenuComponent.setTranslateX(menuWidth);

            // Menü einblenden (von rechts rein)
            TranslateTransition slideIn = new TranslateTransition(Duration.millis(200),
                burgerMenuComponent);
            slideIn.setToX(0);
            slideIn.play();
        }
        menuVisible = !menuVisible;
    }
}
