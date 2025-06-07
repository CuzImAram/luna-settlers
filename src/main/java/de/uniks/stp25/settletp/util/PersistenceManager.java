package de.uniks.stp25.settletp.util;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.reflect.TypeToken;

import javax.inject.Singleton;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.Reader;
import java.lang.reflect.Type;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;

@Singleton
public class PersistenceManager {

    private final Path filePath = Path.of("data/Settings.json");
    private final Gson gson = new GsonBuilder().setPrettyPrinting().create();
    private Map<String, JsonElement> dataCache;

    public PersistenceManager() {
        load();
    }

    private void load() {
        if (Files.exists(filePath)) {
            try (Reader reader = Files.newBufferedReader(filePath)) {
                Type type = new TypeToken<Map<String, JsonElement>>() {
                }.getType();
                this.dataCache = gson.fromJson(reader, type);
                if (this.dataCache == null) {
                    this.dataCache = new HashMap<>();
                }
            } catch (IOException e) {
                throw new RuntimeException("Failed to load JSON file", e);
            }
        } else {
            this.dataCache = new HashMap<>();
        }
    }

    public <T> void put(String key, T value) {
        dataCache.put(key, gson.toJsonTree(value));
        save();
    }

    public <T> T get(String key, Class<T> type) {
        JsonElement element = dataCache.get(key);
        if (element == null) {
            return type == Boolean.class ? type.cast(false) : null;
        }
        return gson.fromJson(element, type);
    }

    public void remove(String key) {
        dataCache.remove(key);
        save();
    }

    public boolean contains(String key) {
        return dataCache.containsKey(key);
    }

    private void save() {
        try {
            Files.createDirectories(filePath.getParent());

            try (BufferedWriter writer = Files.newBufferedWriter(filePath)) {
                gson.toJson(dataCache, writer);
                writer.flush();
            }
        } catch (IOException e) {
            throw new RuntimeException("Failed to save JSON file", e);
        }
    }
}