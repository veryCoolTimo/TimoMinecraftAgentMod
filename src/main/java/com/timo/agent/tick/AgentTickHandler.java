package com.timo.agent.tick;

import com.google.gson.JsonObject;
import com.timo.agent.AgentMod;
import com.timo.agent.brain.BrainClient;
import com.timo.agent.brain.WorldStateBuilder;
import com.timo.agent.entity.AgentPlayer;
import com.timo.agent.entity.AgentPlayerManager;
import com.timo.agent.entity.AgentState;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public class AgentTickHandler {
    private int tickCounter = 0;
    private final BrainClient brainClient;
    private boolean waitingForBrain = false;
    private String pendingCommand = null;
    
    private static final int BRAIN_SYNC_INTERVAL = 40; // 2 seconds
    private static final int HEALTH_CHECK_INTERVAL = 200; // 10 seconds

    public AgentTickHandler() {
        this.brainClient = new BrainClient();
    }

    @SubscribeEvent
    public void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;

        AgentPlayer agent = AgentPlayerManager.get();
        if (agent == null || !agent.isAlive()) return;

        // Tick agent every tick
        agent.tickAgent();

        tickCounter++;
        
        // Health check periodically
        if (tickCounter % HEALTH_CHECK_INTERVAL == 0) {
            brainClient.checkHealth().thenAccept(healthy -> {
                if (!healthy) {
                    AgentMod.LOGGER.debug("Brain service not available");
                }
            });
        }
        
        // Sync with brain when idle and not waiting
        if (tickCounter % BRAIN_SYNC_INTERVAL == 0 && !waitingForBrain) {
            if (shouldRequestBrain(agent)) {
                requestBrain(agent);
            }
        }
    }

    private boolean shouldRequestBrain(AgentPlayer agent) {
        // Request brain when:
        // 1. Agent is idle with no actions
        // 2. Agent has a pending command
        // 3. Agent has a goal but no current action
        
        if (pendingCommand != null) return true;
        if (agent.getState() == AgentState.IDLE && agent.getCurrentGoal() != null) return true;
        
        return false;
    }

    private void requestBrain(AgentPlayer agent) {
        if (!brainClient.isConnected()) {
            // Try to connect first
            brainClient.checkHealth();
            return;
        }

        waitingForBrain = true;
        
        // Build world state
        JsonObject worldState = WorldStateBuilder.build(agent);
        String command = pendingCommand;
        pendingCommand = null;

        AgentMod.LOGGER.debug("Requesting brain decision...");
        
        brainClient.decide(worldState, command).thenAccept(response -> {
            waitingForBrain = false;
            
            if (response.isSuccess() && response.getActions() != null && !response.getActions().isEmpty()) {
                AgentMod.LOGGER.info("Brain returned {} actions", response.getActions().size());
                
                if (response.getThought() != null) {
                    AgentMod.LOGGER.debug("Brain thought: {}", response.getThought());
                }
                
                // Execute actions
                agent.setActions(response.getActions());
            } else if (!response.isSuccess()) {
                AgentMod.LOGGER.warn("Brain error: {}", response.getError());
            }
        });
    }

    /**
     * Queue a command to be sent to brain on next sync
     */
    public void queueCommand(String command) {
        this.pendingCommand = command;
    }

    /**
     * Force immediate brain request
     */
    public void forceRequest(AgentPlayer agent) {
        if (!waitingForBrain) {
            requestBrain(agent);
        }
    }

    public BrainClient getBrainClient() {
        return brainClient;
    }
}
