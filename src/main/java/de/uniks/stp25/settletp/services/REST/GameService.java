package de.uniks.stp25.settletp.services.REST;

import de.uniks.stp25.settletp.model.Game;
import de.uniks.stp25.settletp.model.dto.CreateGameDto;
import de.uniks.stp25.settletp.model.dto.UpdateGameDto;
import de.uniks.stp25.settletp.network.repositories.GamesRepository;
import io.reactivex.rxjava3.core.Observable;
import java.util.List;
import javax.inject.Inject;

/**
 * The GameService class is responsible for handling game-related operations. It interacts with the
 * GamesRepository to perform CRUD operations on games.
 */
public class GameService {

    @Inject
    GamesRepository gamesRepository;


    @Inject
    public GameService() {
    }

    public Observable<List<Game>> getGames() {
        return gamesRepository.getGames();
    }

    /**
     * Creates a new game with the specified name and password.
     *
     * @param gameName     The name of the game to be created.
     * @param gamePassword The password of the game to be created.
     * @return An Observable emitting the created Game object.
     */
    public Observable<Game> createGame(String gameName, String gamePassword) {
        return this.gamesRepository.createGame(new CreateGameDto(gameName, gamePassword));
    }

    /**
     * Retrieves a game by its ID.
     *
     * @param gameId The ID of the game to be retrieved.
     * @return An Observable emitting the Game object with the specified ID.
     */
    public Observable<Game> getGameById(String gameId) {
        return this.gamesRepository.getGameById(gameId);
    }

    /**
     * Updates an existing game with the specified ID.
     *
     * @param gameID       The ID of the game to be updated.
     * @param name         The new name of the game.
     * @param owner        The new owner of the game.
     * @param gamePassword The new password of the game.
     * @return An Observable emitting the updated Game object.
     */
    public Observable<Game> updateGame(String gameID, String name, String owner,
        String gamePassword, Boolean started) {
        return this.gamesRepository.updateGame(gameID,
            new UpdateGameDto(name, owner, gamePassword, started));
    }

    /**
     * Deletes a game with the specified ID.
     *
     * @param gameId The ID of the game to be deleted.
     * @return An Observable emitting the deleted Game object.
     */
    public Observable<Game> deleteGame(String gameId) {
        return this.gamesRepository.deleteGame(gameId);
    }

    /**
     * Updates the starting flag of a game with the specified ID.
     *
     * @param gameId  The ID of the game to be updated.
     * @param started The new starting flag value.
     * @return An Observable emitting the updated Game object.
     */
    public Observable<Game> updateStartingFlag(String gameId, boolean started) {
        return this.updateGame(gameId, null, null, null, started);
    }
}
