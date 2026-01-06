package com.timo.agent.actions.impl;

import com.google.gson.JsonObject;
import com.timo.agent.actions.Action;
import com.timo.agent.actions.ActionResult;
import com.timo.agent.entity.AgentPlayer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.List;

public class PickupItemAction implements Action {
    private final String itemFilter; // e.g., "diamond", "iron_ore", or null for any
    private final double range;
    
    private ItemEntity targetItem = null;
    private int attempts = 0;
    private static final int MAX_ATTEMPTS = 200; // 10 seconds

    public PickupItemAction(String itemFilter, double range) {
        this.itemFilter = itemFilter;
        this.range = range > 0 ? range : 16.0;
    }

    @Override
    public String getType() {
        return "pickup_item";
    }

    @Override
    public void start(AgentPlayer agent) {
        findItem(agent);
    }

    private void findItem(AgentPlayer agent) {
        ServerLevel level = (ServerLevel) agent.level();
        Vec3 pos = agent.position();
        AABB searchBox = new AABB(pos.add(-range, -4, -range), pos.add(range, 4, range));

        List<ItemEntity> items = level.getEntitiesOfClass(ItemEntity.class, searchBox, item -> {
            if (!item.isAlive()) return false;
            if (itemFilter == null || itemFilter.isEmpty() || itemFilter.equals("any")) {
                return true;
            }
            String itemName = item.getItem().getItem().toString().toLowerCase();
            return itemName.contains(itemFilter.toLowerCase());
        });

        if (!items.isEmpty()) {
            // Find closest
            targetItem = items.stream()
                .min((a, b) -> Double.compare(
                    a.position().distanceToSqr(pos),
                    b.position().distanceToSqr(pos)))
                .orElse(null);
        }
    }

    @Override
    public ActionResult tick(AgentPlayer agent) {
        attempts++;
        if (attempts > MAX_ATTEMPTS) {
            return ActionResult.fail("Pickup timeout");
        }

        // Check if item still exists
        if (targetItem == null || !targetItem.isAlive()) {
            findItem(agent);
            if (targetItem == null) {
                return ActionResult.fail("No items to pick up");
            }
        }

        Vec3 itemPos = targetItem.position();
        double distance = agent.position().distanceTo(itemPos);

        // Move to item if far
        if (distance > 1.5) {
            agent.setMoveTarget(itemPos);
            return ActionResult.RUNNING;
        }

        // Close enough - pick up
        agent.stopMoving();
        
        // Try to add to inventory
        if (agent.getInventory().add(targetItem.getItem().copy())) {
            targetItem.discard();
            return ActionResult.OK;
        } else {
            return ActionResult.fail("Inventory full");
        }
    }

    @Override
    public void cancel(AgentPlayer agent) {
        agent.stopMoving();
    }

    @Override
    public JsonObject toJson() {
        JsonObject json = new JsonObject();
        json.addProperty("type", getType());
        json.addProperty("item", itemFilter);
        json.addProperty("range", range);
        return json;
    }

    public static PickupItemAction fromJson(JsonObject json) {
        return new PickupItemAction(
            json.has("item") ? json.get("item").getAsString() : null,
            json.has("range") ? json.get("range").getAsDouble() : 16.0
        );
    }
}
