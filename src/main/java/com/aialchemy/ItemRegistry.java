package com.aialchemy;

import net.minecraft.item.Item;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;

import java.util.*;
import java.util.stream.Collectors;

public class ItemRegistry {
    private final List<String> allItems;
    private final Map<String, Integer> itemTiers;
    
    public ItemRegistry() {
        this.allItems = new ArrayList<>();
        this.itemTiers = new HashMap<>();
        loadItems();
        calculateTiers();
    }
    
    private void loadItems() {
        for (Identifier id : Registries.ITEM.getIds()) {
            allItems.add(id.toString());
        }
        AiAlchemyMod.LOGGER.info("Loaded {} items", allItems.size());
    }
    
    private void calculateTiers() {
        for (String item : allItems) {
            String name = item.toLowerCase();
            
            if (name.contains("netherite")) {
                itemTiers.put(item, 5);
            } else if (name.contains("diamond")) {
                itemTiers.put(item, 4);
            } else if (name.contains("gold") || name.contains("iron")) {
                itemTiers.put(item, 3);
            } else if (name.contains("stone") || name.contains("leather")) {
                itemTiers.put(item, 2);
            } else if (name.contains("wood") || name.contains("dirt") || name.contains("cobblestone")) {
                itemTiers.put(item, 1);
            } else {
                itemTiers.put(item, 2); // Default tier
            }
        }
    }
    
    public List<String> getAllItems() {
        return new ArrayList<>(allItems);
    }
    
    public int getTier(String itemId) {
        return itemTiers.getOrDefault(itemId, 2);
    }
    
    public int getMaxTier(String itemA, String itemB) {
        return Math.max(getTier(itemA), getTier(itemB));
    }
    
    public List<String> getItemsUpToTier(int maxTier) {
        return allItems.stream()
            .filter(item -> getTier(item) <= maxTier + 1) 
            .collect(Collectors.toList());
    }
}