package com.aialchemy;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class AiAlchemyMod implements ModInitializer {
    public static final String MOD_ID = "aialchemy";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);
    
    private static AlchemyManager alchemyManager;
    
    @Override
    public void onInitialize() {
        LOGGER.info("AI Alchemy Mod initializing...");
        
        alchemyManager = new AlchemyManager();
        
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            server.getWorlds().forEach(world -> {
                alchemyManager.tick(world);
            });
        });
        
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
            LOGGER.info("Shutting down AI Alchemy...");
            alchemyManager.shutdown();
        });
        
        LOGGER.info("AI Alchemy Mod loaded!");
    }
    
    public static AlchemyManager getAlchemyManager() {
        return alchemyManager;
    }
}