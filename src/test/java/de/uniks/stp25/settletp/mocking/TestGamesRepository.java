package de.uniks.stp25.settletp.mocking;

import de.uniks.stp25.settletp.model.Game;
import de.uniks.stp25.settletp.model.dto.CreateGameDto;
import de.uniks.stp25.settletp.model.dto.UpdateGameDto;
import de.uniks.stp25.settletp.network.repositories.GamesRepository;
import io.reactivex.rxjava3.core.Observable;
import java.util.List;

public class TestGamesRepository implements GamesRepository {

    @Override
    public Observable<List<Game>> getGames() {
        return null;
    }

    @Override
    public Observable<Game> createGame(CreateGameDto createGameDto) {
        return null;
    }

    @Override
    public Observable<Game> getGameById(String gameId) {
        return null;
    }

    @Override
    public Observable<Game> updateGame(String gameId, UpdateGameDto updateGameDto) {
        return null;
    }

    @Override
    public Observable<Game> deleteGame(String gameId) {
        return null;
    }
}
