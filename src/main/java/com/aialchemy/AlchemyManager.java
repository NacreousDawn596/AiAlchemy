package com.aialchemy;

import net.minecraft.entity.ItemEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;

import java.util.*;
import java.util.concurrent.*;

public class AlchemyManager {
    private static final double COMBINE_DISTANCE = 1.5;
    private static final int COOLDOWN_TICKS = 40; // 2 seconds
    private static final int SCAN_RADIUS = 32; // blocks around each player
    private static final int MAX_JOBS_PER_TICK = 10;
    
    private final CraftCache cache;
    private final OllamaClient ollama;
    private final ItemRegistry itemRegistry;
    private final Set<String> activePairs; // pair locks
    private final Map<UUID, Integer> cooldowns;
    private final ExecutorService executorService;
    private final Queue<CraftJob> pendingJobs;
    
    public AlchemyManager() {
        this.cache = new CraftCache();
        this.itemRegistry = new ItemRegistry();
        this.ollama = new OllamaClient(itemRegistry);
        this.activePairs = ConcurrentHashMap.newKeySet();
        this.cooldowns = new ConcurrentHashMap<>();
        this.executorService = Executors.newFixedThreadPool(2, r -> {
            Thread t = new Thread(r, "AI-Alchemy-Worker");
            t.setDaemon(true);
            return t;
        });
        this.pendingJobs = new ConcurrentLinkedQueue<>();
    }
    
    public void tick(ServerWorld world) {
        // Update cooldowns - FIXED VERSION
        Iterator<Map.Entry<UUID, Integer>> iterator = cooldowns.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<UUID, Integer> entry = iterator.next();
            int newValue = entry.getValue() - 1;
            if (newValue <= 0) {
                iterator.remove();
            } else {
                cooldowns.put(entry.getKey(), newValue);
            }
        }
        
        // Process pending jobs
        processPendingJobs(world);
        
        // Find items near players
        List<ItemEntity> items = findNearbyItems(world);
        
        // Check pairs
        checkPairs(world, items);
    }
    
    private List<ItemEntity> findNearbyItems(ServerWorld world) {
        Set<ItemEntity> items = new HashSet<>();
        
        for (ServerPlayerEntity player : world.getPlayers()) {
            Vec3d playerPos = player.getPos();
            Box box = new Box(playerPos, playerPos).expand(SCAN_RADIUS);
            
            items.addAll(world.getEntitiesByClass(
                ItemEntity.class,
                box,
                entity -> !entity.isRemoved() && entity.isAlive() && !entity.getStack().isEmpty()
            ));
        }
        
        return new ArrayList<>(items);
    }
    
    private void checkPairs(ServerWorld world, List<ItemEntity> items) {
        for (int i = 0; i < items.size(); i++) {
            ItemEntity itemA = items.get(i);
            if (hasCooldown(itemA)) continue;
            
            for (int j = i + 1; j < items.size(); j++) {
                ItemEntity itemB = items.get(j);
                if (hasCooldown(itemB)) continue;
                
                if (isClose(itemA, itemB)) {
                    tryCombineAsync(world, itemA, itemB);
                    break; // One pair per item per tick
                }
            }
        }
    }
    
    private boolean hasCooldown(ItemEntity entity) {
        return cooldowns.containsKey(entity.getUuid());
    }
    
    private boolean isClose(ItemEntity a, ItemEntity b) {
        Vec3d posA = a.getPos();
        Vec3d posB = b.getPos();
        return posA.squaredDistanceTo(posB) < COMBINE_DISTANCE * COMBINE_DISTANCE;
    }
    
    private void tryCombineAsync(ServerWorld world, ItemEntity itemA, ItemEntity itemB) {
        String idA = ItemCombiner.getItemId(itemA);
        String idB = ItemCombiner.getItemId(itemB);
        
        // Create pair key (order-independent)
        String pairKey = makePairKey(idA, idB);
        
        // Check if this pair is already being processed
        if (!activePairs.add(pairKey)) {
            return; // Already processing this combo
        }
        
        UUID uuidA = itemA.getUuid();
        UUID uuidB = itemB.getUuid();
        
        // Check cache first
        String cached = cache.get(idA, idB);
        
        if (cached != null) {
            // Cache hit - execute immediately
            pendingJobs.offer(new CraftJob(uuidA, uuidB, cached));
            activePairs.remove(pairKey);
            addCooldowns(uuidA, uuidB);
        } else {
            // Cache miss - async AI call
            CompletableFuture.supplyAsync(() -> {
                String result = ollama.combineWithRetry(idA, idB);
                return result != null ? result : "minecraft:stick"; // Fallback
            }, executorService)
            .thenAccept(result -> {
                cache.put(idA, idB, result);
                pendingJobs.offer(new CraftJob(uuidA, uuidB, result));
                activePairs.remove(pairKey);
            })
            .exceptionally(ex -> {
                AiAlchemyMod.LOGGER.error("❌ AI request failed", ex);
                activePairs.remove(pairKey);
                return null;
            });
            
            addCooldowns(uuidA, uuidB);
        }
    }
    
    private String makePairKey(String idA, String idB) {
        String[] sorted = {idA, idB};
        Arrays.sort(sorted);
        return sorted[0] + "|" + sorted[1];
    }
    
    private void processPendingJobs(ServerWorld world) {
        CraftJob job;
        int processed = 0;
        
        while ((job = pendingJobs.poll()) != null && processed < MAX_JOBS_PER_TICK) {
            // Resolve entities on main thread
            ItemEntity itemA = findEntityByUuid(world, job.uuidA);
            ItemEntity itemB = findEntityByUuid(world, job.uuidB);
            
            if (itemA != null && itemB != null && !itemA.isRemoved() && !itemB.isRemoved()) {
                ItemCombiner.spawnResult(world, itemA, itemB, job.result);
            }
            
            processed++;
        }
    }
    
    private ItemEntity findEntityByUuid(ServerWorld world, UUID uuid) {
        try {
            var entity = world.getEntity(uuid);
            if (entity instanceof ItemEntity itemEntity) {
                return itemEntity;
            }
        } catch (Exception e) {
            // Entity no longer exists
        }
        return null;
    }
    
    private void addCooldowns(UUID uuidA, UUID uuidB) {
        cooldowns.put(uuidA, COOLDOWN_TICKS);
        cooldowns.put(uuidB, COOLDOWN_TICKS);
    }
    
    public void shutdown() {
        cache.forceSave();
        executorService.shutdown();
        try {
            if (!executorService.awaitTermination(5, TimeUnit.SECONDS)) {
                executorService.shutdownNow();
            }
        } catch (InterruptedException e) {
            executorService.shutdownNow();
            Thread.currentThread().interrupt();
        }
    }
    
    private static class CraftJob {
        final UUID uuidA;
        final UUID uuidB;
        final String result;
        
        CraftJob(UUID uuidA, UUID uuidB, String result) {
            this.uuidA = uuidA;
            this.uuidB = uuidB;
            this.result = result;
        }
    }
}