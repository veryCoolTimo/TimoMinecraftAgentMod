package com.timo.agent.actions.impl;

import com.google.gson.JsonObject;
import com.timo.agent.actions.Action;
import com.timo.agent.actions.ActionResult;
import com.timo.agent.entity.AgentPlayer;

public class SayAction implements Action {
    private final String message;

    public SayAction(String message) {
        this.message = message;
    }

    @Override
    public String getType() {
        return "say";
    }

    @Override
    public void start(AgentPlayer agent) {
        agent.say(message);
    }

    @Override
    public ActionResult tick(AgentPlayer agent) {
        // Say is instant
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
        json.addProperty("message", message);
        return json;
    }

    @Override
    public double getProgress() {
        return 1.0;
    }

    public static SayAction fromJson(JsonObject json) {
        return new SayAction(json.get("text").getAsString());
    }
}
