package de.uniks.stp25.settletp.services.rest;

import de.uniks.stp25.settletp.model.MapTemplate;
import de.uniks.stp25.settletp.model.dto.CreateMapTemplateDto;
import de.uniks.stp25.settletp.model.dto.UpdateMapTemplateDto;
import de.uniks.stp25.settletp.network.repositories.MapTemplatesRepository;
import io.reactivex.rxjava3.core.Observable;
import java.util.List;
import javax.inject.Inject;

public class MapTemplatesService {

    private final MapTemplatesRepository mapTemplatesRepository;

    @Inject
    public MapTemplatesService(MapTemplatesRepository mapTemplatesRepository) {
        this.mapTemplatesRepository = mapTemplatesRepository;
    }

    public Observable<List<MapTemplate>> getMapTemplates() {
        return mapTemplatesRepository.getMapTemplates();
    }

    public Observable<MapTemplate> createMapTemplate(CreateMapTemplateDto createMapTemplateDto) {
        return mapTemplatesRepository.createMapTemplate(createMapTemplateDto);
    }

    public Observable<MapTemplate> getMapTemplate(String id) {
        return mapTemplatesRepository.getMapTemplateById(id);
    }

    public Observable<MapTemplate> updateMapTemplate(String id, UpdateMapTemplateDto updateMapTemplateDto) {
        return mapTemplatesRepository.updateMapTemplate(id, updateMapTemplateDto);
    }

    public Observable<MapTemplate> deleteMapTemplate(String id) {
        return mapTemplatesRepository.deleteMapTemplate(id);
    }
}
