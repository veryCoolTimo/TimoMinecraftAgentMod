package com.timo.agent.actions.impl;

import com.google.gson.JsonObject;
import com.timo.agent.actions.Action;
import com.timo.agent.actions.ActionResult;
import com.timo.agent.entity.AgentPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;

public class EquipAction implements Action {
    private final String itemId;
    private final String slot; // "mainhand", "offhand", "head", "chest", "legs", "feet"
    private boolean done = false;

    public EquipAction(String itemId, String slot) {
        this.itemId = itemId;
        this.slot = slot != null ? slot : "mainhand";
    }

    @Override
    public String getType() {
        return "equip";
    }

    @Override
    public void start(AgentPlayer agent) {}

    @Override
    public ActionResult tick(AgentPlayer agent) {
        if (done) return ActionResult.OK;
        done = true;

        // Find item in inventory
        int foundSlot = -1;
        for (int i = 0; i < agent.getInventory().getContainerSize(); i++) {
            ItemStack stack = agent.getInventory().getItem(i);
            if (!stack.isEmpty()) {
                String stackId = stack.getItem().toString();
                if (stackId.contains(itemId.replace("minecraft:", ""))) {
                    foundSlot = i;
                    break;
                }
            }
        }

        if (foundSlot == -1) {
            return ActionResult.fail("Item " + itemId + " not found in inventory");
        }

        ItemStack itemToEquip = agent.getInventory().getItem(foundSlot);
        
        // Determine target slot
        EquipmentSlot equipSlot = switch (slot.toLowerCase()) {
            case "offhand" -> EquipmentSlot.OFFHAND;
            case "head", "helmet" -> EquipmentSlot.HEAD;
            case "chest", "chestplate" -> EquipmentSlot.CHEST;
            case "legs", "leggings" -> EquipmentSlot.LEGS;
            case "feet", "boots" -> EquipmentSlot.FEET;
            default -> EquipmentSlot.MAINHAND;
        };

        if (equipSlot == EquipmentSlot.MAINHAND) {
            // Move to hotbar slot 0 and select it
            ItemStack current = agent.getInventory().getItem(0);
            agent.getInventory().setItem(0, itemToEquip.copy());
            agent.getInventory().setItem(foundSlot, current);
            agent.getInventory().selected = 0;
        } else {
            // Equip to armor slot
            ItemStack current = agent.getItemBySlot(equipSlot);
            agent.setItemSlot(equipSlot, itemToEquip.copy());
            agent.getInventory().setItem(foundSlot, current);
        }

        return ActionResult.OK;
    }

    @Override
    public void cancel(AgentPlayer agent) {}

    @Override
    public JsonObject toJson() {
        JsonObject json = new JsonObject();
        json.addProperty("type", getType());
        json.addProperty("item", itemId);
        json.addProperty("slot", slot);
        return json;
    }

    public static EquipAction fromJson(JsonObject json) {
        return new EquipAction(
            json.get("item").getAsString(),
            json.has("slot") ? json.get("slot").getAsString() : "mainhand"
        );
    }
}
