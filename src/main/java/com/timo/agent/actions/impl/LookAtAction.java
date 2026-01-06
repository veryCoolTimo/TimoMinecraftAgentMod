package com.timo.agent.actions.impl;

import com.google.gson.JsonObject;
import com.timo.agent.actions.Action;
import com.timo.agent.actions.ActionResult;
import com.timo.agent.entity.AgentPlayer;
import net.minecraft.world.phys.Vec3;

public class LookAtAction implements Action {
    private final double targetX;
    private final double targetY;
    private final double targetZ;

    public LookAtAction(double x, double y, double z) {
        this.targetX = x;
        this.targetY = y;
        this.targetZ = z;
    }

    @Override
    public String getType() {
        return "look_at";
    }

    @Override
    public void start(AgentPlayer agent) {
        lookAt(agent);
    }

    private void lookAt(AgentPlayer agent) {
        Vec3 agentPos = agent.getEyePosition();
        double dx = targetX - agentPos.x;
        double dy = targetY - agentPos.y;
        double dz = targetZ - agentPos.z;
        
        double horizontalDist = Math.sqrt(dx * dx + dz * dz);
        float yaw = (float)(Math.atan2(-dx, dz) * (180.0 / Math.PI));
        float pitch = (float)(Math.atan2(-dy, horizontalDist) * (180.0 / Math.PI));
        
        agent.setYRot(yaw);
        agent.setXRot(pitch);
        agent.setYHeadRot(yaw);
    }

    @Override
    public ActionResult tick(AgentPlayer agent) {
        // Look is instant
        return ActionResult.OK;
    }

    @Override
    public void cancel(AgentPlayer agent) {
        // Nothing to cancel
    }

    @Override
    public JsonObject toJson() {
        JsonObject json = new JsonObject();
        json.addProperty("type", getType());
        json.addProperty("x", targetX);
        json.addProperty("y", targetY);
        json.addProperty("z", targetZ);
        return json;
    }

    public static LookAtAction fromJson(JsonObject json) {
        return new LookAtAction(
            json.get("x").getAsDouble(),
            json.get("y").getAsDouble(),
            json.get("z").getAsDouble()
        );
    }
}
