package de.uniks.stp25.settletp.controller.menu;

import javafx.animation.TranslateTransition;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.geometry.Point2D;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.util.Duration;
import javax.inject.Inject;
import org.fulib.fx.annotation.controller.Component;

@Component(view = "BurgerMenu.fxml")
public class BurgerMenuComponent extends VBox {

    private boolean menuVisible = false;

    @FXML
    public VBox entryListBox;
    @FXML
    public Button friendListButton;
    @FXML
    public Button changeIconButton;
    @FXML
    public Label statusLabel;

    // click blocker is used to register a click next to the burger menu
    public Region clickBlocker = new Region();

    @Inject
    public BurgerMenuComponent() {
    }


    /**
     * Prepares the burger menu component. This method is called in the parent controller
     *
     * @param pane   the basic pane of the parent controller
     * @param button the button that opens the menu
     */
    public void prepare(StackPane pane, Button button) {
        createClickBlocker(pane);
        setTranslateX(
            prefWidth(-1));
        pane.getChildren().add(this);
        button.setOnAction(this::handleBurgerMenuButton);
    }

    /**
     * Closes the menu and sets the visibility to false.
     */
    private void closeMenu() {
        // disable click blocker to prevent blocking the menu
        clickBlocker.setDisable(true);

        // translate animation (outside slide)
        TranslateTransition slideOut = new TranslateTransition(Duration.millis(200),
            this);
        slideOut.setToX(this.getPrefWidth());
        slideOut.setOnFinished(e -> {
            this.setVisible(false);
            this.setManaged(false);
        });
        slideOut.play();

        this.menuVisible = false;
    }

    /**
     * Opens the menu and sets the position of the menu to the button.
     */
    private void openMenu() {
        // activate click blocker to register clicks outside the menu
        clickBlocker.setDisable(false);

        // calculate position of the menu
        Point2D buttonPosInScene = this.localToScene(0,
            this.getHeight());
        Point2D buttonPosInOverlay = this.sceneToLocal(buttonPosInScene);

        // set the menu position down to the button
        this.setLayoutX(buttonPosInOverlay.getX());
        this.setTranslateY(buttonPosInOverlay.getY());
        this.setVisible(true);
        this.setManaged(true);

        // calculate width of the menu
        double menuWidth = this.prefWidth(-1);
        if (menuWidth <= 0) {
            menuWidth = 150;  // fallback falls prefWidth nicht gesetzt
        }
        this.setTranslateX(menuWidth);

        // menu slide in animation
        TranslateTransition slideIn = new TranslateTransition(Duration.millis(200),
            this);
        slideIn.setToX(0);
        slideIn.play();

        this.menuVisible = true;
    }

    /**
     * Creates a click blocker for the given pane. This is a region that will block
     *
     * @param pane pane of the parent controller
     */
    public void createClickBlocker(StackPane pane) {
        pane.getChildren().add(this.clickBlocker);
        this.clickBlocker.setOnMouseClicked(this::handleClickBlocker);
        this.clickBlocker.setDisable(true);
    }

    private void handleClickBlocker(MouseEvent mouseEvent) {
        closeMenu();
    }

    private void handleBurgerMenuButton(ActionEvent actionEvent) {
        if (menuVisible) {
            closeMenu();
        } else {
            openMenu();
        }
    }

}
