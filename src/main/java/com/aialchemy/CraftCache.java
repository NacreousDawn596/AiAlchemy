package com.aialchemy;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;

import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

public class CraftCache {
    private static final Path CACHE_FILE = Paths.get("config", "aialchemy_cache.json");
    private final Map<String, String> cache;
    private final Gson gson;
    private final AtomicInteger changesSinceLastSave;
    private static final int SAVE_THRESHOLD = 10;
    private final Timer saveTimer;
    
    public CraftCache() {
        this.cache = new ConcurrentHashMap<>();
        this.gson = new Gson();
        this.changesSinceLastSave = new AtomicInteger(0);
        load();
        
        this.saveTimer = new Timer("AI-Alchemy-Cache-Saver", true);
        saveTimer.scheduleAtFixedRate(new TimerTask() {
            @Override
            public void run() {
                if (changesSinceLastSave.get() > 0) {
                    save();
                }
            }
        }, 30000, 30000);
    }
    
    public String get(String itemA, String itemB) {
        String key = makeKey(itemA, itemB);
        return cache.get(key);
    }
    
    public void put(String itemA, String itemB, String result) {
        String key = makeKey(itemA, itemB);
        cache.put(key, result);
        
        if (changesSinceLastSave.incrementAndGet() >= SAVE_THRESHOLD) {
            save();
        }
    }
    
    private String makeKey(String itemA, String itemB) {
        String[] sorted = {itemA, itemB};
        Arrays.sort(sorted);
        return sorted[0] + "|" + sorted[1];
    }
    
    private void load() {
        try {
            if (Files.exists(CACHE_FILE)) {
                String json = Files.readString(CACHE_FILE);
                Map<String, String> loaded = gson.fromJson(json, new TypeToken<Map<String, String>>(){}.getType());
                if (loaded != null) {
                    cache.putAll(loaded);
                    AiAlchemyMod.LOGGER.info("Loaded {} cached recipes", cache.size());
                }
            }
        } catch (Exception e) {
            AiAlchemyMod.LOGGER.error("Failed to load cache", e);
        }
    }
    
    private synchronized void save() {
        try {
            Files.createDirectories(CACHE_FILE.getParent());
            String json = gson.toJson(cache);
            Files.writeString(CACHE_FILE, json);
            int changes = changesSinceLastSave.getAndSet(0);
            AiAlchemyMod.LOGGER.info("Saved {} recipes ({} new)", cache.size(), changes);
        } catch (Exception e) {
            AiAlchemyMod.LOGGER.error("Failed to save cache", e);
        }
    }
    
    public void forceSave() {
        saveTimer.cancel();
        if (changesSinceLastSave.get() > 0) {
            save();
        }
    }
}