package com.timo.agent.actions.impl;

import com.google.gson.JsonObject;
import com.timo.agent.actions.Action;
import com.timo.agent.actions.ActionResult;
import com.timo.agent.entity.AgentPlayer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

public class FollowAction implements Action {
    private final String targetName;
    private final double followDistance;
    private int tickCounter = 0;
    private static final int REPATH_INTERVAL = 10; // Re-target every 0.5 seconds

    public FollowAction(String targetName, double distance) {
        this.targetName = targetName;
        this.followDistance = distance;
    }

    @Override
    public String getType() {
        return "follow";
    }

    @Override
    public void start(AgentPlayer agent) {
        // Initial targeting happens in tick
    }

    @Override
    public ActionResult tick(AgentPlayer agent) {
        if (!(agent.level() instanceof ServerLevel level)) {
            return ActionResult.fail("Invalid level");
        }

        // Find target player
        ServerPlayer target = level.getServer().getPlayerList().getPlayerByName(targetName);
        if (target == null) {
            return ActionResult.fail("Player " + targetName + " not found");
        }

        Vec3 agentPos = agent.position();
        Vec3 targetPos = target.position();
        double distance = agentPos.distanceTo(targetPos);

        // If close enough, stop
        if (distance <= followDistance) {
            agent.stopMoving();
            // Look at target
            agent.lookAt(target.getEyePosition());
        } else {
            // Re-target periodically
            if (tickCounter % REPATH_INTERVAL == 0 || !agent.isMoving()) {
                agent.setMoveTarget(targetPos);
            }
        }

        tickCounter++;
        
        // Follow is continuous - never returns OK on its own
        return ActionResult.RUNNING;
    }

    @Override
    public void cancel(AgentPlayer agent) {
        agent.stopMoving();
    }

    @Override
    public JsonObject toJson() {
        JsonObject json = new JsonObject();
        json.addProperty("type", getType());
        json.addProperty("target", targetName);
        json.addProperty("distance", followDistance);
        return json;
    }

    public static FollowAction fromJson(JsonObject json) {
        return new FollowAction(
            json.get("target").getAsString(),
            json.has("distance") ? json.get("distance").getAsDouble() : 3.0
        );
    }
}
