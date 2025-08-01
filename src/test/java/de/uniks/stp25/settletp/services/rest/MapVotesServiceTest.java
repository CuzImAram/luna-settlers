package de.uniks.stp25.settletp.services.rest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import de.uniks.stp25.settletp.model.Vote;
import de.uniks.stp25.settletp.model.dto.CreateVoteDto;
import de.uniks.stp25.settletp.model.dto.UpdateVoteDto;
import de.uniks.stp25.settletp.network.repositories.MapVotesRepository;
import io.reactivex.rxjava3.core.Observable;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Ensures that {@link MapVotesService} delegates every call to its underlying repository.
 */
class MapVotesServiceTest {

    private MapVotesRepository repo;
    private MapVotesService service;

    @BeforeEach
    void setUp() {
        repo = mock(MapVotesRepository.class);
        service = new MapVotesService();
        service.mapVotesRepository = repo;
    }

    @Test
    void allEndpoints_delegateToRepository() {
        Vote vote = mock(Vote.class);
        List<Vote> votes = List.of(vote);

        when(repo.getUserVotes("u")).thenReturn(Observable.just(votes));
        assertEquals(votes, service.getUserVotes("u").blockingFirst());

        CreateVoteDto createDto = new CreateVoteDto(1);
        when(repo.createMapVote(eq("m"), any(CreateVoteDto.class))).thenReturn(Observable.just(vote));
        assertEquals(vote, service.createMapVote("m", createDto).blockingFirst());
        verify(repo).createMapVote("m", createDto);

        when(repo.getMapVotes("m")).thenReturn(Observable.just(votes));
        assertEquals(votes, service.getMapVotes("m").blockingFirst());

        when(repo.getMapVoteByUser("m", "u")).thenReturn(Observable.just(vote));
        assertEquals(vote, service.getMapVoteByUser("m", "u").blockingFirst());

        UpdateVoteDto updateDto = new UpdateVoteDto(2);
        when(repo.updateMapVote(eq("m"), eq("u"), any(UpdateVoteDto.class))).thenReturn(Observable.just(vote));
        assertEquals(vote, service.updateMapVote("m", "u", updateDto).blockingFirst());
        verify(repo).updateMapVote("m", "u", updateDto);

        when(repo.deleteMapVote("m", "u")).thenReturn(Observable.just(vote));
        assertEquals(vote, service.deleteMapVote("m", "u").blockingFirst());

        // verify remaining interactions
        verify(repo).getUserVotes("u");
        verify(repo).getMapVotes("m");
        verify(repo).getMapVoteByUser("m", "u");
        verify(repo).deleteMapVote("m", "u");
    }
}

