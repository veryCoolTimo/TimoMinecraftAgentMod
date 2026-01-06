package com.timo.agent.actions.impl;

import com.google.gson.JsonObject;
import com.timo.agent.actions.Action;
import com.timo.agent.actions.ActionResult;
import com.timo.agent.entity.AgentPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

public class BreakBlockAction implements Action {
    private final int x, y, z;
    private int breakProgress = 0;
    private int breakTime = 20; // Default 1 second
    private boolean started = false;

    public BreakBlockAction(int x, int y, int z) {
        this.x = x;
        this.y = y;
        this.z = z;
    }

    @Override
    public String getType() {
        return "break_block";
    }

    @Override
    public void start(AgentPlayer agent) {
        ServerLevel level = (ServerLevel) agent.level();
        BlockPos pos = new BlockPos(x, y, z);
        BlockState state = level.getBlockState(pos);
        
        // Calculate break time based on block hardness
        float hardness = state.getDestroySpeed(level, pos);
        if (hardness < 0) {
            breakTime = -1; // Unbreakable
        } else {
            breakTime = (int) Math.max(1, hardness * 30); // Simplified calculation
        }
        
        breakProgress = 0;
        started = true;
        
        // Look at the block
        agent.lookAt(new net.minecraft.world.phys.Vec3(x + 0.5, y + 0.5, z + 0.5));
    }

    @Override
    public ActionResult tick(AgentPlayer agent) {
        if (!started) {
            start(agent);
        }

        ServerLevel level = (ServerLevel) agent.level();
        BlockPos pos = new BlockPos(x, y, z);
        BlockState state = level.getBlockState(pos);

        // Check if already air
        if (state.isAir()) {
            return ActionResult.OK;
        }

        // Check if unbreakable
        if (breakTime < 0) {
            return ActionResult.fail("Block is unbreakable");
        }

        breakProgress++;

        // Show break animation
        int progress = (int) ((breakProgress / (float) breakTime) * 10);
        level.destroyBlockProgress(agent.getId(), pos, progress);

        // Check if done
        if (breakProgress >= breakTime) {
            // Break the block
            level.destroyBlock(pos, true, agent); // true = drop items
            return ActionResult.OK;
        }

        return ActionResult.RUNNING;
    }

    @Override
    public void cancel(AgentPlayer agent) {
        // Reset break progress visual
        ServerLevel level = (ServerLevel) agent.level();
        BlockPos pos = new BlockPos(x, y, z);
        level.destroyBlockProgress(agent.getId(), pos, -1);
    }

    @Override
    public double getProgress() {
        if (breakTime <= 0) return 0;
        return Math.min(1.0, breakProgress / (double) breakTime);
    }

    @Override
    public JsonObject toJson() {
        JsonObject json = new JsonObject();
        json.addProperty("type", getType());
        json.addProperty("x", x);
        json.addProperty("y", y);
        json.addProperty("z", z);
        return json;
    }

    public static BreakBlockAction fromJson(JsonObject json) {
        return new BreakBlockAction(
            json.get("x").getAsInt(),
            json.get("y").getAsInt(),
            json.get("z").getAsInt()
        );
    }
}
