package de.uniks.stp25.settletp.model.cache;

import de.uniks.stp25.settletp.model.MapTemplate;
import de.uniks.stp25.settletp.services.rest.MapTemplatesService;
import javafx.collections.ObservableList;
import org.fulib.fx.FulibFxApp;
import org.fulib.fx.annotation.event.OnInit;
import org.fulib.fx.controller.Subscriber;

import javax.inject.Inject;
import javax.inject.Singleton;

@Singleton
public class MapTemplateCache {

    /**
     * Injects
     */
    @Inject
    MapTemplatesService mapTemplatesService;
    @Inject
    Subscriber subscriber;
    /**
     * Fields
     */
    ObservableList<MapTemplate> mapTemplatePreviews;

    @Inject
    public MapTemplateCache () {
        // Constructor can be used for initialization if needed
    }

    @OnInit
    public void init() {
        subscriber.subscribe(
                this.mapTemplatesService.getMapTemplates()
                        .observeOn(FulibFxApp.FX_SCHEDULER)
                        .subscribe(
                                mapTemplate -> {
                                    for(MapTemplate m: mapTemplate){
                                        if(m.icon() != null){
                                            mapTemplatePreviews.add(m);
                                        }
                                    }
                                }
                        )
        );
    }
}
