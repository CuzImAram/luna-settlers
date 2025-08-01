package de.uniks.stp25.settletp.services;

import de.uniks.stp25.settletp.model.MapTemplate;
import de.uniks.stp25.settletp.model.network.Event;
import de.uniks.stp25.settletp.services.rest.MapTemplatesService;
import de.uniks.stp25.settletp.util.AppLogger;
import io.reactivex.rxjava3.core.Observable;
import io.reactivex.rxjava3.disposables.Disposable;
import javafx.application.Platform;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.ReadOnlyBooleanProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;
import javax.inject.Inject;
import javax.inject.Singleton;
import org.fulib.fx.FulibFxApp;
import org.fulib.fx.controller.Subscriber;

/**
 * Caches and maintains a list of all map templates, syncing with server via REST and WebSocket.
 * Loads maps in batches of 20 to improve UI responsiveness and manage memory usage.
 */
@Singleton
public class MapTemplateCache {

    public static final AppLogger log = AppLogger.of(MapTemplateCache.class);

    private static final int BATCH_SIZE = 20;
    private static final int BATCH_DELAY_MS = 50; // Smaller delay for manual loading

    /**
     * The current items in the cache.
     */
    public final ObservableList<MapTemplate> templates = FXCollections.observableArrayList();

    private final BooleanProperty initialized = new SimpleBooleanProperty(false);
    private final BooleanProperty batchLoading = new SimpleBooleanProperty(false);

    // Store all maps for manual batch loading
    private List<MapTemplate> allMaps = new ArrayList<>();
    private List<List<MapTemplate>> batches = new ArrayList<>();
    private int currentBatchIndex = 0;

    @Inject
    public MapTemplatesService mapTemplatesService;

    /**
     * Observable that completes when the initial load finishes.
     */
    public ReadOnlyBooleanProperty initializedProperty() {
        return initialized;
    }

    /**
     * Observable that indicates if batch loading is in progress.
     */
    public ReadOnlyBooleanProperty batchLoadingProperty() {
        return batchLoading;
    }

    /**
     * Returns true if there are more batches available to load.
     */
    public boolean hasMoreBatches() {
        return currentBatchIndex < batches.size();
    }

    /**
     * Returns the current number of loaded batches.
     */
    public int getLoadedBatchCount() {
        return currentBatchIndex;
    }

    /**
     * Returns the total number of batches available.
     */
    public int getTotalBatchCount() {
        return batches.size();
    }

    /**
     * Constructs and initializes the MapTemplateCache.
     *
     * @param mapTemplatesService REST service for templates
     * @param subscriber          Rx subscriber manager
     */
    public MapTemplateCache(MapTemplatesService mapTemplatesService, Subscriber subscriber,
        Observable<Event<MapTemplate>> wsEvents) {
        this.mapTemplatesService = mapTemplatesService;
        // call init
        init(subscriber, wsEvents);
    }

    /**
     * Initializes the cache with the given subscriptions.
     *
     * @param subscriber      Manages disposables
     * @param webSocketEvents Observable emitting WS events for this cache (already filtered)
     */
    public void init(Subscriber subscriber, Observable<Event<MapTemplate>> webSocketEvents) {
        // Initial REST load with batch processing
        Disposable restDisp = getRestObservable()
            .observeOn(FulibFxApp.FX_SCHEDULER)
            .subscribe(
                this::prepareBatchedMaps,
                err -> {
                    log.error("MapTemplateCache", "Error loading cache: " + err);
                    initialized.set(true); // Set initialized even on error to prevent infinite loading
                }
            );
        subscriber.subscribe(restDisp);

        // WebSocket updates
        Disposable wsDisp = webSocketEvents
            .observeOn(FulibFxApp.FX_SCHEDULER)
            .subscribe(this::onWsEvent, err -> log.error("MapTemplateCache", "WS error: " + err));
        subscriber.subscribe(wsDisp);
    }

    /**
     * REST API call that returns all items.
     */
    protected Observable<java.util.List<MapTemplate>> getRestObservable() {
        return mapTemplatesService.getMapTemplates();
    }

    /**
     * Prepares all maps for batch loading but only loads the first batch initially.
     */
    private void prepareBatchedMaps(List<MapTemplate> loadedMaps) {
        this.allMaps = new ArrayList<>(loadedMaps);

        if (allMaps.isEmpty()) {
            initialized.set(true);
            return;
        }

        // Sort maps by creation date in descending order (most recent first)
        allMaps.sort((m1, m2) -> m2.updatedAt().compareTo(m1.updatedAt()));

        // Split maps into batches
        batches.clear();
        for (int i = 0; i < allMaps.size(); i += BATCH_SIZE) {
            int endIndex = Math.min(i + BATCH_SIZE, allMaps.size());
            batches.add(allMaps.subList(i, endIndex));
        }

        log.info("MapTemplateCache", "Prepared {} maps in {} batches of up to {} (sorted by newest first)",
                allMaps.size(), batches.size(), BATCH_SIZE);

        // Load only the first batch initially
        currentBatchIndex = 0;
        loadNextBatch();
        initialized.set(true);
    }

    /**
     * Loads the next batch of maps manually.
     * @return true if a batch was loaded, false if no more batches available
     */
    public boolean loadNextBatch() {
        if (!hasMoreBatches()) {
            log.debug("MapTemplateCache", "No more batches to load");
            return false;
        }

        batchLoading.set(true);

        List<MapTemplate> batch = batches.get(currentBatchIndex);
        templates.addAll(batch);
        currentBatchIndex++;

        log.info("MapTemplateCache", "Loaded batch {}/{} ({} maps, {} total)",
                currentBatchIndex, batches.size(), batch.size(), templates.size());

        // Small delay to prevent UI blocking
        Observable.timer(BATCH_DELAY_MS, TimeUnit.MILLISECONDS)
            .observeOn(FulibFxApp.FX_SCHEDULER)
            .subscribe(tick -> batchLoading.set(false));

        return true;
    }

    /**
     * Handle WebSocket event: .created, .updated, .deleted.
     */
    protected void onWsEvent(Event<MapTemplate> evt) {
        String evtName = evt.event();
        MapTemplate m = evt.data();
        if (evtName.endsWith(".created")) {
            templates.add(m);
        } else if (evtName.endsWith(".updated")) {
            for (int i = 0; i < templates.size(); i++) {
                if (templates.get(i)._id().equals(m._id())) {
                    templates.set(i, m);
                    return;
                }
            }
        } else if (evtName.endsWith(".deleted")) {
            templates.removeIf(x -> x._id().equals(m._id()));
        }
    }

}
