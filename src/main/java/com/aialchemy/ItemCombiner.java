package com.aialchemy;

import net.minecraft.entity.ItemEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Vec3d;

public class ItemCombiner {
    
    public static String getItemId(ItemEntity itemEntity) {
        return Registries.ITEM.getId(itemEntity.getStack().getItem()).toString();
    }
    
    public static boolean isValidItem(String itemId) {
        try {
            Identifier id = Identifier.tryParse(itemId);
            return id != null && Registries.ITEM.containsId(id);
        } catch (Exception e) {
            return false;
        }
    }
    
    public static void spawnResult(ServerWorld world, ItemEntity itemA, ItemEntity itemB, String resultId) {
        try {
            Identifier id = Identifier.tryParse(resultId);
            if (id == null) {
                AiAlchemyMod.LOGGER.warn("Invalid item ID: {}", resultId);
                return;
            }
            
            Item resultItem = Registries.ITEM.get(id);
            
            if (resultItem == null) {
                AiAlchemyMod.LOGGER.warn("Item not found: {}", resultId);
                return;
            }
            
            Vec3d posA = itemA.getPos();
            Vec3d posB = itemB.getPos();
            Vec3d spawnPos = new Vec3d(
                (posA.x + posB.x) / 2,
                (posA.y + posB.y) / 2,
                (posA.z + posB.z) / 2
            );
            
            ItemStack resultStack = new ItemStack(resultItem, 1);
            ItemEntity resultEntity = new ItemEntity(
                world, 
                spawnPos.x, 
                spawnPos.y, 
                spawnPos.z, 
                resultStack
            );
            
            resultEntity.setVelocity(0, 0.2, 0);
            
            itemA.getStack().decrement(1);
            itemB.getStack().decrement(1);
            
            if (itemA.getStack().isEmpty()) itemA.discard();
            if (itemB.getStack().isEmpty()) itemB.discard();
            
            world.spawnEntity(resultEntity);
            
            String idA = getItemId(itemA);
            String idB = getItemId(itemB);
            AiAlchemyMod.LOGGER.info("{} + {} = {}", idA, idB, resultId);
            
        } catch (Exception e) {
            AiAlchemyMod.LOGGER.error("Failed to spawn result", e);
        }
    }
}