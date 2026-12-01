package com.miki.dungeondifficultyaddition.forge;

import net.minecraft.block.BlockState;
import net.minecraft.block.entity.LockableContainerBlockEntity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.Inventories;
import net.minecraft.inventory.SidedInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.text.Text;
import net.minecraft.util.collection.DefaultedList;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.world.World;
import net.neoforged.neoforge.capabilities.Capabilities;

import java.util.stream.IntStream;

/**
 * Five slots that only hold salvageable gear. Every {@link #INTERVAL} ticks it places one item on
 * the anvil below (once that anvil is free) and pulls one more item of gear from the container
 * above, or picks up gear dropped on top. Anything else is left where it is, so junk never clogs it.
 */
public final class SalvageHopperBlockEntity extends LockableContainerBlockEntity implements SidedInventory {
    /** The vanilla hopper's transfer cooldown. */
    static final int INTERVAL = 8;
    private static final int[] SLOTS = IntStream.range(0, 5).toArray();
    private DefaultedList<ItemStack> items = DefaultedList.ofSize(SLOTS.length, ItemStack.EMPTY);
    private int cooldown;

    public SalvageHopperBlockEntity(BlockPos pos, BlockState state) {
        super(RunicForge.SALVAGE_HOPPER_ENTITY.get(), pos, state);
    }

    static void serverTick(World world, BlockPos pos, BlockState state, SalvageHopperBlockEntity hopper) {
        if (--hopper.cooldown > 0) return;
        hopper.cooldown = INTERVAL;
        boolean changed = hopper.feedAnvil(world, pos.down());
        changed |= hopper.pullFromAbove(world, pos.up()) || hopper.collectDropped(world, pos.up());
        if (changed) hopper.markDirty();
    }

    private boolean feedAnvil(World world, BlockPos anvil) {
        for (var stack : items) {
            if (accepts(stack) && AnvilSalvageEvents.place(world, anvil, stack)) {
                stack.decrement(1);
                return true;
            }
        }
        return false;
    }

    /** One item of gear per interval from a chest, barrel or modded container above, like a hopper. */
    private boolean pullFromAbove(World world, BlockPos above) {
        var source = world.getCapability(Capabilities.ItemHandler.BLOCK, above, Direction.DOWN);
        if (source == null) return false;
        for (int slot = 0; slot < source.getSlots(); slot++) {
            var candidate = source.extractItem(slot, 1, true);
            if (!accepts(candidate) || !canFit(candidate)) continue;
            insert(source.extractItem(slot, 1, false));
            return true;
        }
        return false;
    }

    /** Gear thrown on top is picked up; other dropped items are left lying there. */
    private boolean collectDropped(World world, BlockPos above) {
        for (var dropped : world.getEntitiesByClass(ItemEntity.class, new Box(above), ItemEntity::isAlive)) {
            var stack = dropped.getStack();
            if (!accepts(stack) || !canFit(stack)) continue;
            var rest = insert(stack.copy());
            if (rest.isEmpty()) dropped.discard(); else dropped.setStack(rest);
            return true;
        }
        return false;
    }

    private static boolean accepts(ItemStack stack) {
        return !stack.isEmpty() && SalvageEquipment.kind(stack) != null;
    }

    private boolean canFit(ItemStack stack) {
        for (var held : items) {
            if (held.isEmpty() || (ItemStack.areItemsAndComponentsEqual(held, stack) && held.getCount() < held.getMaxCount())) return true;
        }
        return false;
    }

    /** Merges into matching stacks first, then empty slots; returns what did not fit. */
    private ItemStack insert(ItemStack stack) {
        for (int slot = 0; slot < items.size() && !stack.isEmpty(); slot++) {
            var held = items.get(slot);
            if (!held.isEmpty() && ItemStack.areItemsAndComponentsEqual(held, stack)) {
                int moved = Math.min(stack.getCount(), held.getMaxCount() - held.getCount());
                held.increment(moved);
                stack.decrement(moved);
            }
        }
        for (int slot = 0; slot < items.size() && !stack.isEmpty(); slot++) {
            if (items.get(slot).isEmpty()) {
                items.set(slot, stack.copy());
                stack.setCount(0);
            }
        }
        return stack;
    }

    @Override public boolean isValid(int slot, ItemStack stack) { return accepts(stack); }

    @Override public int[] getAvailableSlots(Direction side) { return SLOTS; }

    @Override public boolean canInsert(int slot, ItemStack stack, Direction side) { return accepts(stack); }

    // Gear goes onto the anvil only: nothing pulls it back out.
    @Override public boolean canExtract(int slot, ItemStack stack, Direction side) { return false; }

    @Override public int size() { return SLOTS.length; }

    @Override protected DefaultedList<ItemStack> getHeldStacks() { return items; }

    @Override protected void setHeldStacks(DefaultedList<ItemStack> stacks) { items = stacks; }

    @Override protected Text getContainerName() {
        return Text.translatable("block.dungeon_difficulty_addition.salvage_hopper");
    }

    @Override protected ScreenHandler createScreenHandler(int syncId, PlayerInventory playerInventory) {
        return new SalvageHopperScreenHandler(syncId, playerInventory, this);
    }

    @Override protected void readNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup registries) {
        super.readNbt(nbt, registries);
        items = DefaultedList.ofSize(size(), ItemStack.EMPTY);
        Inventories.readNbt(nbt, items, registries);
        cooldown = nbt.getInt("Cooldown");
    }

    @Override protected void writeNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup registries) {
        super.writeNbt(nbt, registries);
        Inventories.writeNbt(nbt, items, registries);
        nbt.putInt("Cooldown", cooldown);
    }
}
