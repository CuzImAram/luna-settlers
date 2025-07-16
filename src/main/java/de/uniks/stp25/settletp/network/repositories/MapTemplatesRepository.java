package de.uniks.stp25.settletp.network.repositories;

import de.uniks.stp25.settletp.model.MapTemplate;
import de.uniks.stp25.settletp.model.dto.CreateMapTemplateDto;
import de.uniks.stp25.settletp.model.dto.UpdateMapTemplateDto;
import io.reactivex.rxjava3.core.Observable;
import java.util.List;
import retrofit2.http.Body;
import retrofit2.http.DELETE;
import retrofit2.http.GET;
import retrofit2.http.PATCH;
import retrofit2.http.POST;
import retrofit2.http.Path;

public interface MapTemplatesRepository {

    @GET("maps")
    Observable<List<MapTemplate>> getMapTemplates();

    @POST("maps")
    Observable<MapTemplate> createMapTemplate(@Body CreateMapTemplateDto createMapTemplateDto);

    @GET("maps/{id}")
    Observable<MapTemplate> getMapTemplateById(@Path("id") String id);

    @PATCH("maps/{id}")
    Observable<MapTemplate> updateMapTemplate(@Path("id") String id,
        @Body UpdateMapTemplateDto updateMapTemplateDto);

    @DELETE("maps/{id}")
    Observable<MapTemplate> deleteMapTemplate(@Path("id") String id);
}
