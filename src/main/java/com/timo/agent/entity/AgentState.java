package com.timo.agent.entity;

public enum AgentState {
    IDLE,       // Waiting for commands
    RUNNING,    // Executing an action
    STUCK,      // Cannot complete current action
    ERROR       // Something went wrong
}
