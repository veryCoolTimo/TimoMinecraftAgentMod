package com.timo.agent.actions;

import com.google.gson.JsonObject;
import com.timo.agent.AgentMod;
import com.timo.agent.actions.impl.*;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Function;

public class ActionRegistry {
    private static final Map<String, Function<JsonObject, Action>> factories = new HashMap<>();

    static {
        // Basic actions
        register("say", SayAction::fromJson);
        register("stop", json -> new StopAction());
        register("move_to", MoveToAction::fromJson);
        register("look_at", LookAtAction::fromJson);
        register("follow", FollowAction::fromJson);
        
        // Block actions
        register("place_block", PlaceBlockAction::fromJson);
        register("break_block", BreakBlockAction::fromJson);
        register("interact_block", InteractBlockAction::fromJson);
        
        // Item actions
        register("equip", EquipAction::fromJson);
        register("pickup_item", PickupItemAction::fromJson);
        
        // Combat
        register("attack", AttackAction::fromJson);
    }

    public static void register(String type, Function<JsonObject, Action> factory) {
        factories.put(type, factory);
        AgentMod.LOGGER.debug("Registered action type: {}", type);
    }

    public static Action fromJson(JsonObject json) {
        if (!json.has("type")) {
            AgentMod.LOGGER.warn("Action JSON missing 'type' field");
            return null;
        }
        
        String type = json.get("type").getAsString();
        Function<JsonObject, Action> factory = factories.get(type);
        
        if (factory == null) {
            AgentMod.LOGGER.warn("Unknown action type: {}", type);
            return null;
        }

        try {
            return factory.apply(json);
        } catch (Exception e) {
            AgentMod.LOGGER.error("Failed to parse action {}: {}", type, e.getMessage());
            return null;
        }
    }

    public static boolean isValidType(String type) {
        return factories.containsKey(type);
    }
    
    public static String[] getAvailableTypes() {
        return factories.keySet().toArray(new String[0]);
    }
}
