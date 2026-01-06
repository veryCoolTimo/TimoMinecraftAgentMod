package com.timo.agent.actions.impl;

import com.google.gson.JsonObject;
import com.timo.agent.actions.Action;
import com.timo.agent.actions.ActionResult;
import com.timo.agent.entity.AgentPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraft.resources.ResourceLocation;

public class PlaceBlockAction implements Action {
    private final int x, y, z;
    private final String blockId;
    private boolean started = false;

    public PlaceBlockAction(int x, int y, int z, String blockId) {
        this.x = x;
        this.y = y;
        this.z = z;
        this.blockId = blockId;
    }

    @Override
    public String getType() {
        return "place_block";
    }

    @Override
    public void start(AgentPlayer agent) {
        started = false;
    }

    @Override
    public ActionResult tick(AgentPlayer agent) {
        if (started) return ActionResult.OK;
        started = true;

        ServerLevel level = (ServerLevel) agent.level();
        BlockPos pos = new BlockPos(x, y, z);

        // Check if position is valid (air or replaceable)
        BlockState currentState = level.getBlockState(pos);
        if (!currentState.isAir() && !currentState.canBeReplaced()) {
            return ActionResult.fail("Position is not empty");
        }

        // Find block in inventory or use specified block
        ItemStack blockStack = findBlockInInventory(agent, blockId);
        if (blockStack.isEmpty()) {
            return ActionResult.fail("No " + blockId + " in inventory");
        }

        // Get the block to place
        if (!(blockStack.getItem() instanceof BlockItem blockItem)) {
            return ActionResult.fail("Item is not a block");
        }

        // Place the block
        Block block = blockItem.getBlock();
        BlockState newState = block.defaultBlockState();
        
        level.setBlock(pos, newState, 3);
        
        // Consume item from inventory
        blockStack.shrink(1);

        return ActionResult.OK;
    }

    private ItemStack findBlockInInventory(AgentPlayer agent, String blockId) {
        // If blockId specified, look for it
        if (blockId != null && !blockId.isEmpty()) {
            for (int i = 0; i < agent.getInventory().getContainerSize(); i++) {
                ItemStack stack = agent.getInventory().getItem(i);
                if (!stack.isEmpty() && stack.getItem().toString().contains(blockId.replace("minecraft:", ""))) {
                    return stack;
                }
            }
        }
        
        // Otherwise find any placeable block
        for (int i = 0; i < agent.getInventory().getContainerSize(); i++) {
            ItemStack stack = agent.getInventory().getItem(i);
            if (!stack.isEmpty() && stack.getItem() instanceof BlockItem) {
                return stack;
            }
        }
        
        return ItemStack.EMPTY;
    }

    @Override
    public void cancel(AgentPlayer agent) {}

    @Override
    public JsonObject toJson() {
        JsonObject json = new JsonObject();
        json.addProperty("type", getType());
        json.addProperty("x", x);
        json.addProperty("y", y);
        json.addProperty("z", z);
        json.addProperty("block", blockId);
        return json;
    }

    public static PlaceBlockAction fromJson(JsonObject json) {
        return new PlaceBlockAction(
            json.get("x").getAsInt(),
            json.get("y").getAsInt(),
            json.get("z").getAsInt(),
            json.has("block") ? json.get("block").getAsString() : null
        );
    }
}
