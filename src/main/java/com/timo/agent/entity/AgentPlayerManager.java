package com.timo.agent.entity;

import com.timo.agent.AgentMod;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;

public class AgentPlayerManager {
    private static AgentPlayer agent = null;
    private static ServerLevel currentLevel = null;

    /**
     * Spawn the agent at position
     */
    public static AgentPlayer spawn(ServerLevel level, Vec3 position) {
        if (agent != null) {
            despawn();
        }

        agent = new AgentPlayer(level);
        agent.setPos(position);
        agent.setGameMode(GameType.SURVIVAL);
        
        // Add to world
        level.addFreshEntity(agent);
        currentLevel = level;
        
        AgentMod.LOGGER.info("TimoAgent spawned at {} {} {}", 
            position.x, position.y, position.z);
        
        return agent;
    }

    /**
     * Spawn at block position
     */
    public static AgentPlayer spawn(ServerLevel level, BlockPos pos) {
        return spawn(level, new Vec3(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5));
    }

    /**
     * Remove the agent from world
     */
    public static void despawn() {
        if (agent != null) {
            agent.stopAll();
            agent.discard();
            AgentMod.LOGGER.info("TimoAgent despawned");
            agent = null;
            currentLevel = null;
        }
    }

    /**
     * Get the agent instance (may be null)
     */
    @Nullable
    public static AgentPlayer get() {
        return agent;
    }

    /**
     * Check if agent exists
     */
    public static boolean exists() {
        return agent != null && agent.isAlive();
    }

    /**
     * Get current level
     */
    @Nullable
    public static ServerLevel getLevel() {
        return currentLevel;
    }

    /**
     * Called on server stop to cleanup
     */
    public static void cleanup() {
        despawn();
    }
}
