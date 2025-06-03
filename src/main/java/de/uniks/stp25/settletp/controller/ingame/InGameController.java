package de.uniks.stp25.settletp.controller.ingame;

import static de.uniks.stp25.settletp.util.ControllerUtil.configureListView;

import de.uniks.stp25.settletp.App;
import de.uniks.stp25.settletp.controller.SimpleController;
import de.uniks.stp25.settletp.controller.ingame.components.PlayerComponent;
import de.uniks.stp25.settletp.model.Game;
import de.uniks.stp25.settletp.model.User;
import java.util.Map;

import de.uniks.stp25.settletp.model.cache.ActiveGameCache;
import de.uniks.stp25.settletp.services.ActiveGameService;
import de.uniks.stp25.settletp.services.annotation.OnEvent;
import javafx.collections.FXCollections;
import javafx.collections.ObservableSet;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.ListView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javax.inject.Inject;
import org.fulib.fx.annotation.controller.Controller;
import org.fulib.fx.annotation.controller.Title;
import org.fulib.fx.annotation.event.OnInit;
import org.fulib.fx.annotation.event.OnRender;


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
  @FXML
  public HBox hudBarBox;


  Game game;

  ObservableSet<User> players = FXCollections.observableSet();

  @Inject
  App app;
  @Inject
  ActiveGameService activeGameService;
  @Inject
  ActiveGameCache activeGameCache;
  @Inject
  public InGameController() {}

  @OnInit
  public void init() {
    app.stage().setMaximized(true);
    app.stage().setFullScreen(true);
    activeGameCache.setGameIDandInit(this.game._id());
    activeGameService.addDispatcher(this);
    // TODO: Add players to set
  }

  @OnRender(1)
  public void renderPlayerList() {
    configureListView(app, playersList, players, user -> app.initAndRender(new PlayerComponent(), Map.of("user", user)));
  }

  @OnEvent("init")
  private void handleFoundingRoll() {
    System.out.println("Founding roll event received");
  }

  private void rollDice(){}
  private void buildRoad(){}
  private void buildSettlement(){}
  private void buildCity(){}
}