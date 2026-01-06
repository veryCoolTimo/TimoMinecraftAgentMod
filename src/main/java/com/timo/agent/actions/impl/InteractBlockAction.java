package com.timo.agent.actions.impl;

import com.google.gson.JsonObject;
import com.timo.agent.actions.Action;
import com.timo.agent.actions.ActionResult;
import com.timo.agent.entity.AgentPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

public class InteractBlockAction implements Action {
    private final int x, y, z;
    private boolean done = false;

    public InteractBlockAction(int x, int y, int z) {
        this.x = x;
        this.y = y;
        this.z = z;
    }

    @Override
    public String getType() {
        return "interact_block";
    }

    @Override
    public void start(AgentPlayer agent) {
        // Look at the block
        agent.lookAt(new Vec3(x + 0.5, y + 0.5, z + 0.5));
    }

    @Override
    public ActionResult tick(AgentPlayer agent) {
        if (done) return ActionResult.OK;
        done = true;

        ServerLevel level = (ServerLevel) agent.level();
        BlockPos pos = new BlockPos(x, y, z);
        BlockState state = level.getBlockState(pos);

        if (state.isAir()) {
            return ActionResult.fail("No block at position");
        }

        // Create hit result
        Vec3 hitVec = new Vec3(x + 0.5, y + 0.5, z + 0.5);
        BlockHitResult hitResult = new BlockHitResult(hitVec, Direction.UP, pos, false);

        // Try to interact
        InteractionResult result = state.use(level, agent, InteractionHand.MAIN_HAND, hitResult);

        if (result.consumesAction()) {
            return ActionResult.OK;
        } else {
            return ActionResult.fail("Cannot interact with this block");
        }
    }

    @Override
    public void cancel(AgentPlayer agent) {}

    @Override
    public JsonObject toJson() {
        JsonObject json = new JsonObject();
        json.addProperty("type", getType());
        json.addProperty("x", x);
        json.addProperty("y", y);
        json.addProperty("z", z);
        return json;
    }

    public static InteractBlockAction fromJson(JsonObject json) {
        return new InteractBlockAction(
            json.get("x").getAsInt(),
            json.get("y").getAsInt(),
            json.get("z").getAsInt()
        );
    }
}
