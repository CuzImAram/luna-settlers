package de.uniks.stp25.settletp.services.REST;

import de.uniks.stp25.settletp.model.Game;
import de.uniks.stp25.settletp.model.dto.CreateGameDto;
import de.uniks.stp25.settletp.model.dto.UpdateGameDto;
import de.uniks.stp25.settletp.network.repositories.GamesRepository;
import io.reactivex.rxjava3.core.Observable;

import javax.inject.Inject;

public class GameService {

    private GamesRepository gamesRepository;

    @Inject
    public GameService(GamesRepository gamesRepository) {
        this.gamesRepository = gamesRepository;
    }

    public Observable<Game> createGame(String gameName, String gamePassword) {
        return this.gamesRepository.createGame(new CreateGameDto(gameName,gamePassword));
    }
    public Observable<Game> getGameById(String gameId) {
        return this.gamesRepository.getGameById(gameId);
    }
    public Observable<Game> updateGame(String gameID, String name, String owner, String gamePassword) {
        return this.gamesRepository.updateGame(gameID, new UpdateGameDto(name, owner, gamePassword));
    }
    public Observable<Game> deleteGame(String gameId) {
       return this.gamesRepository.deleteGame(gameId);
    }
}
