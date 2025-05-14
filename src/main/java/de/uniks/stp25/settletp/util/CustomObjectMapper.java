package de.uniks.stp25.settletp.util;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.module.SimpleModule;

import javax.inject.Inject;
import javax.inject.Singleton;

@Singleton
public class CustomObjectMapper {

    private final ObjectMapper objectMapper;

    @Inject
    public CustomObjectMapper() {
        this.objectMapper = new ObjectMapper()
                .enable(DeserializationFeature.ACCEPT_SINGLE_VALUE_AS_ARRAY)
                .disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
                .setSerializationInclusion(JsonInclude.Include.NON_ABSENT);

        // Optional: register modules like for Variant, JavaTime, etc.
        SimpleModule customModule = new SimpleModule();
        // customModule.addSerializer(...);
        // customModule.addDeserializer(...);
        objectMapper.registerModule(customModule);
    }

    public ObjectMapper get() {
        return objectMapper;
    }
}