package de.uniks.stp25.settletp.services;

import de.uniks.stp25.settletp.model.Game;
import de.uniks.stp25.settletp.model.Member;
import de.uniks.stp25.settletp.model.dto.UpdateMemberDto;
import de.uniks.stp25.settletp.model.token.TokenProvider;
import de.uniks.stp25.settletp.services.rest.GameMembersService;
import de.uniks.stp25.settletp.util.AppLogger;
import javafx.collections.ObservableList;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javax.inject.Inject;
import org.fulib.fx.FulibFxApp;
import org.fulib.fx.controller.Subscriber;

public class ReadyStateService {

    public static final AppLogger log = AppLogger.of(ReadyStateService.class);
    // Regular expression pattern for valid CSS hex color code
    private static final String HEX_COLOR_REGEX = "^#([0-9a-fA-F]{6})$";
    public final Subscriber disposables = new Subscriber();
    @Inject
    public TokenProvider tokenProvider;
    @Inject
    public GameMembersService gameMembersService;
    @Inject
    public Subscriber subscriber;
    // set color to string null, so server doesn't set color to #0000FF
    public String color = "null";
    private Game game;
    private Member ownMember;
    private GameCache gameCache;
    private Label readyErrorLabel;
    public Button readyButton;
    private ObservableList<Member> playerList;
    // Track the current ready state internally
    private boolean currentReadyState = false;


    @Inject // for dagger
    public ReadyStateService() {
    }

    /**
     * Set color of own user and call update
     *
     * @param color as CSS hex-color-string like "#DEAD07"
     */
    public void setColor(String color) {
        // handle server null value
        if (color != null && color.equals("null")) {
            this.color = "null";
            // check if valid CSS hex color string
        } else if (color != null && color.matches(HEX_COLOR_REGEX)) {
            this.color = color;
            // if null else just set to null
        } else if (color == null) {
            this.color = "null";
        }
        // else ignore value and just update screen
        update_user_color();

        // For hosts, ensure their ready status is properly reflected when they select a color
        if (game.owner().equals(tokenProvider.getCurrentUser()._id()) && this.color != null
            && !this.color.equals("null")) {
            // Host should be ready when they have a valid color
            updateHostReadyStatus();
        }
    }

    /**
     * send color update to server
     */
    public void update_user_color() {
        if (ownMember != null) {
            // get ready-state of ownMember
            boolean isReady = ownMember.ready();

            if (this.color != null && !this.color.equals("null")) {
                // rest call to update player color
                UpdateMemberDto update = new UpdateMemberDto(isReady, this.color, null);
                disposables.subscribe(
                    gameMembersService.updateGameMember(ownMember.gameId(), ownMember.userId(),
                        update).observeOn(FulibFxApp.FX_SCHEDULER).subscribe(m -> {/* noop */},
                        err -> log.error("GameLobby", "Error updating member color", err)));
            }
        }
    }

    public void toggleReady(boolean newReady, boolean suppressColorError) {
        // Check if current user is host - host should never be toggled to unready
        boolean isCurrentHost = tokenProvider.getCurrentUser()._id()
            .equals(gameCache.get().owner());

        if (isCurrentHost && !newReady) {
            // Host should never be set to unready, ignore this call
            return;
        }

        if (this.color != null && !this.color.equals("null")) {
            // Update internal state
            this.currentReadyState = newReady;

            subscriber.subscribe(
                gameMembersService.updateGameMember(gameCache.get()._id(), ownMember.userId(),
                        new UpdateMemberDto(newReady, this.color, null))
                    .observeOn(FulibFxApp.FX_SCHEDULER).subscribe(this::accept));
        }
        // Optimistically update the UI based on the toggled state (only for non-host)
        if (!isCurrentHost) {
            updateReadyStyle(newReady, suppressColorError);
        }
    }

    /**
     * Toggles the ready state based on the current internal state.
     */
    public void toggleReady() {
        // Check if current user is host - host should never be toggled to unready
        boolean isCurrentHost = tokenProvider.getCurrentUser()._id()
            .equals(gameCache.get().owner());

        if (isCurrentHost) {
            // Host should never toggle ready state
            return;
        }

        // Toggle based on current internal state
        boolean newReady = !this.currentReadyState;
        toggleReady(newReady, false);
    }

    /**
     * Updates the text color based on ready status.
     *
     * @param ready              The ready state
     * @param suppressColorError Whether to suppress showing the color error message
     */
    public void updateReadyStyle(boolean ready, boolean suppressColorError) {
        // Check if current user is host - host is always ready and should never show color errors
        boolean isCurrentHost = tokenProvider.getCurrentUser()._id()
            .equals(gameCache.get().owner());

        if (isCurrentHost) {
            // Host is always ready, never show error messages
            if (readyErrorLabel != null) {
                readyErrorLabel.setVisible(false);
            }
            return; // Exit early for host - no need to update ready button style
        }

        // For non-host players, check color requirements
        boolean readyColor = true;
        if (this.color == null || this.color.equals("null")) {
            ready = false;
            readyColor = false;
            // Only show the color error message if not suppressed
            if (readyErrorLabel != null && !suppressColorError) {
                this.readyErrorLabel.setVisible(true);
                this.readyErrorLabel.setText("You need to choose a color!");
            } else if (readyErrorLabel != null) {
                this.readyErrorLabel.setVisible(false);
            }
        } else {
            if (readyErrorLabel != null) {
                this.readyErrorLabel.setVisible(false);
            }
        }

        // Update text and color immediately (only for non-host)
        if (readyButton != null) {
            readyButton.setText(ready ? "Unready" : "Ready");
            if (!readyColor) {
                readyButton.setStyle("-fx-text-fill: lightgray;");
                readyButton.setOpacity(0.5);
            } else if (ready) {
                readyButton.setStyle("-fx-text-fill: green;");
                readyButton.setOpacity(1);
            } else {
                readyButton.setStyle("-fx-text-fill: #E94C4C");
                readyButton.setOpacity(1);
            }
        }
    }

    /**
     * Updates the host's ready status to the server when they select a color.
     */
    private void updateHostReadyStatus() {
        if (ownMember != null && this.color != null && !this.color.equals("null")) {
            subscriber.subscribe(
                gameMembersService.updateGameMember(ownMember.gameId(), ownMember.userId(),
                        new UpdateMemberDto(true, this.color, null)).observeOn(FulibFxApp.FX_SCHEDULER)
                    .subscribe(this::accept,
                        err -> log.error("GameLobby", "Error updating host ready status", err)));
        }
    }

    private void accept(Member m) {
        // Update the local playerList so the UI reflects the change
        if (playerList != null) {
            for (int i = 0; i < playerList.size(); i++) {
                if (playerList.get(i).userId().equals(m.userId())) {
                    playerList.set(i, m);
                    break;
                }
            }
        }
        // Update ownMember reference
        this.ownMember = m;

        // Update internal ready state tracking
        this.currentReadyState = m.ready();

        // Update the UI to reflect the actual server state
        updateReadyStyle(m.ready(), false);
    }

    public void init(Game game, Member ownMember, GameCache gameCache,
        ObservableList<Member> playerList, Label readyErrorLabel, Button readyButton) {
        this.game = game;
        this.gameCache = gameCache;
        this.readyErrorLabel = readyErrorLabel;
        this.ownMember = ownMember;
        this.playerList = playerList;
        this.readyButton = readyButton;

        // Initialize internal ready state based on current member state
        if (ownMember != null) {
            this.currentReadyState = ownMember.ready();
        }
    }

    public void dispose() {
        disposables.dispose();
        subscriber.dispose();
        this.game = null;
        this.gameCache = null;
        this.playerList = null;
        this.readyErrorLabel = null;
        this.readyButton = null;
        this.ownMember = null;
    }

}
