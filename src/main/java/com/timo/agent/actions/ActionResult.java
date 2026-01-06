package com.timo.agent.actions;

public enum ActionResult {
    OK,      // Action completed successfully
    RUNNING, // Action still in progress
    FAIL;    // Action failed

    private String failReason;

    public ActionResult withReason(String reason) {
        this.failReason = reason;
        return this;
    }

    public String getFailReason() {
        return failReason;
    }

    public static ActionResult fail(String reason) {
        return FAIL.withReason(reason);
    }
}
