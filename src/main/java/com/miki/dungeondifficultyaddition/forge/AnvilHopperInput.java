package com.miki.dungeondifficultyaddition.forge;

import net.dungeon_difficulty.logic.ItemScaling;
import net.minecraft.block.AnvilBlock;
import net.minecraft.block.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.items.IItemHandler;

/**
 * A hopper on top of an anvil places salvageable equipment on it, one item at a time, exactly like a
 * sneak-right-click. Only the top face accepts items, and nothing can be pulled back out: the placed
 * item stays an anchored display, so hoppers below cannot steal it.
 */
final class AnvilHopperInput implements IItemHandler {
    private final ServerWorld world;
    private final BlockPos anvil;

    private AnvilHopperInput(ServerWorld world, BlockPos anvil) {
        this.world = world;
        this.anvil = anvil.toImmutable();
    }

    static void register(RegisterCapabilitiesEvent event) {
        // NeoForge's hopper code asks blocks without a block entity too, so plain anvils qualify.
        event.registerBlock(Capabilities.ItemHandler.BLOCK, (world, pos, state, blockEntity, side) ->
                        side == Direction.UP && world instanceof ServerWorld server ? new AnvilHopperInput(server, pos) : null,
                Blocks.ANVIL, Blocks.CHIPPED_ANVIL, Blocks.DAMAGED_ANVIL);
    }

    @Override public int getSlots() { return 1; }

    // An occupied anvil reports itself full, so the hopper keeps the next item until salvage finishes.
    @Override public ItemStack getStackInSlot(int slot) {
        var placed = AnvilSalvageEvents.find(world, anvil);
        return placed == null ? ItemStack.EMPTY : placed.stack().copy();
    }

    @Override public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
        if (stack.isEmpty() || !SalvageConfig.get().enabled) return stack;
        var kind = SalvageEquipment.kind(stack);
        var state = world.getBlockState(anvil);
        if (kind == null || !state.isIn(BlockTags.ANVIL) || AnvilSalvageEvents.find(world, anvil) != null) return stack;
        var rest = stack.copyWithCount(stack.getCount() - 1);
        if (simulate) return rest;
        var display = new AnvilSalvageEntity(RunicForge.PLACED_ITEM.get(), world);
        // Face it the way the anvil's placer faced, as a hand-placed item would.
        var yaw = state.contains(AnvilBlock.FACING) ? state.get(AnvilBlock.FACING).rotateYCounterclockwise().asRotation() : 0F;
        display.initialize(anvil, stack, kind, ItemScaling.getScaleFactor(stack), yaw);
        return world.spawnEntity(display) ? rest : stack;
    }

    @Override public ItemStack extractItem(int slot, int amount, boolean simulate) { return ItemStack.EMPTY; }

    @Override public int getSlotLimit(int slot) { return 1; }

    @Override public boolean isItemValid(int slot, ItemStack stack) { return SalvageEquipment.kind(stack) != null; }
}
