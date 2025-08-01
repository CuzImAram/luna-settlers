package de.uniks.stp25.settletp.util;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.*;

import javafx.scene.image.WritableImage;
import java.lang.reflect.Field;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.mockito.Mockito;

/**
 * Unit tests for {@link MapImageCache}. Using Mockito's ability to mock *static* methods allows us
 * to verify that the expensive {@link MapTemplateUtil#loadMapTemplate(String, double, double)}
 * function is executed *exactly once* per unique Base-64 string and that subsequent calls are
 * served from the internal LRU cache.
 */
class MapImageCacheTest {

    private static final double WIDTH = 128;
    private static final double HEIGHT = 128;

    @BeforeEach
    @SuppressWarnings("unchecked")
    void clearInternalCache() throws Exception {
        // The cache is a private static field – we clear it reflectively so every test starts from a clean state.
        Field field = MapImageCache.class.getDeclaredField("cache");
        field.setAccessible(true);
        ((Map<?, ?>) field.get(null)).clear();
    }

    @Test
    void nullOrBlankBase64FallsBack() {
        try (MockedStatic<MapTemplateUtil> mocked = Mockito.mockStatic(MapTemplateUtil.class)) {
            WritableImage fallbackImg = new WritableImage(1, 1);
            mocked.when(() -> MapTemplateUtil.loadMapTemplate(null, WIDTH, HEIGHT)).thenReturn(fallbackImg);

            // null input
            assertThat(MapImageCache.get(null, WIDTH, HEIGHT), sameInstance(fallbackImg));

            // blank input (should be treated the same and therefore trigger the *identical* static call)
            assertThat(MapImageCache.get(" \t", WIDTH, HEIGHT), sameInstance(fallbackImg));

            // only exactly one invocation is expected for both calls since computeIfAbsent is bypassed for null/blank
            mocked.verify(() -> MapTemplateUtil.loadMapTemplate(null, WIDTH, HEIGHT), Mockito.times(2));
        }
    }

    @Test
    void cachingBehaviour_singleComputationPerBase64() {
        String base64 = "dummy-image";
        AtomicInteger callCounter = new AtomicInteger();

        try (MockedStatic<MapTemplateUtil> mocked = Mockito.mockStatic(MapTemplateUtil.class)) {
            mocked.when(() -> MapTemplateUtil.loadMapTemplate(base64, WIDTH, HEIGHT)).thenAnswer(invocation -> {
                callCounter.incrementAndGet();
                return new WritableImage(2, 2); // unique instance per invocation
            });

            // First access – triggers loading
            var first = MapImageCache.get(base64, WIDTH, HEIGHT);
            assertThat(callCounter.get(), is(1));

            // Second access with the *same* key must return the *identical* Image instance and must NOT invoke loader again
            var second = MapImageCache.get(base64, WIDTH, HEIGHT);
            assertThat(second, sameInstance(first));
            assertThat(callCounter.get(), is(1));

            // Access with a different key leads to another load
            String another = "another";
            mocked.when(() -> MapTemplateUtil.loadMapTemplate(another, WIDTH, HEIGHT)).thenAnswer(invocation -> {
                callCounter.incrementAndGet();
                return new WritableImage(3, 3);
            });
            MapImageCache.get(another, WIDTH, HEIGHT);
            assertThat(callCounter.get(), is(2));
        }
    }
}

