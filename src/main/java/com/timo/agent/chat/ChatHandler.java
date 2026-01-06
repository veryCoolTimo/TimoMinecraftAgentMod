package com.timo.agent.chat;

import com.timo.agent.AgentMod;
import com.timo.agent.actions.impl.SayAction;
import com.timo.agent.entity.AgentPlayer;
import com.timo.agent.entity.AgentPlayerManager;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.ServerChatEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public class ChatHandler {
    private static final String COMMAND_PREFIX = "!agent ";
    private static final String MENTION_PREFIX = "@TimoAgent ";

    @SubscribeEvent
    public void onChat(ServerChatEvent event) {
        String message = event.getMessage().getString();
        ServerPlayer sender = event.getPlayer();

        // Check for !agent command
        if (message.toLowerCase().startsWith(COMMAND_PREFIX.toLowerCase())) {
            String command = message.substring(COMMAND_PREFIX.length()).trim();
            handleAgentCommand(sender, command);
            return;
        }

        // Check for @TimoAgent mention
        if (message.contains(MENTION_PREFIX) || message.contains("@timoagent")) {
            String stripped = message
                .replace(MENTION_PREFIX, "")
                .replace("@TimoAgent", "")
                .replace("@timoagent", "")
                .trim();
            handleAgentMention(sender, stripped);
            return;
        }
    }

    private void handleAgentCommand(ServerPlayer sender, String command) {
        AgentPlayer agent = AgentPlayerManager.get();
        if (agent == null) {
            sender.sendSystemMessage(Component.literal("TimoAgent is not spawned. Use /agent spawn first."));
            return;
        }

        AgentMod.LOGGER.info("Agent command from {}: {}", sender.getName().getString(), command);
        
        // Set as current goal
        agent.setCurrentGoal(command);
        
        // For now, just acknowledge - brain will handle actual processing
        agent.queueAction(new SayAction("Got it! Working on: " + command));
        
        // TODO: Send to brain for processing
    }

    private void handleAgentMention(ServerPlayer sender, String message) {
        AgentPlayer agent = AgentPlayerManager.get();
        if (agent == null) return;

        AgentMod.LOGGER.info("Agent mentioned by {}: {}", sender.getName().getString(), message);
        
        // Simple response for now
        agent.queueAction(new SayAction("Hey " + sender.getName().getString() + "! " + 
            "I heard you. Use !agent <command> to give me tasks."));
        
        // TODO: Send to brain for processing
    }
}
