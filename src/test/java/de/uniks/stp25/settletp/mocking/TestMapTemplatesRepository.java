package de.uniks.stp25.settletp.mocking;

import static de.uniks.stp25.settletp.mocking.MockingUtil.success;

import de.uniks.stp25.settletp.model.MapTemplate;
import de.uniks.stp25.settletp.model.dto.CreateMapTemplateDto;
import de.uniks.stp25.settletp.model.dto.UpdateMapTemplateDto;
import de.uniks.stp25.settletp.network.repositories.MapTemplatesRepository;
import io.reactivex.rxjava3.core.Observable;
import java.util.List;

public class TestMapTemplatesRepository implements MapTemplatesRepository {

    @Override
    public Observable<List<MapTemplate>> getMapTemplates() {
        return success(List.of());
    }

    @Override
    public Observable<MapTemplate> createMapTemplate(CreateMapTemplateDto createMapTemplateDto) {
        return success(new MapTemplate("2023-01-01T00:00:00Z", "2023-01-01T00:00:00Z", "test_id",
            createMapTemplateDto.name(), "default_icon", createMapTemplateDto.description(),
            "test_creator", 0, List.of(), List.of()));
    }

    @Override
    public Observable<MapTemplate> getMapTemplateById(String id) {
        return success(new MapTemplate("2023-01-01T00:00:00Z", "2023-01-01T00:00:00Z", id,
            "Test Map", "default_icon", "Test Description", "test_creator", 0, List.of(), List.of()));
    }

    @Override
    public Observable<MapTemplate> updateMapTemplate(String id, UpdateMapTemplateDto updateMapTemplateDto) {
        return success(new MapTemplate("2023-01-01T00:00:00Z", "2023-01-01T00:00:00Z", id,
            updateMapTemplateDto.name(), "default_icon", updateMapTemplateDto.description(),
            "test_creator", 0, List.of(), List.of()));
    }

    @Override
    public Observable<MapTemplate> deleteMapTemplate(String id) {
        return success(new MapTemplate("2023-01-01T00:00:00Z", "2023-01-01T00:00:00Z", id,
            "Deleted Map", "default_icon", "Deleted Description", "test_creator", 0, List.of(), List.of()));
    }
}
