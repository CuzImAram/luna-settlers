package de.uniks.stp25.settletp.controller.ingame;

import de.uniks.stp25.settletp.controller.SimpleController;
import de.uniks.stp25.settletp.model.Game;
import de.uniks.stp25.settletp.model.Member;
import de.uniks.stp25.settletp.model.User;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.ListView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javax.inject.Inject;
import org.fulib.fx.annotation.controller.Controller;
import org.fulib.fx.annotation.controller.Title;
import org.fulib.fx.annotation.event.OnRender;
import org.fulib.fx.annotation.param.Param;

/**
 * Controller for the in-game view displayed after the game starts.
 */
@Controller
@Title("SettleTP - In Game")
public class InGameController extends SimpleController {

  @FXML
  public Button chatButton;
  @FXML
  public HBox gameOverlayBox;
  @FXML
  public VBox mapBox;
  @FXML
  public VBox eventLogBox;
  @FXML
  public ListView<User> playersList;

  ObservableList<User> players;

  @Param("game")
  Game game;

  @Inject
  public InGameController() {}

  @OnRender(1)
  public void renderPlayerList() {

  }
}