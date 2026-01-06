package com.timo.agent;

import com.mojang.logging.LogUtils;
import com.timo.agent.chat.ChatHandler;
import com.timo.agent.commands.AgentCommand;
import com.timo.agent.entity.AgentPlayerManager;
import com.timo.agent.tick.AgentTickHandler;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.slf4j.Logger;

@Mod(AgentMod.MOD_ID)
public class AgentMod {
    public static final String MOD_ID = "timoagent";
    public static final Logger LOGGER = LogUtils.getLogger();

    public AgentMod() {
        IEventBus modEventBus = FMLJavaModLoadingContext.get().getModEventBus();
        modEventBus.addListener(this::commonSetup);
        
        // Register event handlers
        MinecraftForge.EVENT_BUS.register(this);
        MinecraftForge.EVENT_BUS.register(new AgentTickHandler());
        MinecraftForge.EVENT_BUS.register(new ChatHandler());
    }

    private void commonSetup(final FMLCommonSetupEvent event) {
        LOGGER.info("TimoAgent: Initializing AI NPC system...");
    }

    @SubscribeEvent
    public void onRegisterCommands(RegisterCommandsEvent event) {
        LOGGER.info("TimoAgent: Registering commands...");
        AgentCommand.register(event.getDispatcher());
    }

    @SubscribeEvent
    public void onServerStopping(ServerStoppingEvent event) {
        LOGGER.info("TimoAgent: Server stopping, cleaning up...");
        AgentPlayerManager.cleanup();
    }
}
