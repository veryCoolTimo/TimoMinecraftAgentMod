package com.timo.agent.actions.impl;

import com.google.gson.JsonObject;
import com.timo.agent.actions.Action;
import com.timo.agent.actions.ActionResult;
import com.timo.agent.entity.AgentPlayer;
import net.minecraft.world.phys.Vec3;

public class MoveToAction implements Action {
    private final double targetX;
    private final double targetY;
    private final double targetZ;
    private final double radius;
    
    private Vec3 startPos;
    private double totalDistance;
    private int stuckTicks = 0;
    private Vec3 lastPos;
    private static final int MAX_STUCK_TICKS = 60; // 3 seconds

    public MoveToAction(double x, double y, double z, double radius) {
        this.targetX = x;
        this.targetY = y;
        this.targetZ = z;
        this.radius = radius;
    }

    @Override
    public String getType() {
        return "move_to";
    }

    @Override
    public void start(AgentPlayer agent) {
        startPos = agent.position();
        lastPos = startPos;
        totalDistance = startPos.distanceTo(new Vec3(targetX, targetY, targetZ));
        
        // Set movement target
        agent.setMoveTarget(new Vec3(targetX, targetY, targetZ));
    }

    @Override
    public ActionResult tick(AgentPlayer agent) {
        Vec3 currentPos = agent.position();
        Vec3 target = new Vec3(targetX, targetY, targetZ);
        double distance = currentPos.distanceTo(target);

        // Check if arrived
        if (distance <= radius) {
            agent.stopMoving();
            return ActionResult.OK;
        }

        // Check if stuck
        if (currentPos.distanceToSqr(lastPos) < 0.01) {
            stuckTicks++;
            if (stuckTicks > MAX_STUCK_TICKS) {
                agent.stopMoving();
                return ActionResult.fail("Stuck - cannot reach destination");
            }
        } else {
            stuckTicks = 0;
        }
        lastPos = currentPos;

        // Re-set target if needed
        if (!agent.isMoving()) {
            agent.setMoveTarget(target);
        }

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
        json.addProperty("x", targetX);
        json.addProperty("y", targetY);
        json.addProperty("z", targetZ);
        json.addProperty("radius", radius);
        return json;
    }

    @Override
    public double getProgress() {
        if (totalDistance <= 0) return 1.0;
        if (lastPos == null) return 0.0;
        double remaining = lastPos.distanceTo(new Vec3(targetX, targetY, targetZ));
        return Math.max(0, Math.min(1, 1.0 - (remaining / totalDistance)));
    }

    public static MoveToAction fromJson(JsonObject json) {
        return new MoveToAction(
            json.get("x").getAsDouble(),
            json.get("y").getAsDouble(),
            json.get("z").getAsDouble(),
            json.has("radius") ? json.get("radius").getAsDouble() : 1.0
        );
    }
}
