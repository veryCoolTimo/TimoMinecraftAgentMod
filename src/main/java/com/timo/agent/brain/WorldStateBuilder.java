package com.timo.agent.brain;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.timo.agent.entity.AgentPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.List;

public class WorldStateBuilder {
    private static final int SCAN_RADIUS = 16;
    private static final int PLAYER_SCAN_RADIUS = 32;

    public static JsonObject build(AgentPlayer agent) {
        JsonObject state = new JsonObject();
        ServerLevel level = (ServerLevel) agent.level();
        
        state.addProperty("timestamp", System.currentTimeMillis());
        
        // Agent info
        state.add("agent", buildAgentInfo(agent));
        
        // Current action
        state.add("current_action", buildCurrentAction(agent));
        
        // Nearby players
        state.add("nearby_players", buildNearbyPlayers(agent, level));
        
        // Nearby entities (mobs)
        state.add("nearby_entities", buildNearbyEntities(agent, level));
        
        // Nearby items
        state.add("nearby_items", buildNearbyItems(agent, level));
        
        // Important blocks nearby
        state.add("nearby_blocks", buildNearbyBlocks(agent, level));
        
        return state;
    }

    private static JsonObject buildAgentInfo(AgentPlayer agent) {
        JsonObject info = new JsonObject();
        
        // Position
        JsonObject position = new JsonObject();
        position.addProperty("x", Math.round(agent.getX() * 10) / 10.0);
        position.addProperty("y", Math.round(agent.getY() * 10) / 10.0);
        position.addProperty("z", Math.round(agent.getZ() * 10) / 10.0);
        info.add("position", position);
        
        // Rotation
        JsonObject rotation = new JsonObject();
        rotation.addProperty("yaw", Math.round(agent.getYRot()));
        rotation.addProperty("pitch", Math.round(agent.getXRot()));
        info.add("rotation", rotation);
        
        // Health and food
        info.addProperty("health", agent.getHealth());
        info.addProperty("max_health", agent.getMaxHealth());
        info.addProperty("food", agent.getFoodData().getFoodLevel());
        
        // State
        info.addProperty("state", agent.getState().name());
        info.addProperty("goal", agent.getCurrentGoal());
        
        // Inventory summary
        info.add("inventory", buildInventory(agent));
        
        // Held item
        ItemStack held = agent.getMainHandItem();
        info.addProperty("held_item", held.isEmpty() ? "empty" : held.getItem().toString());
        
        return info;
    }

    private static JsonArray buildInventory(AgentPlayer agent) {
        JsonArray inventory = new JsonArray();
        for (int i = 0; i < agent.getInventory().getContainerSize(); i++) {
            ItemStack stack = agent.getInventory().getItem(i);
            if (!stack.isEmpty()) {
                JsonObject item = new JsonObject();
                item.addProperty("slot", i);
                item.addProperty("item", stack.getItem().toString());
                item.addProperty("count", stack.getCount());
                inventory.add(item);
            }
        }
        return inventory;
    }

    private static JsonObject buildCurrentAction(AgentPlayer agent) {
        JsonObject action = new JsonObject();
        if (agent.getCurrentAction() != null) {
            action.addProperty("type", agent.getCurrentAction().getType());
            action.addProperty("progress", agent.getCurrentAction().getProgress());
        } else {
            action.addProperty("type", "none");
        }
        action.addProperty("queue_size", agent.getActionQueue().size());
        return action;
    }

    private static JsonArray buildNearbyPlayers(AgentPlayer agent, ServerLevel level) {
        JsonArray players = new JsonArray();
        Vec3 agentPos = agent.position();
        
        for (ServerPlayer player : level.players()) {
            if (player.getUUID().equals(agent.getUUID())) continue;
            
            double distance = player.position().distanceTo(agentPos);
            if (distance <= PLAYER_SCAN_RADIUS) {
                JsonObject p = new JsonObject();
                p.addProperty("name", player.getName().getString());
                p.addProperty("x", Math.round(player.getX() * 10) / 10.0);
                p.addProperty("y", Math.round(player.getY() * 10) / 10.0);
                p.addProperty("z", Math.round(player.getZ() * 10) / 10.0);
                p.addProperty("distance", Math.round(distance * 10) / 10.0);
                players.add(p);
            }
        }
        return players;
    }

    private static JsonArray buildNearbyEntities(AgentPlayer agent, ServerLevel level) {
        JsonArray entities = new JsonArray();
        Vec3 agentPos = agent.position();
        AABB searchBox = new AABB(agentPos.add(-SCAN_RADIUS, -SCAN_RADIUS, -SCAN_RADIUS),
                                   agentPos.add(SCAN_RADIUS, SCAN_RADIUS, SCAN_RADIUS));
        
        List<Entity> nearbyEntities = level.getEntities(agent, searchBox, 
            e -> e instanceof Mob || e instanceof LivingEntity);
        
        for (Entity entity : nearbyEntities) {
            if (entity.getUUID().equals(agent.getUUID())) continue;
            if (entity instanceof ServerPlayer) continue; // Players handled separately
            
            double distance = entity.position().distanceTo(agentPos);
            JsonObject e = new JsonObject();
            e.addProperty("type", entity.getType().toString());
            e.addProperty("x", Math.round(entity.getX() * 10) / 10.0);
            e.addProperty("y", Math.round(entity.getY() * 10) / 10.0);
            e.addProperty("z", Math.round(entity.getZ() * 10) / 10.0);
            e.addProperty("distance", Math.round(distance * 10) / 10.0);
            
            if (entity instanceof LivingEntity living) {
                e.addProperty("health", living.getHealth());
            }
            
            entities.add(e);
            
            if (entities.size() >= 10) break; // Limit
        }
        return entities;
    }

    private static JsonArray buildNearbyItems(AgentPlayer agent, ServerLevel level) {
        JsonArray items = new JsonArray();
        Vec3 agentPos = agent.position();
        AABB searchBox = new AABB(agentPos.add(-SCAN_RADIUS, -4, -SCAN_RADIUS),
                                   agentPos.add(SCAN_RADIUS, 4, SCAN_RADIUS));
        
        List<ItemEntity> nearbyItems = level.getEntitiesOfClass(ItemEntity.class, searchBox);
        
        for (ItemEntity itemEntity : nearbyItems) {
            double distance = itemEntity.position().distanceTo(agentPos);
            JsonObject item = new JsonObject();
            item.addProperty("item", itemEntity.getItem().getItem().toString());
            item.addProperty("count", itemEntity.getItem().getCount());
            item.addProperty("x", Math.round(itemEntity.getX()));
            item.addProperty("y", Math.round(itemEntity.getY()));
            item.addProperty("z", Math.round(itemEntity.getZ()));
            item.addProperty("distance", Math.round(distance * 10) / 10.0);
            items.add(item);
            
            if (items.size() >= 10) break;
        }
        return items;
    }

    private static JsonObject buildNearbyBlocks(AgentPlayer agent, ServerLevel level) {
        JsonObject blocks = new JsonObject();
        BlockPos agentPos = agent.blockPosition();
        
        // Ground block
        BlockState ground = level.getBlockState(agentPos.below());
        blocks.addProperty("ground", ground.getBlock().toString());
        
        // Important blocks nearby (chests, furnaces, crafting tables, ores)
        JsonArray important = new JsonArray();
        int scanRadius = 8;
        
        for (int x = -scanRadius; x <= scanRadius; x++) {
            for (int y = -4; y <= 4; y++) {
                for (int z = -scanRadius; z <= scanRadius; z++) {
                    BlockPos pos = agentPos.offset(x, y, z);
                    BlockState state = level.getBlockState(pos);
                    Block block = state.getBlock();
                    
                    if (isImportantBlock(block)) {
                        JsonObject b = new JsonObject();
                        b.addProperty("block", block.toString());
                        b.addProperty("x", pos.getX());
                        b.addProperty("y", pos.getY());
                        b.addProperty("z", pos.getZ());
                        important.add(b);
                        
                        if (important.size() >= 20) break;
                    }
                }
                if (important.size() >= 20) break;
            }
            if (important.size() >= 20) break;
        }
        
        blocks.add("important", important);
        return blocks;
    }

    private static boolean isImportantBlock(Block block) {
        return block == Blocks.CHEST ||
               block == Blocks.TRAPPED_CHEST ||
               block == Blocks.ENDER_CHEST ||
               block == Blocks.FURNACE ||
               block == Blocks.BLAST_FURNACE ||
               block == Blocks.SMOKER ||
               block == Blocks.CRAFTING_TABLE ||
               block == Blocks.SMITHING_TABLE ||
               block == Blocks.ANVIL ||
               block == Blocks.ENCHANTING_TABLE ||
               block == Blocks.BREWING_STAND ||
               block == Blocks.DIAMOND_ORE ||
               block == Blocks.DEEPSLATE_DIAMOND_ORE ||
               block == Blocks.IRON_ORE ||
               block == Blocks.DEEPSLATE_IRON_ORE ||
               block == Blocks.GOLD_ORE ||
               block == Blocks.DEEPSLATE_GOLD_ORE ||
               block == Blocks.COAL_ORE ||
               block == Blocks.DEEPSLATE_COAL_ORE;
    }
}
