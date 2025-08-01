package de.uniks.stp25.settletp.util;

import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;
import org.junit.jupiter.api.Test;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.*;

/**
 * Unit tests for {@link PatternMatchingHandler}.
 */
class PatternMatchingHandlerTest {

    @Test
    void matchesAndHandle() {
        String pattern = "game.*.update"; // the asterisk must match exactly one segment between dots
        AtomicReference<String> consumed = new AtomicReference<>();
        Consumer<String> consumer = consumed::set;

        PatternMatchingHandler pmh = new PatternMatchingHandler(pattern, consumer);

        // Positive examples
        assertThat(pmh.matches("game.42.update"), is(true));
        assertThat(pmh.matches("game.XYZ.update"), is(true));

        // Negative examples – either too many segments or wrong prefix/suffix
        assertThat(pmh.matches("game.42.extra.update"), is(false));
        assertThat(pmh.matches("game..update"), is(false));
        assertThat(pmh.matches("round.42.update"), is(false));

        // Verify that handle forwards the JSON payload to the consumer
        String json = "{\"msg\":\"ok\"}";
        pmh.handle(json);
        assertThat(consumed.get(), equalTo(json));
    }
}

