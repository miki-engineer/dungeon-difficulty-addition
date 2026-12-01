package com.miki.dungeondifficultyaddition.gametest;

import com.miki.dungeondifficultyaddition.DungeonDifficultyAddition;
import com.miki.dungeondifficultyaddition.forge.AnvilSalvageEntity;
import com.miki.dungeondifficultyaddition.scaling.AccessoryItemScaling;
import net.minecraft.block.Blocks;
import net.minecraft.block.entity.HopperBlockEntity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.List;

/** A hopper on top of an anvil feeds it salvageable equipment, one item at a time. */
@GameTestHolder(DungeonDifficultyAddition.MOD_ID)
@PrefixGameTestTemplate(false)
public final class AnvilHopperGameTests {
    private static final BlockPos FLOOR = new BlockPos(1, 0, 1);
    private static final BlockPos ANVIL = new BlockPos(1, 1, 1);
    private static final BlockPos HOPPER = new BlockPos(1, 2, 1);
    private AnvilHopperGameTests() {}

    private static ItemStack levelled(Item item, int level) {
        var stack = new ItemStack(item);
        AccessoryItemScaling.applyCommandLevel(stack, level);
        return stack;
    }

    private static List<AnvilSalvageEntity> placed(TestContext context) {
        return context.getWorld().getEntitiesByClass(AnvilSalvageEntity.class,
                new Box(context.getAbsolutePos(ANVIL)).expand(0, 1, 0), entity -> !entity.isRemoved());
    }

    private static boolean dropped(TestContext context, Item item) {
        return !context.getWorld().getEntitiesByClass(ItemEntity.class,
                new Box(context.getAbsolutePos(ANVIL)).expand(3), entity -> entity.getStack().isOf(item)).isEmpty();
    }

    private static String contents(HopperBlockEntity hopper) {
        var text = new StringBuilder();
        for (int slot = 0; slot < hopper.size(); slot++) text.append(slot).append('=').append(hopper.getStack(slot)).append(' ');
        return text.toString();
    }

    @GameTest(templateName = "test_empty")
    public static void hopperOnTopPlacesEquipment(TestContext context) {
        context.setBlockState(FLOOR, Blocks.STONE.getDefaultState());
        context.setBlockState(ANVIL, Blocks.ANVIL.getDefaultState());
        context.setBlockState(HOPPER, Blocks.HOPPER.getDefaultState());
        HopperBlockEntity hopper = context.getBlockEntity(HOPPER);
        hopper.setStack(0, new ItemStack(Items.DIRT));
        hopper.setStack(1, levelled(Items.IRON_SWORD, 3));
        hopper.setStack(2, levelled(Items.DIAMOND_SWORD, 2));

        context.runAtTick(30, () -> {
            var onAnvil = placed(context);
            context.assertTrue(onAnvil.size() == 1, "One item placed on the anvil, got " + onAnvil.size());
            context.assertTrue(onAnvil.get(0).stack().isOf(Items.IRON_SWORD), "The first equipment is placed, got " + onAnvil.get(0).stack());
            context.assertTrue(hopper.getStack(0).isOf(Items.DIRT), "Dirt is skipped and stays in the hopper: " + contents(hopper));
            context.assertTrue(hopper.getStack(2).isOf(Items.DIAMOND_SWORD), "The next sword waits while the anvil is occupied: " + contents(hopper));
            // Taking the item back must give it to the player, not feed it straight back in.
            onAnvil.get(0).release();
        });
        context.runAtTick(80, () -> {
            var onAnvil = placed(context);
            context.assertTrue(dropped(context, Items.IRON_SWORD),
                    "The taken iron sword lies on the ground; hopper: " + contents(hopper) + ", on anvil: "
                            + onAnvil.stream().map(AnvilSalvageEntity::stack).toList());
            context.assertTrue(onAnvil.size() == 1 && onAnvil.get(0).stack().isOf(Items.DIAMOND_SWORD),
                    "The freed anvil takes the next sword, got " + onAnvil.stream().map(AnvilSalvageEntity::stack).toList());
            context.complete();
        });
    }

    @GameTest(templateName = "test_empty")
    public static void hopperBelowCannotTakeThePlacedItem(TestContext context) {
        context.setBlockState(FLOOR, Blocks.HOPPER.getDefaultState());
        context.setBlockState(ANVIL, Blocks.ANVIL.getDefaultState());
        context.setBlockState(HOPPER, Blocks.HOPPER.getDefaultState());
        HopperBlockEntity above = context.getBlockEntity(HOPPER);
        HopperBlockEntity below = context.getBlockEntity(FLOOR);
        above.setStack(0, levelled(Items.IRON_SWORD, 3));

        context.runAtTick(40, () -> {
            context.assertTrue(placed(context).size() == 1, "The sword is placed on the anvil");
            context.assertTrue(below.isEmpty(), "A hopper under the anvil pulls nothing: " + contents(below));
            context.complete();
        });
    }
}
