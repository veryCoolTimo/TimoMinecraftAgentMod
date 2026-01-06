package com.timo.agent.actions.impl;

import com.google.gson.JsonObject;
import com.timo.agent.actions.Action;
import com.timo.agent.actions.ActionResult;
import com.timo.agent.entity.AgentPlayer;

public class StopAction implements Action {
    @Override
    public String getType() {
        return "stop";
    }

    @Override
    public void start(AgentPlayer agent) {
        agent.stopAll();
    }

    @Override
    public ActionResult tick(AgentPlayer agent) {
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
        return json;
    }
}
