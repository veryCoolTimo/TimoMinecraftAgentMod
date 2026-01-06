package com.timo.agent.actions.impl;

import com.google.gson.JsonObject;
import com.timo.agent.actions.Action;
import com.timo.agent.actions.ActionResult;
import com.timo.agent.entity.AgentPlayer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.UUID;

public class AttackAction implements Action {
    private final String targetType; // entity type like "zombie" or "any"
    private final UUID targetUUID;   // specific entity UUID (optional)
    private final double range;
    
    private LivingEntity target = null;
    private int attackCooldown = 0;
    private int maxAttempts = 100; // 5 seconds max
    private int attempts = 0;

    public AttackAction(String targetType, UUID targetUUID, double range) {
        this.targetType = targetType;
        this.targetUUID = targetUUID;
        this.range = range > 0 ? range : 16.0;
    }

    @Override
    public String getType() {
        return "attack";
    }

    @Override
    public void start(AgentPlayer agent) {
        findTarget(agent);
    }

    private void findTarget(AgentPlayer agent) {
        ServerLevel level = (ServerLevel) agent.level();
        Vec3 pos = agent.position();
        AABB searchBox = new AABB(pos.add(-range, -range, -range), pos.add(range, range, range));

        List<Entity> entities = level.getEntities(agent, searchBox, e -> {
            if (!(e instanceof LivingEntity living)) return false;
            if (!living.isAlive()) return false;
            
            // If specific UUID provided
            if (targetUUID != null) {
                return e.getUUID().equals(targetUUID);
            }
            
            // If type specified
            if (targetType != null && !targetType.equals("any")) {
                String entityType = e.getType().toString().toLowerCase();
                return entityType.contains(targetType.toLowerCase());
            }
            
            // Default: attack hostile mobs
            return e instanceof Mob mob && mob.isAggressive();
        });

        if (!entities.isEmpty()) {
            // Find closest
            target = (LivingEntity) entities.stream()
                .min((a, b) -> Double.compare(
                    a.position().distanceToSqr(pos),
                    b.position().distanceToSqr(pos)))
                .orElse(null);
        }
    }

    @Override
    public ActionResult tick(AgentPlayer agent) {
        attempts++;
        if (attempts > maxAttempts) {
            return ActionResult.fail("Attack timeout");
        }

        // Refresh target if dead or gone
        if (target == null || !target.isAlive()) {
            findTarget(agent);
            if (target == null) {
                return ActionResult.fail("No valid target found");
            }
        }

        // Check if target is dead
        if (target.isDeadOrDying()) {
            return ActionResult.OK; // Success!
        }

        double distance = agent.position().distanceTo(target.position());

        // Move closer if needed
        if (distance > 3.0) {
            agent.setMoveTarget(target.position());
        } else {
            agent.stopMoving();
        }

        // Look at target
        agent.lookAt(target.getEyePosition());

        // Attack if in range and cooldown ready
        if (distance <= 3.5 && attackCooldown <= 0) {
            agent.attack(target);
            attackCooldown = 20; // 1 second cooldown
        }

        if (attackCooldown > 0) {
            attackCooldown--;
        }

        return ActionResult.RUNNING;
    }

    @Override
    public void cancel(AgentPlayer agent) {
        agent.stopMoving();
        target = null;
    }

    @Override
    public JsonObject toJson() {
        JsonObject json = new JsonObject();
        json.addProperty("type", getType());
        json.addProperty("target_type", targetType);
        json.addProperty("range", range);
        return json;
    }

    public static AttackAction fromJson(JsonObject json) {
        String targetType = json.has("target_type") ? json.get("target_type").getAsString() : "any";
        UUID uuid = json.has("target_uuid") ? UUID.fromString(json.get("target_uuid").getAsString()) : null;
        double range = json.has("range") ? json.get("range").getAsDouble() : 16.0;
        return new AttackAction(targetType, uuid, range);
    }
}
