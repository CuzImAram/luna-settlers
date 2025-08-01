package de.uniks.stp25.settletp.services.rest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

import de.uniks.stp25.settletp.model.MapTemplate;
import de.uniks.stp25.settletp.model.dto.CreateMapTemplateDto;
import de.uniks.stp25.settletp.model.dto.UpdateMapTemplateDto;
import de.uniks.stp25.settletp.network.repositories.MapTemplatesRepository;
import io.reactivex.rxjava3.core.Observable;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Simple wrapper tests for {@link MapTemplatesService} to reach full line coverage.
 */
class MapTemplatesServiceTest {

    private MapTemplatesRepository repo;
    private MapTemplatesService service;

    @BeforeEach
    void setUp() {
        repo = mock(MapTemplatesRepository.class);
        service = new MapTemplatesService();
        service.mapTemplatesRepository = repo;
    }

    @Test
    void allEndpoints_delegateToRepository() {
        MapTemplate template = mock(MapTemplate.class);

        // getMapTemplates
        List<MapTemplate> list = List.of(template);
        when(repo.getMapTemplates()).thenReturn(Observable.just(list));
        assertEquals(list, service.getMapTemplates().blockingFirst());

        // createMapTemplate
        CreateMapTemplateDto createDto = new CreateMapTemplateDto("name", null, null, null, null);
        when(repo.createMapTemplate(any(CreateMapTemplateDto.class))).thenReturn(Observable.just(template));
        assertEquals(template, service.createMapTemplate(createDto).blockingFirst());
        verify(repo).createMapTemplate(eq(createDto));

        // getMapTemplate
        when(repo.getMapTemplateById("id")).thenReturn(Observable.just(template));
        assertEquals(template, service.getMapTemplate("id").blockingFirst());

        // updateMapTemplate
        UpdateMapTemplateDto updateDto = new UpdateMapTemplateDto("n", null, null, null, null);
        when(repo.updateMapTemplate(eq("id"), any(UpdateMapTemplateDto.class))).thenReturn(Observable.just(template));
        assertEquals(template, service.updateMapTemplate("id", updateDto).blockingFirst());

        // deleteMapTemplate
        when(repo.deleteMapTemplate("id")).thenReturn(Observable.just(template));
        assertEquals(template, service.deleteMapTemplate("id").blockingFirst());

        // verify all repository methods were called exactly once
        verify(repo).getMapTemplates();
        verify(repo).getMapTemplateById("id");
        verify(repo).updateMapTemplate("id", updateDto);
        verify(repo).deleteMapTemplate("id");
    }
}
