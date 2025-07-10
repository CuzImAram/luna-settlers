package de.uniks.stp25.settletp.mocking;

import static de.uniks.stp25.settletp.controller.TestConstants.GAME_1;
import static de.uniks.stp25.settletp.controller.TestConstants.GAME_1_started;
import static de.uniks.stp25.settletp.controller.TestConstants.GAME_2;
import static de.uniks.stp25.settletp.mocking.MockingUtil.success;

import de.uniks.stp25.settletp.model.Game;
import de.uniks.stp25.settletp.model.dto.CreateGameDto;
import de.uniks.stp25.settletp.model.dto.UpdateGameDto;
import de.uniks.stp25.settletp.network.repositories.GamesRepository;
import io.reactivex.rxjava3.core.Observable;
import java.util.*;

public class TestGamesRepository implements GamesRepository {

    @Override
    public Observable<List<Game>> getGames() {
        return success(List.of(GAME_1, GAME_2));
    }

    @Override
    public Observable<Game> createGame(CreateGameDto createGameDto) {
        return success(new Game("c", "u", "new_game_id", createGameDto.name(), "owner_id", 1, false, null));
    }

    @Override
    public Observable<Game> getGameById(String gameId) {
        return null;
    }

    @Override
    public Observable<Game> updateGame(String gameId, UpdateGameDto updateGameDto) {
        if (updateGameDto.started()) {
            return success(GAME_1_started);
        }
        if (updateGameDto.owner() != null) {
            return success(
                new Game(GAME_1.createdAt(), GAME_1.updatedAt(), GAME_1._id(), GAME_1.name(),
                    updateGameDto.owner(), 0, false, null));
        }
        return success(GAME_1);
    }

    @Override
    public Observable<Game> deleteGame(String gameId) {
        if (gameId.equals(GAME_1._id())) {
            return success(GAME_1);
        }
        return null;
    }
}
