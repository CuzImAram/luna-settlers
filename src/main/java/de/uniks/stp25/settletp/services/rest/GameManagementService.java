package de.uniks.stp25.settletp.services.rest;

import de.uniks.stp25.settletp.model.Game;
import de.uniks.stp25.settletp.model.Member;
import de.uniks.stp25.settletp.model.token.TokenProvider;
import io.reactivex.rxjava3.core.Observable;
import java.util.List;
import javax.inject.Inject;

/**
 * Service that encapsulates the logic for a player leaving a game.
 * <p>
 * The rules are identical to the legacy implementation inside
 * {@code GameLobbyController#handleLeaveButton}:
 * <ol>
 *     <li>If the current player <b>is not</b> the host, the player simply leaves via
 *         {@link GameMembersService#deleteGameMember(String, String)}.</li>
 *     <li>If the current player <b>is</b> the host and is the <i>only</i> remaining player,
 *         the complete game is deleted via {@link GameService#deleteGame(String)}.</li>
 *     <li>If the current player <b>is</b> the host but other members are still present, host
 *         ownership is transferred to the next member (first one found that is not the current
 *         user) using {@link GameService#updateGame(String, String, String, String, Boolean)}, then the
 *         host leaves the game (delete member).</li>
 * </ol>
 * The method returns an {@link Observable} that finishes once the required REST calls completed.
 * The emitted object is whatever the final REST request returns (either a {@code Game} or a
 * {@code Member}).
 */
public class GameManagementService {

    @Inject
    GameService gameService;
    @Inject
    GameMembersService gameMembersService;
    @Inject
    TokenProvider tokenProvider;

    @Inject
    public GameManagementService() {
        // default constructor for DI
    }

    /**
     * Executes the &quot;leave game&quot; logic for the current user.
     *
     * @param game         The current game.
     * @param currentUsers Members currently known to be in the lobby (incl. current user).
     * @return Observable that completes when the server-side operations are finished.
     */
    public Observable<?> leaveGame(Game game, List<Member> currentUsers) {
        final String gameId = game._id();
        final String currentUserId = tokenProvider.getCurrentUser()._id();

        // Host or regular player?
        boolean isHost = currentUserId.equals(game.owner());

        if (!isHost) {
            // simple case – player leaves the game
            return gameMembersService.deleteGameMember(gameId, currentUserId);
        }

        // Host path
        if (currentUsers.size() <= 1) {
            // Host is alone -> delete the game entirely
            return gameService.deleteGame(gameId);
        }

        // Host hand-over required. Determine successor (first non-host member).
        String newOwnerId = currentUsers.stream()
            .map(Member::userId)
            .filter(id -> !id.equals(currentUserId))
            .findFirst()
            .orElseThrow(() -> new IllegalStateException("No other members to hand over host."));

        // First update game owner, then remove host from a member list
        return gameService.updateGame(gameId, null, newOwnerId, null, game.started())
            .flatMap(updated -> gameMembersService.deleteGameMember(gameId, currentUserId));
    }

    /**
     * Leaves every game the current user is part of (owner or simple member).
     * <p>
     * Workflow per game:
     * <ol>
     *     <li>Fetch a current member list.</li>
     *     <li>If the current user is not part of the game the game is skipped.</li>
     *     <li>Otherwise apply {@link #leaveGame(Game, List)}.</li>
     * </ol>
     * All REST calls are executed sequentially. The resulting Observable completes after all
     * games have been processed and emits the individual results of every leave-operation in the
     * order they were executed.
     *
     * @return Observable emitting the result of each underlying REST call.
     */
    public Observable<?> leaveAllCurrentUserGames() {
        String currentUserId = tokenProvider.getCurrentUser()._id();

        return gameService.getGames()
            .flatMapIterable(games -> games) // iterate over all games
            .filter(game -> !game.started()) // skip games that have already started
            .concatMap(game ->
                // for each game fetch its members
                gameMembersService.getGameMembers(game._id())
                    .flatMap(members -> {
                        boolean isParticipant = members.stream()
                            .anyMatch(m -> m.userId().equals(currentUserId))
                            || game.owner().equals(currentUserId);

                        if (!isParticipant) {
                            // skip games where the user is not involved
                            return Observable.empty();
                        }
                        return leaveGame(game, members);
                    })
            );
    }
}

