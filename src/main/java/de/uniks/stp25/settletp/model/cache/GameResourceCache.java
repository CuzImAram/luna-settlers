package de.uniks.stp25.settletp.model.cache;

import de.uniks.stp25.settletp.model.ResourceDetail;
import de.uniks.stp25.settletp.model.enums.Resources;
import de.uniks.stp25.settletp.util.AppLogger;
import javafx.collections.FXCollections;
import javafx.collections.ObservableMap;
import javafx.scene.image.Image;

import javax.inject.Inject;
import javax.inject.Singleton;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;

import static de.uniks.stp25.settletp.model.enums.Resources.textureFor;

/**
 * Manages resource data, trade ratios, and building costs.
 */
@Singleton
public class GameResourceCache {

    private static final AppLogger logger = AppLogger.of(GameResourceCache.class);

    // Resource data fields
    private List<ResourceDetail> outpostResourcesCache;
    private List<ResourceDetail> hyperlaneResourcesCache;
    private List<ResourceDetail> starbaseResourcesCache;
    private List<ResourceDetail> devCardResourcesCache;
    private final java.util.Map<Image, Resources> imageToResourceTypeMapCache = new HashMap<>();

    // Trade related fields
    private final ObservableMap<Resources, Integer> tradeRatios = FXCollections.observableHashMap();
    private java.util.Map<Resources, Integer> currentTradeOffer;
    private java.util.Map<Resources, Integer> tradePartnerOffer;

    @Inject
    public GameResourceCache() {
    }

    /**
     * Initializes resource data like images and required resources for structures.
     */
    public void initializeResourceData() {
        Image foodImage = textureFor(Resources.GRAIN);
        Image bioFiberImage = textureFor(Resources.WOOL);
        Image carbonFiberImage = textureFor(Resources.LUMBER);
        Image alloysImage = textureFor(Resources.BRICK);
        Image heliumImage = textureFor(Resources.ORE);

        // Populate the image to resource type map
        imageToResourceTypeMapCache.clear();
        imageToResourceTypeMapCache.put(foodImage, Resources.GRAIN);
        imageToResourceTypeMapCache.put(bioFiberImage, Resources.WOOL);
        imageToResourceTypeMapCache.put(carbonFiberImage, Resources.LUMBER);
        imageToResourceTypeMapCache.put(alloysImage, Resources.BRICK);
        imageToResourceTypeMapCache.put(heliumImage, Resources.ORE);

        // Initialize building cost data
        outpostResourcesCache = new ArrayList<>(Arrays.asList(
            new ResourceDetail("1", foodImage),
            new ResourceDetail("1", bioFiberImage),
            new ResourceDetail("1", carbonFiberImage),
            new ResourceDetail("1", alloysImage)
        ));

        hyperlaneResourcesCache = new ArrayList<>(Arrays.asList(
            new ResourceDetail("1", carbonFiberImage),
            new ResourceDetail("1", alloysImage)
        ));

        starbaseResourcesCache = new ArrayList<>(Arrays.asList(
            new ResourceDetail("2", foodImage),
            new ResourceDetail("3", heliumImage)
        ));

        devCardResourcesCache = new ArrayList<>(Arrays.asList(
            new ResourceDetail("1", heliumImage),
            new ResourceDetail("1", bioFiberImage),
            new ResourceDetail("1", foodImage)
        ));

        logger.info("RESOURCE", "Initialized resource data (images, building costs)");
    }

    /**
     * Initializes the trade ratio map with 4:1 for each resource.
     */
    public void initializeTradeRatios() {
        tradeRatios.clear();
        tradeRatios.put(Resources.GRAIN, 4);
        tradeRatios.put(Resources.WOOL, 4);
        tradeRatios.put(Resources.LUMBER, 4);
        tradeRatios.put(Resources.BRICK, 4);
        tradeRatios.put(Resources.ORE, 4);

        logger.info("RESOURCE", "Initialized trade ratios");
    }

    /**
     * Clears all resource data and resets trade information.
     */
    public void clean() {
        if (outpostResourcesCache != null) {
            outpostResourcesCache.clear();
        }
        if (hyperlaneResourcesCache != null) {
            hyperlaneResourcesCache.clear();
        }
        if (starbaseResourcesCache != null) {
            starbaseResourcesCache.clear();
        }
        if (devCardResourcesCache != null) {
            devCardResourcesCache.clear();
        }

        imageToResourceTypeMapCache.clear();
        tradeRatios.clear();
        currentTradeOffer = null;
        tradePartnerOffer = null;

        logger.debug("RESOURCE", "Cleaned resource cache");
    }

    // Getters
    public List<ResourceDetail> getOutpostResourcesCache() {
        return outpostResourcesCache;
    }

    public List<ResourceDetail> getHyperlaneResourcesCache() {
        return hyperlaneResourcesCache;
    }

    public List<ResourceDetail> getStarbaseResourcesCache() {
        return starbaseResourcesCache;
    }

    public List<ResourceDetail> getDevCardResourcesCache() {
        return devCardResourcesCache;
    }

    public java.util.Map<Image, Resources> getImageToResourceTypeMapCache() {
        return imageToResourceTypeMapCache;
    }

    public ObservableMap<Resources, Integer> getTradeRatios() {
        return tradeRatios;
    }

    public java.util.Map<Resources, Integer> getCurrentTradeOffer() {
        return currentTradeOffer;
    }

    public void setCurrentTradeOffer(java.util.Map<Resources, Integer> currentTradeOffer) {
        this.currentTradeOffer = currentTradeOffer;
    }

    public java.util.Map<Resources, Integer> getTradePartnerOffer() {
        return tradePartnerOffer;
    }

    public void setTradePartnerOffer(java.util.Map<Resources, Integer> tradePartnerOffer) {
        this.tradePartnerOffer = tradePartnerOffer;
    }
}
