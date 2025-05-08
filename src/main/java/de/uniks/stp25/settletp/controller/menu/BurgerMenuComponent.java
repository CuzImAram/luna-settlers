package de.uniks.stp25.settletp.controller.menu;

import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;
import javax.inject.Inject;
import org.fulib.fx.annotation.controller.Component;
import org.fulib.fx.annotation.event.OnDestroy;
import org.fulib.fx.annotation.event.OnInit;
import org.fulib.fx.annotation.event.OnRender;

@Component(view = "BurgerMenu.fxml")
public class BurgerMenuComponent extends VBox {

    @FXML
    public VBox entryListBox;
    @FXML
    public Button friendListButton;
    @FXML
    public Button changeIconButton;
    @FXML
    public Label statusLabel;

    @Inject
    public BurgerMenuComponent() {
    }


    @OnInit
    public void init() {
        System.out.println("BurgerMenuComponent initialized");
    }

    @OnRender
    public void render() {
        System.out.println("BurgerMenuComponent:" + friendListButton.isVisible());
    }

    @OnDestroy
    public void destroy() {

    }

    public void initBurgerMenu(VBox box) {
        
    }

}
