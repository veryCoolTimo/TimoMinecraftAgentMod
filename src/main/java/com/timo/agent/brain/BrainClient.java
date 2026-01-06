package com.timo.agent.brain;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.timo.agent.AgentMod;
import com.timo.agent.actions.Action;
import com.timo.agent.actions.ActionRegistry;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;

public class BrainClient {
    private static final String DEFAULT_BRAIN_URL = "http://127.0.0.1:8765";
    private static final Duration TIMEOUT = Duration.ofSeconds(10);
    
    private final HttpClient client;
    private final Gson gson;
    private String brainUrl;
    private boolean connected = false;

    public BrainClient() {
        this.client = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(5))
            .build();
        this.gson = new Gson();
        this.brainUrl = DEFAULT_BRAIN_URL;
    }

    public void setBrainUrl(String url) {
        this.brainUrl = url;
    }

    /**
     * Check if brain service is available
     */
    public CompletableFuture<Boolean> checkHealth() {
        HttpRequest request = HttpRequest.newBuilder()
            .uri(URI.create(brainUrl + "/health"))
            .timeout(Duration.ofSeconds(3))
            .GET()
            .build();

        return client.sendAsync(request, HttpResponse.BodyHandlers.ofString())
            .thenApply(response -> {
                connected = response.statusCode() == 200;
                return connected;
            })
            .exceptionally(e -> {
                connected = false;
                return false;
            });
    }

    /**
     * Send world state and get actions from brain
     */
    public CompletableFuture<BrainResponse> decide(JsonObject worldState, String userCommand) {
        JsonObject requestBody = new JsonObject();
        requestBody.add("world_state", worldState);
        requestBody.addProperty("user_command", userCommand != null ? userCommand : "");
        
        HttpRequest request = HttpRequest.newBuilder()
            .uri(URI.create(brainUrl + "/decide"))
            .timeout(TIMEOUT)
            .header("Content-Type", "application/json")
            .POST(HttpRequest.BodyPublishers.ofString(gson.toJson(requestBody)))
            .build();

        return client.sendAsync(request, HttpResponse.BodyHandlers.ofString())
            .thenApply(response -> {
                if (response.statusCode() != 200) {
                    AgentMod.LOGGER.warn("Brain returned status {}", response.statusCode());
                    return new BrainResponse(false, "HTTP " + response.statusCode(), null, null);
                }
                return parseResponse(response.body());
            })
            .exceptionally(e -> {
                AgentMod.LOGGER.error("Failed to contact brain: {}", e.getMessage());
                return new BrainResponse(false, e.getMessage(), null, null);
            });
    }

    private BrainResponse parseResponse(String body) {
        try {
            JsonObject json = gson.fromJson(body, JsonObject.class);
            
            // Parse actions
            List<Action> actions = new ArrayList<>();
            if (json.has("actions") && json.get("actions").isJsonArray()) {
                JsonArray actionsArray = json.getAsJsonArray("actions");
                for (int i = 0; i < actionsArray.size(); i++) {
                    JsonObject actionJson = actionsArray.get(i).getAsJsonObject();
                    Action action = ActionRegistry.fromJson(actionJson);
                    if (action != null) {
                        actions.add(action);
                    }
                }
            }
            
            // Parse thought (for debugging)
            String thought = json.has("thought") ? json.get("thought").getAsString() : null;
            
            return new BrainResponse(true, null, actions, thought);
        } catch (Exception e) {
            AgentMod.LOGGER.error("Failed to parse brain response: {}", e.getMessage());
            return new BrainResponse(false, "Parse error: " + e.getMessage(), null, null);
        }
    }

    public boolean isConnected() {
        return connected;
    }

    /**
     * Brain response container
     */
    public static class BrainResponse {
        private final boolean success;
        private final String error;
        private final List<Action> actions;
        private final String thought;

        public BrainResponse(boolean success, String error, List<Action> actions, String thought) {
            this.success = success;
            this.error = error;
            this.actions = actions;
            this.thought = thought;
        }

        public boolean isSuccess() { return success; }
        public String getError() { return error; }
        public List<Action> getActions() { return actions; }
        public String getThought() { return thought; }
    }
}
