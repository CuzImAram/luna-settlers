package de.uniks.stp25.settletp.controller.menu;

import org.fulib.fx.annotation.controller.Controller;
import org.fulib.fx.annotation.controller.Title;
import org.fulib.fx.annotation.event.OnDestroy;
import org.fulib.fx.annotation.event.OnInit;
import org.fulib.fx.annotation.event.OnRender;

@Title("Edit-Menu")
@Controller
public class EditMenuController {

    @OnInit
    public void init() {

    }
    @OnRender
    public void render() {
        // This method is called when the controller is rendered.
        // You can add any logic here that needs to be executed when the view is displayed.
    }
    @OnDestroy
    public void destroy() {
        // This method is called when the controller is destroyed.
        // You can add any cleanup logic here if needed.
    }
}
