package de.uniks.stp25.settletp.services.rest;

import de.uniks.stp25.settletp.model.*;
import de.uniks.stp25.settletp.model.Map;
import de.uniks.stp25.settletp.model.dto.*;
import de.uniks.stp25.settletp.model.enums.*;
import de.uniks.stp25.settletp.network.repositories.*;
import io.reactivex.rxjava3.core.Observable;
import java.util.*;
import javax.inject.*;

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

    public Observable<Player> updatePlayer(String gameId, String userId, boolean active) {
        return this.pioneersRepository.updatePlayer(gameId, userId, new UpdatePlayerDto(active));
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

    public Observable<Move> move(String gameId, String action, CreateBuildingDto building, RobDto rob, java.util.Map<Resources, Integer> resources, String partner, String developmentCard) {
        CreateMoveDto createMoveDto = new CreateMoveDto(action, building, rob, resources, partner, developmentCard);
        return this.pioneersRepository.move(gameId, createMoveDto);
    }

    // action needed, because founding roll does not use "build"
    public Observable<Move> build(String gameId, String action, CreateBuildingDto building) {
        return this.pioneersRepository.move(gameId, new CreateMoveDto(action, building, null, null, null, null));
    }

    public Observable<Move> rob(String gameId, RobDto rob) {
        CreateMoveDto createMoveDto = new CreateMoveDto("rob", null, rob, null, null, null);
        return this.pioneersRepository.move(gameId, createMoveDto);
    }

    public Observable<Move> trade(String gameId, String action, java.util.Map<Resources, Integer> resources, String partner) {
        CreateMoveDto createMoveDto = new CreateMoveDto(action, null, null, resources, partner, null);
        return this.pioneersRepository.move(gameId, createMoveDto);
    }

    public Observable<Move> drop(String gameId, String action, java.util.Map<Resources, Integer> resources) {
        CreateMoveDto createMoveDto = new CreateMoveDto(action, null, null, resources, null, null);
        return this.pioneersRepository.move(gameId, createMoveDto);
    }

    public Observable<Move> developCard(String gameId, String action, String developmentCard) {
        CreateMoveDto createMoveDto = new CreateMoveDto(action, null, null, null, null, developmentCard);
        return this.pioneersRepository.move(gameId, createMoveDto);
    }

    public Observable<Move> developCardResources(String gameId, String action, java.util.Map<Resources, Integer> resources) {
        CreateMoveDto createMoveDto = new CreateMoveDto(action, null, null, resources, null, null);
        return this.pioneersRepository.move(gameId, createMoveDto);
    }

    public Observable<List<Move>> getMoves(String gameId) {
        return this.pioneersRepository.getMoves(gameId);
    }

    public Observable<Move> getMove(String gameId, String moveId) {
        return this.pioneersRepository.getMove(gameId, moveId);
    }
}
