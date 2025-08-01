package de.uniks.stp25.settletp.util;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.*;

/**
 * Unit tests for {@link CustomObjectMapper}. The goal is to touch every configuration line and
 * verify that the resulting {@link ObjectMapper} behaves exactly as intended.
 */
class CustomObjectMapperTest {

    private CustomObjectMapper underTest;

    @BeforeEach
    void setUp() {
        underTest = new CustomObjectMapper();
    }

    // Helper DTO used for (de)serialisation checks
    private record Sample(List<Integer> list, String maybeNull) {
    }

    @Test
    void objectMapperConfigurationBehaviour() throws JsonProcessingException {
        ObjectMapper om = underTest.get();

        // 1. The very same instance must be returned every time (singleton semantics inside the wrapper)
        assertThat(underTest.get(), sameInstance(om));

        // 2. The configured features should be active
        assertThat(om.isEnabled(DeserializationFeature.ACCEPT_SINGLE_VALUE_AS_ARRAY), is(true));
        assertThat(om.isEnabled(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES), is(false));
        assertThat(om.getSerializationConfig().getDefaultPropertyInclusion().getValueInclusion(),
            is(JsonInclude.Include.NON_ABSENT));

        // 3. Deserialisation must *accept* a single integer instead of a JSON array
        String jsonSingleValue = "{\"list\":5,\"unknown\":\"ignored\"}"; // contains an unknown field as well
        Sample deserialised = om.readValue(jsonSingleValue, Sample.class);
        assertThat(deserialised.list(), contains(5)); // single value converted into list

        // 4. Unknown properties must be silently ignored (no exception thrown → we already parsed above)
        assertThat(deserialised.maybeNull(), nullValue());

        // 5. Serialisation should OMIT null/absent values
        String serialised = om.writeValueAsString(new Sample(List.of(1, 2, 3), null));
        assertThat(serialised, not(containsString("maybeNull")));
        assertThat(serialised, containsString("list"));
    }
}

