package de.uniks.stp25.settletp.controller.ingame;

import de.uniks.stp25.settletp.controller.SimpleController;
import javax.inject.Inject;
import org.fulib.fx.annotation.controller.Controller;
import org.fulib.fx.annotation.controller.Title;

/**
 * Controller for the in-game view displayed after the game starts.
 */
@Controller
@Title("SettleTP - In Game")
public class InGameController extends SimpleController {


    @Inject
    public InGameController() {
    }
}