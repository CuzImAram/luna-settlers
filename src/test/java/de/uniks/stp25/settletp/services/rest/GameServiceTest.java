package de.uniks.stp25.settletp.services.rest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import de.uniks.stp25.settletp.model.Game;
import de.uniks.stp25.settletp.model.dto.CreateGameDto;
import de.uniks.stp25.settletp.model.dto.UpdateGameDto;
import de.uniks.stp25.settletp.network.repositories.GamesRepository;
import io.reactivex.rxjava3.core.Observable;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class GameServiceTest {

    GamesRepository repo;
    GameService service;

    @BeforeEach
    void setUp() {
        repo = mock(GamesRepository.class);
        service = new GameService();
        service.gamesRepository = repo;
    }

    @Test
    void getGames_success() {
        List<Game> games = List.of(mock(Game.class));
        when(repo.getGames()).thenReturn(Observable.just(games));

        List<Game> result = service.getGames().blockingFirst();
        assertEquals(games, result);
        verify(repo).getGames();
    }

    @Test
    void getGames_error() {
        when(repo.getGames()).thenReturn(Observable.error(new RuntimeException("fail")));
        service.getGames().test().assertError(RuntimeException.class);
    }

    @Test
    void createGame_success() {
        String name = "Test";
        String pw = "pw";
        Game game = mock(Game.class);
        when(repo.createGame(any(CreateGameDto.class))).thenReturn(Observable.just(game));

        Game result = service.createGame(name, pw).blockingFirst();
        assertEquals(game, result);

        verify(repo).createGame(
            argThat(dto -> dto.name().equals(name) && dto.password().equals(pw)));
    }

    @Test
    void createGame_error() {
        when(repo.createGame(any(CreateGameDto.class)))
            .thenReturn(Observable.error(new RuntimeException("fail")));
        service.createGame("x", "y").test().assertError(RuntimeException.class);
    }

    @Test
    void getGameById_success() {
        String id = "id";
        Game game = mock(Game.class);
        when(repo.getGameById(id)).thenReturn(Observable.just(game));

        Game result = service.getGameById(id).blockingFirst();
        assertEquals(game, result);
        verify(repo).getGameById(id);
    }

    @Test
    void getGameById_error() {
        when(repo.getGameById(anyString()))
            .thenReturn(Observable.error(new RuntimeException("fail")));
        service.getGameById("id").test().assertError(RuntimeException.class);
    }

    @Test
    void updateGame_success() {
        String id = "id";
        String name = "N";
        String owner = "O";
        String pw = "PW";
        Game game = mock(Game.class);

        when(repo.updateGame(eq(id), any(UpdateGameDto.class))).thenReturn(Observable.just(game));

        Game result = service.updateGame(id, name, owner, pw, false, null).blockingFirst();
        assertEquals(game, result);

        verify(repo).updateGame(eq(id),
            argThat(dto -> dto.name().equals(name) && dto.owner().equals(owner) && dto.password()
                .equals(pw)));
    }

    @Test
    void updateGame_error() {
        when(repo.updateGame(anyString(), any(UpdateGameDto.class)))
            .thenReturn(Observable.error(new RuntimeException("fail")));
        service.updateGame("id", "n", "o", "pw", false, null).test().assertError(RuntimeException.class);
    }

    @Test
    void deleteGame_success() {
        String id = "id";
        Game game = mock(Game.class);
        when(repo.deleteGame(id)).thenReturn(Observable.just(game));

        Game result = service.deleteGame(id).blockingFirst();
        assertEquals(game, result);
        verify(repo).deleteGame(id);
    }

    @Test
    void deleteGame_error() {
        when(repo.deleteGame(anyString()))
            .thenReturn(Observable.error(new RuntimeException("fail")));
        service.deleteGame("id").test().assertError(RuntimeException.class);
    }
}
