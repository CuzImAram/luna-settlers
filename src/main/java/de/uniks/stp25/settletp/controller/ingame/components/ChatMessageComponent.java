package de.uniks.stp25.settletp.controller.ingame.components;

import de.uniks.stp25.settletp.model.Game;
import de.uniks.stp25.settletp.model.Message;
import de.uniks.stp25.settletp.model.User;
import de.uniks.stp25.settletp.model.token.TokenProvider;
import de.uniks.stp25.settletp.services.rest.GameMembersService;
import de.uniks.stp25.settletp.services.rest.UserService;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import javafx.fxml.FXML;
import javafx.scene.Parent;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.scene.text.Text;
import javax.inject.Inject;
import org.fulib.fx.FulibFxApp;
import org.fulib.fx.annotation.controller.Component;
import org.fulib.fx.annotation.event.OnDestroy;
import org.fulib.fx.annotation.event.OnRender;
import org.fulib.fx.annotation.param.Param;
import org.fulib.fx.controller.Subscriber;

@Component(view = "ChatMessage.fxml")
public class ChatMessageComponent extends HBox {

  @FXML
  private Region spacer;
  @FXML
  private VBox messageBox;
  @FXML
  private Label senderLabel;
  @FXML
  private Text messageText;
  @FXML
  private Label timeLabel;

  @Inject
  public Subscriber subscriber;

  @Inject
  public TokenProvider tokenProvider;
  @Inject
  public UserService userService;
  @Inject
  public GameMembersService gameMembersService;
  @Param("item")
  public Message message;
  @Param("game")
  public Game game;

  private String color;
  private User user;

  @Inject
  public ChatMessageComponent() {
  }

  @OnRender
  public void renderMessage() {
    // Resolve sender name via user cache (fallback to ID)
    String senderId = message.sender();
    subscriber.subscribe(
        userService.getUserById(senderId).observeOn(FulibFxApp.FX_SCHEDULER).subscribe(user -> {
          this.user = user;
          this.update_Style();
        }));
    // resolve game member color
    subscriber.subscribe(
        gameMembersService.getGameMemberById(this.game._id(), senderId)
            .observeOn(FulibFxApp.FX_SCHEDULER)
            .subscribe(member -> {
              this.color = member.color();
              this.update_Style();
            }));

    // Format creation time to HH:mm:ss
    String createdAt = message.createdAt();
    String formattedTime;
    try {
      Instant instant = Instant.parse(createdAt);
      formattedTime = DateTimeFormatter.ofPattern("HH:mm:ss").withZone(ZoneId.systemDefault())
          .format(instant);
    } catch (DateTimeParseException e) {
      formattedTime = createdAt;
    }
    timeLabel.setText(formattedTime);
    getChildren().clear();
    // Bind widths relative to chat container (parent region)
    if (getParent() instanceof Region) {
      bindToParent();
    } else {
      parentProperty().addListener((obs, oldP, newP) -> {
        if (newP instanceof Region) {
          bindToParent();
        }
      });
    }
    String ownUserId = tokenProvider.getCurrentUser()._id();
    if (ownUserId.equals(message.sender())) {
      getChildren().addAll(spacer, messageBox);
    } else {
      getChildren().addAll(messageBox, spacer);
    }

  }

  @OnDestroy
  public void onDestroy() {
    subscriber.dispose();
  }

  /**
   * Bind this component's width and its message box relative to the parent container width.
   */
  private void bindToParent() {
    Parent p = getParent();
    if (!(p instanceof Region container)) {
      return;
    }
    // ChatMessageComponent width = container width
    this.prefWidthProperty().unbind();
    this.prefWidthProperty().bind(container.widthProperty());
    // Message box ~70% of ChatMessageComponent width
    messageBox.prefWidthProperty().unbind();
    messageBox.prefWidthProperty().bind(this.prefWidthProperty().multiply(0.7));
    messageBox.maxWidthProperty().unbind();
    messageBox.maxWidthProperty().bind(messageBox.prefWidthProperty());
    // Wrap text within the message box (accounting for padding)
    messageText.wrappingWidthProperty().unbind();
    messageText.wrappingWidthProperty().bind(messageBox.prefWidthProperty().subtract(20));
  }

  private void update_Style() {
    System.out.println(color + " " + user.name() + " " + game.name());
    senderLabel.setText(user.name());
    if (color != null && !color.equals("null")) {
      senderLabel.setStyle("-fx-text-fill: " + color + ";");
    }
    senderLabel.setStyle("-fx-text-fill: white;");
    messageText.setText(message.body());
  }

}