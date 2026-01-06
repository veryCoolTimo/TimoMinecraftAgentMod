package com.timo.agent.commands;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.timo.agent.actions.impl.FollowAction;
import com.timo.agent.actions.impl.MoveToAction;
import com.timo.agent.actions.impl.SayAction;
import com.timo.agent.entity.AgentPlayer;
import com.timo.agent.entity.AgentPlayerManager;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.coordinates.BlockPosArgument;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

public class AgentCommand {

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("agent")
            .requires(source -> source.hasPermission(2)) // OP level 2
            
            // /agent spawn
            .then(Commands.literal("spawn")
                .executes(AgentCommand::spawnAtPlayer)
                .then(Commands.argument("pos", BlockPosArgument.blockPos())
                    .executes(AgentCommand::spawnAtPos)))
            
            // /agent despawn
            .then(Commands.literal("despawn")
                .executes(AgentCommand::despawn))
            
            // /agent status
            .then(Commands.literal("status")
                .executes(AgentCommand::status))
            
            // /agent stop
            .then(Commands.literal("stop")
                .executes(AgentCommand::stop))
            
            // /agent say <message>
            .then(Commands.literal("say")
                .then(Commands.argument("message", StringArgumentType.greedyString())
                    .executes(AgentCommand::say)))
            
            // /agent goto <pos>
            .then(Commands.literal("goto")
                .then(Commands.argument("pos", BlockPosArgument.blockPos())
                    .executes(AgentCommand::goTo)))
            
            // /agent follow <player>
            .then(Commands.literal("follow")
                .then(Commands.argument("player", EntityArgument.player())
                    .executes(AgentCommand::follow)))
            
            // /agent tp <player>
            .then(Commands.literal("tp")
                .then(Commands.argument("player", EntityArgument.player())
                    .executes(AgentCommand::teleportToPlayer)))
            
            // /agent goal <text>
            .then(Commands.literal("goal")
                .then(Commands.argument("goal", StringArgumentType.greedyString())
                    .executes(AgentCommand::setGoal)))
        );
    }

    private static int spawnAtPlayer(CommandContext<CommandSourceStack> ctx) {
        try {
            ServerPlayer player = ctx.getSource().getPlayerOrException();
            ServerLevel level = player.serverLevel();
            Vec3 pos = player.position().add(2, 0, 0); // Spawn 2 blocks away
            
            AgentPlayerManager.spawn(level, pos);
            ctx.getSource().sendSuccess(() -> Component.literal("TimoAgent spawned!"), true);
            return 1;
        } catch (Exception e) {
            ctx.getSource().sendFailure(Component.literal("Failed to spawn: " + e.getMessage()));
            return 0;
        }
    }

    private static int spawnAtPos(CommandContext<CommandSourceStack> ctx) {
        try {
            BlockPos pos = BlockPosArgument.getBlockPos(ctx, "pos");
            ServerLevel level = ctx.getSource().getLevel();
            
            AgentPlayerManager.spawn(level, pos);
            ctx.getSource().sendSuccess(() -> Component.literal("TimoAgent spawned at " + pos.toShortString()), true);
            return 1;
        } catch (Exception e) {
            ctx.getSource().sendFailure(Component.literal("Failed to spawn: " + e.getMessage()));
            return 0;
        }
    }

    private static int despawn(CommandContext<CommandSourceStack> ctx) {
        if (!AgentPlayerManager.exists()) {
            ctx.getSource().sendFailure(Component.literal("TimoAgent is not spawned"));
            return 0;
        }
        AgentPlayerManager.despawn();
        ctx.getSource().sendSuccess(() -> Component.literal("TimoAgent despawned"), true);
        return 1;
    }

    private static int status(CommandContext<CommandSourceStack> ctx) {
        AgentPlayer agent = AgentPlayerManager.get();
        if (agent == null) {
            ctx.getSource().sendFailure(Component.literal("TimoAgent is not spawned"));
            return 0;
        }

        String statusMsg = String.format(
            "TimoAgent Status:\n" +
            "  State: %s\n" +
            "  Position: %.1f, %.1f, %.1f\n" +
            "  Health: %.1f\n" +
            "  Current Action: %s\n" +
            "  Queue Size: %d\n" +
            "  Goal: %s",
            agent.getState(),
            agent.getX(), agent.getY(), agent.getZ(),
            agent.getHealth(),
            agent.getCurrentAction() != null ? agent.getCurrentAction().getType() : "none",
            agent.getActionQueue().size(),
            agent.getCurrentGoal() != null ? agent.getCurrentGoal() : "none"
        );
        
        ctx.getSource().sendSuccess(() -> Component.literal(statusMsg), false);
        return 1;
    }

    private static int stop(CommandContext<CommandSourceStack> ctx) {
        AgentPlayer agent = AgentPlayerManager.get();
        if (agent == null) {
            ctx.getSource().sendFailure(Component.literal("TimoAgent is not spawned"));
            return 0;
        }
        agent.stopAll();
        ctx.getSource().sendSuccess(() -> Component.literal("TimoAgent stopped"), true);
        return 1;
    }

    private static int say(CommandContext<CommandSourceStack> ctx) {
        AgentPlayer agent = AgentPlayerManager.get();
        if (agent == null) {
            ctx.getSource().sendFailure(Component.literal("TimoAgent is not spawned"));
            return 0;
        }
        String message = StringArgumentType.getString(ctx, "message");
        agent.queueAction(new SayAction(message));
        return 1;
    }

    private static int goTo(CommandContext<CommandSourceStack> ctx) {
        AgentPlayer agent = AgentPlayerManager.get();
        if (agent == null) {
            ctx.getSource().sendFailure(Component.literal("TimoAgent is not spawned"));
            return 0;
        }
        BlockPos pos = BlockPosArgument.getBlockPos(ctx, "pos");
        agent.queueAction(new MoveToAction(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, 1.0));
        ctx.getSource().sendSuccess(() -> Component.literal("TimoAgent going to " + pos.toShortString()), true);
        return 1;
    }

    private static int follow(CommandContext<CommandSourceStack> ctx) {
        AgentPlayer agent = AgentPlayerManager.get();
        if (agent == null) {
            ctx.getSource().sendFailure(Component.literal("TimoAgent is not spawned"));
            return 0;
        }
        try {
            ServerPlayer target = EntityArgument.getPlayer(ctx, "player");
            agent.queueAction(new FollowAction(target.getName().getString(), 3.0));
            ctx.getSource().sendSuccess(() -> Component.literal("TimoAgent following " + target.getName().getString()), true);
            return 1;
        } catch (Exception e) {
            ctx.getSource().sendFailure(Component.literal("Player not found"));
            return 0;
        }
    }

    private static int teleportToPlayer(CommandContext<CommandSourceStack> ctx) {
        AgentPlayer agent = AgentPlayerManager.get();
        if (agent == null) {
            ctx.getSource().sendFailure(Component.literal("TimoAgent is not spawned"));
            return 0;
        }
        try {
            ServerPlayer target = EntityArgument.getPlayer(ctx, "player");
            Vec3 pos = target.position().add(2, 0, 0);
            agent.teleportTo(pos.x, pos.y, pos.z);
            ctx.getSource().sendSuccess(() -> Component.literal("TimoAgent teleported to " + target.getName().getString()), true);
            return 1;
        } catch (Exception e) {
            ctx.getSource().sendFailure(Component.literal("Player not found"));
            return 0;
        }
    }

    private static int setGoal(CommandContext<CommandSourceStack> ctx) {
        AgentPlayer agent = AgentPlayerManager.get();
        if (agent == null) {
            ctx.getSource().sendFailure(Component.literal("TimoAgent is not spawned"));
            return 0;
        }
        String goal = StringArgumentType.getString(ctx, "goal");
        agent.setCurrentGoal(goal);
        ctx.getSource().sendSuccess(() -> Component.literal("Goal set: " + goal), true);
        return 1;
    }
}
