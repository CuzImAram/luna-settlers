package de.uniks.stp25.settletp.services.REST;

import de.uniks.stp25.settletp.model.Game;
import de.uniks.stp25.settletp.model.dto.CreateGameDto;
import de.uniks.stp25.settletp.model.dto.UpdateGameDto;
import de.uniks.stp25.settletp.network.repositories.GamesRepository;
import retrofit2.Call;

import javax.inject.Inject;

public class GameService {

    private GamesRepository gamesRepository;

    @Inject
    public GameService(GamesRepository gamesRepository) {
        this.gamesRepository = gamesRepository;
    }

    public void createGame(String gameName, String gamePassword) {
        CreateGameDto createGameDto = new CreateGameDto(gameName, gamePassword);
        Call<Game> gameCall = gamesRepository.createGame(createGameDto);
        enqueueCall(gameCall);
    }
    public void getGameById(String gameId) {
        Call<Game> gameCall = gamesRepository.getGameById(gameId);
        enqueueCall(gameCall);
    }
    public void updateGame(String gameID, String name, String owner, String gamePassword) {
        UpdateGameDto updateGameDto = new UpdateGameDto(name, owner, gamePassword);
        Call<Game> gameCall = gamesRepository.updateGame(gameID,updateGameDto);
        enqueueCall(gameCall);
    }
    public void deleteGame(String gameId) {
        Call<Game> gameCall = gamesRepository.deleteGame(gameId);
        enqueueCall(gameCall);
    }

    private void enqueueCall(Call<Game> gameCall) {
        gameCall.enqueue(new retrofit2.Callback<Game>() {
            @Override
            public void onResponse(Call<Game> call, retrofit2.Response<Game> response) {
                if (response.isSuccessful()) {
                    Game game = response.body();
                    // Handle the retrieved game object
                } else {
                    // Handle the error
                }
            }

            @Override
            public void onFailure(Call<Game> call, Throwable t) {
                // Handle the failure
            }
        });
    }
}
