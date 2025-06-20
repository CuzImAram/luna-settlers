package de.uniks.stp25.settletp.services.rest;

import de.uniks.stp25.settletp.model.*;
import de.uniks.stp25.settletp.model.dto.CreateBuildingDto;
import de.uniks.stp25.settletp.model.dto.CreateMoveDto;
import de.uniks.stp25.settletp.network.repositories.PioneersRepository;
import io.reactivex.rxjava3.core.Observable;

import javax.inject.Inject;
import java.util.List;

public class PioneersService {

    @Inject
    PioneersRepository pioneersRepository;

    @Inject
    public PioneersService() {

    }

    public Observable<Map> getMap(String gameId) {
        return this.pioneersRepository.getMap(gameId);
    }

    public Observable<Player> getPlayer(String gameId, String userId) {
        return this.pioneersRepository.getPlayer(gameId, userId);
    }

    public Observable<List<Player>> getPlayers(String gameId) {
        return this.pioneersRepository.getPlayers(gameId);
    }

    public Observable<State> getState(String gameId) {
        return this.pioneersRepository.getState(gameId);
    }

    public Observable<Building> getBuilding(String gameId, String buildingId) {
        return this.pioneersRepository.getBuilding(gameId, buildingId);
    }

    public Observable<List<Building>> getBuildings(String gameId) {
        return this.pioneersRepository.getBuildings(gameId);
    }

    public Observable<Move> move(String gameId, String action, CreateBuildingDto building) {
        CreateMoveDto createMoveDto = new CreateMoveDto(action, building);
        return this.pioneersRepository.move(gameId, createMoveDto);
    }
}
