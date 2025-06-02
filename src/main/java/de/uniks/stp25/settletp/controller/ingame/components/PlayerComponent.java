package de.uniks.stp25.settletp.controller.ingame.components;

import de.uniks.stp25.settletp.model.User;
import org.fulib.fx.annotation.controller.Component;
import org.fulib.fx.annotation.param.Param;

@Component(view = "PlayerComponent.fxml")
public class PlayerComponent {


  @Param("player")
  User user;

}
