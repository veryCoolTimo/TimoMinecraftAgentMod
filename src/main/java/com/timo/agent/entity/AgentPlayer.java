package com.timo.agent.entity;

import com.mojang.authlib.GameProfile;
import com.timo.agent.AgentMod;
import com.timo.agent.actions.Action;
import com.timo.agent.actions.ActionResult;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.FakePlayer;

import java.util.LinkedList;
import java.util.Queue;
import java.util.UUID;

public class AgentPlayer extends FakePlayer {
    public static final String AGENT_NAME = "TimoAgent";
    public static final UUID AGENT_UUID = UUID.nameUUIDFromBytes(AGENT_NAME.getBytes());

    private final Queue<Action> actionQueue = new LinkedList<>();
    private Action currentAction = null;
    private AgentState state = AgentState.IDLE;
    private String lastError = null;
    private String currentGoal = null;
    
    // Movement target for simple pathfinding
    private Vec3 moveTarget = null;
    private double moveSpeed = 0.2;

    public AgentPlayer(ServerLevel level) {
        super(level, new GameProfile(AGENT_UUID, AGENT_NAME));
        this.setCustomName(Component.literal(AGENT_NAME));
        this.setCustomNameVisible(true);
    }

    /**
     * Main tick - called every server tick
     */
    public void tickAgent() {
        // Handle movement
        if (moveTarget != null) {
            moveTowardsTarget();
        }
        
        // Process current action
        if (currentAction != null) {
            state = AgentState.RUNNING;
            ActionResult result = currentAction.tick(this);
            
            switch (result) {
                case OK:
                    AgentMod.LOGGER.debug("Action {} completed", currentAction.getType());
                    currentAction = null;
                    startNextAction();
                    break;
                case RUNNING:
                    // Continue
                    break;
                case FAIL:
                    AgentMod.LOGGER.warn("Action {} failed: {}", 
                        currentAction.getType(), result.getFailReason());
                    lastError = result.getFailReason();
                    state = AgentState.ERROR;
                    currentAction = null;
                    startNextAction();
                    break;
            }
        } else if (!actionQueue.isEmpty()) {
            startNextAction();
        } else {
            state = AgentState.IDLE;
        }
    }
    
    /**
     * Simple movement towards target
     */
    private void moveTowardsTarget() {
        if (moveTarget == null) return;
        
        Vec3 currentPos = this.position();
        Vec3 direction = moveTarget.subtract(currentPos);
        double distance = direction.horizontalDistance();
        
        if (distance < 0.5) {
            // Arrived
            moveTarget = null;
            this.setDeltaMovement(Vec3.ZERO);
            return;
        }
        
        // Normalize and scale by speed
        Vec3 velocity = direction.normalize().scale(moveSpeed);
        
        // Check if we need to jump (block in front)
        if (this.horizontalCollision && this.onGround()) {
            velocity = velocity.add(0, 0.4, 0); // Jump
        }
        
        this.setDeltaMovement(velocity.x, this.getDeltaMovement().y - 0.08, velocity.z);
        
        // Look at target
        lookAt(moveTarget);
        
        // Move the entity
        this.move(net.minecraft.world.entity.MoverType.SELF, this.getDeltaMovement());
    }
    
    /**
     * Set movement target
     */
    public void setMoveTarget(Vec3 target) {
        this.moveTarget = target;
    }
    
    /**
     * Check if moving
     */
    public boolean isMoving() {
        return moveTarget != null;
    }
    
    /**
     * Stop movement
     */
    public void stopMoving() {
        this.moveTarget = null;
        this.setDeltaMovement(Vec3.ZERO);
    }
    
    /**
     * Get movement target
     */
    public Vec3 getMoveTarget() {
        return moveTarget;
    }

    private void startNextAction() {
        if (!actionQueue.isEmpty()) {
            currentAction = actionQueue.poll();
            AgentMod.LOGGER.debug("Starting action: {}", currentAction.getType());
            currentAction.start(this);
            state = AgentState.RUNNING;
        } else {
            state = AgentState.IDLE;
        }
    }

    /**
     * Add action to queue
     */
    public void queueAction(Action action) {
        actionQueue.offer(action);
        if (currentAction == null) {
            startNextAction();
        }
    }

    /**
     * Clear queue and set new actions (interrupt mode)
     */
    public void setActions(Iterable<Action> actions) {
        // Cancel current action
        if (currentAction != null) {
            currentAction.cancel(this);
            currentAction = null;
        }
        // Clear queue
        actionQueue.clear();
        stopMoving();
        // Add new actions
        for (Action action : actions) {
            actionQueue.offer(action);
        }
        // Start first action
        startNextAction();
    }

    /**
     * Stop everything
     */
    public void stopAll() {
        if (currentAction != null) {
            currentAction.cancel(this);
            currentAction = null;
        }
        actionQueue.clear();
        stopMoving();
        state = AgentState.IDLE;
    }
    
    /**
     * Look at position
     */
    public void lookAt(Vec3 target) {
        Vec3 eyePos = this.getEyePosition();
        double dx = target.x - eyePos.x;
        double dy = target.y - eyePos.y;
        double dz = target.z - eyePos.z;
        
        double horizontalDist = Math.sqrt(dx * dx + dz * dz);
        float yaw = (float)(Math.atan2(-dx, dz) * (180.0 / Math.PI));
        float pitch = (float)(Math.atan2(-dy, horizontalDist) * (180.0 / Math.PI));
        
        this.setYRot(yaw);
        this.setXRot(pitch);
        this.setYHeadRot(yaw);
    }

    // Getters
    public AgentState getState() { return state; }
    public Action getCurrentAction() { return currentAction; }
    public Queue<Action> getActionQueue() { return actionQueue; }
    public String getLastError() { return lastError; }
    public String getCurrentGoal() { return currentGoal; }
    public void setCurrentGoal(String goal) { this.currentGoal = goal; }

    /**
     * Say message in chat
     */
    public void say(String message) {
        if (this.level() instanceof ServerLevel serverLevel) {
            Component chatMessage = Component.literal("<" + AGENT_NAME + "> " + message);
            serverLevel.getServer().getPlayerList().broadcastSystemMessage(chatMessage, false);
        }
    }
}
