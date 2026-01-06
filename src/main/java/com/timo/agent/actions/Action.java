package com.timo.agent.actions;

import com.google.gson.JsonObject;
import com.timo.agent.entity.AgentPlayer;

public interface Action {
    /**
     * Get the action type identifier (e.g., "move_to", "say")
     */
    String getType();

    /**
     * Called once when the action starts
     */
    void start(AgentPlayer agent);

    /**
     * Called every tick while action is running
     * @return OK when done, RUNNING if still working, FAIL on error
     */
    ActionResult tick(AgentPlayer agent);

    /**
     * Called when action is cancelled/interrupted
     */
    void cancel(AgentPlayer agent);

    /**
     * Serialize action to JSON for logging/debugging
     */
    JsonObject toJson();

    /**
     * Get progress (0.0 - 1.0) for status reporting
     */
    default double getProgress() {
        return 0.0;
    }
}
