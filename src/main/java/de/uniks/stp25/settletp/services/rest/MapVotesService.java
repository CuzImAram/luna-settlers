package de.uniks.stp25.settletp.services.rest;

import de.uniks.stp25.settletp.model.Vote;
import de.uniks.stp25.settletp.model.dto.CreateVoteDto;
import de.uniks.stp25.settletp.model.dto.UpdateVoteDto;
import de.uniks.stp25.settletp.network.repositories.MapVotesRepository;
import io.reactivex.rxjava3.core.Observable;

import javax.inject.Inject;
import java.util.List;

public class MapVotesService {

    private final MapVotesRepository mapVotesRepository;

    @Inject
    public MapVotesService(MapVotesRepository mapVotesRepository) {
        this.mapVotesRepository = mapVotesRepository;
    }

    public Observable<List<Vote>> getUserVotes(String userId) {
        return mapVotesRepository.getUserVotes(userId);
    }

    public Observable<Vote> createMapVote(String mapId, CreateVoteDto createVoteDto) {
        return mapVotesRepository.createMapVote(mapId, createVoteDto);
    }

    public Observable<List<Vote>> getMapVotes(String mapId) {
        return mapVotesRepository.getMapVotes(mapId);
    }

    public Observable<Vote> getMapVoteByUser(String mapId, String userId) {
        return mapVotesRepository.getMapVoteByUser(mapId, userId);
    }

    public Observable<Vote> updateMapVote(String mapId, String userId, UpdateVoteDto updateVoteDto) {
        return mapVotesRepository.updateMapVote(mapId, userId, updateVoteDto);
    }

    public Observable<Vote> deleteMapVote(String mapId, String userId) {
        return mapVotesRepository.deleteMapVote(mapId, userId);
    }
}

