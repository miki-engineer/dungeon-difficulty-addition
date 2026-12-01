package com.miki.dungeondifficultyaddition.gametest;

import com.miki.dungeondifficultyaddition.DungeonDifficultyAddition;
import com.miki.dungeondifficultyaddition.forge.AnvilSalvageEntity;
import com.miki.dungeondifficultyaddition.forge.LevelGemItem;
import com.miki.dungeondifficultyaddition.forge.RunicForge;
import com.miki.dungeondifficultyaddition.forge.SalvageHopperBlockEntity;
import com.miki.dungeondifficultyaddition.forge.SalvageProgress;
import com.miki.dungeondifficultyaddition.scaling.AccessoryItemScaling;
import com.mojang.authlib.GameProfile;
import net.minecraft.block.Blocks;
import net.minecraft.block.entity.ChestBlockEntity;
import net.minecraft.block.entity.HopperBlockEntity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;

/** A Salvage Hopper on top of an anvil feeds it salvageable equipment, one item at a time. */
@GameTestHolder(DungeonDifficultyAddition.MOD_ID)
@PrefixGameTestTemplate(false)
public final class AnvilHopperGameTests {
    private static final BlockPos FLOOR = new BlockPos(1, 0, 1);
    private static final BlockPos ANVIL = new BlockPos(1, 1, 1);
    private static final BlockPos HOPPER = new BlockPos(1, 2, 1);
    private static final BlockPos ABOVE = new BlockPos(1, 3, 1);
    private static final Logger LOGGER = LoggerFactory.getLogger("dungeon_difficulty_addition");
    private AnvilHopperGameTests() {}

    private static ItemStack levelled(Item item, int level) {
        var stack = new ItemStack(item);
        AccessoryItemScaling.applyCommandLevel(stack, level);
        return stack;
    }

    /** Stone floor, anvil, Salvage Hopper on top. */
    private static SalvageHopperBlockEntity station(TestContext context) {
        context.setBlockState(FLOOR, Blocks.STONE.getDefaultState());
        context.setBlockState(ANVIL, Blocks.ANVIL.getDefaultState());
        context.setBlockState(HOPPER, RunicForge.SALVAGE_HOPPER.get().getDefaultState());
        return context.getBlockEntity(HOPPER);
    }

    private static List<AnvilSalvageEntity> placed(TestContext context) {
        return context.getWorld().getEntitiesByClass(AnvilSalvageEntity.class,
                new Box(context.getAbsolutePos(ANVIL)).expand(0, 1, 0), entity -> !entity.isRemoved());
    }

    private static boolean dropped(TestContext context, Item item) {
        return !context.getWorld().getEntitiesByClass(ItemEntity.class,
                new Box(context.getAbsolutePos(ANVIL)).expand(3), entity -> entity.getStack().isOf(item)).isEmpty();
    }

    private static String contents(Inventory inventory) {
        var text = new StringBuilder();
        for (int slot = 0; slot < inventory.size(); slot++) {
            if (!inventory.getStack(slot).isEmpty()) text.append(slot).append('=').append(inventory.getStack(slot)).append(' ');
        }
        return text.isEmpty() ? "empty" : text.toString();
    }

    private static int count(Inventory inventory, Item item) {
        int total = 0;
        for (int slot = 0; slot < inventory.size(); slot++) {
            if (inventory.getStack(slot).isOf(item)) total += inventory.getStack(slot).getCount();
        }
        return total;
    }

    private static PlayerEntity smith(TestContext context, Item hammer, String name) {
        // Tests run in parallel, so each needs its own player: the shared fake player would be moved away.
        var player = FakePlayerFactory.get(context.getWorld(),
                new GameProfile(UUID.nameUUIDFromBytes(name.getBytes(StandardCharsets.UTF_8)), name));
        var anvil = context.getAbsolutePos(ANVIL);
        // Beside the anvil, within reach, as a player hammering it would stand.
        player.refreshPositionAndAngles(anvil.getX() + 0.5, anvil.getY(), anvil.getZ() + 2.0, 180F, 30F);
        player.setStackInHand(Hand.MAIN_HAND, new ItemStack(hammer));
        return player;
    }

    private static List<ItemEntity> fragments(TestContext context) {
        return context.getWorld().getEntitiesByClass(ItemEntity.class,
                new Box(context.getAbsolutePos(ANVIL)).expand(3), entity -> entity.getStack().getItem() instanceof LevelGemItem);
    }

    @GameTest(templateName = "test_empty")
    public static void placesOneItemAndTheNextWaits(TestContext context) {
        var hopper = station(context);
        hopper.setStack(0, levelled(Items.IRON_SWORD, 3));
        hopper.setStack(1, levelled(Items.DIAMOND_SWORD, 2));

        context.runAtTick(30, () -> {
            var onAnvil = placed(context);
            context.assertTrue(onAnvil.size() == 1 && onAnvil.get(0).stack().isOf(Items.IRON_SWORD),
                    "The first sword is placed, got " + onAnvil.stream().map(AnvilSalvageEntity::stack).toList());
            context.assertTrue(count(hopper, Items.DIAMOND_SWORD) == 1, "The next sword waits: " + contents(hopper));
            // Taking it back must give it to the player, not feed it straight back in.
            onAnvil.get(0).release();
        });
        context.runAtTick(80, () -> {
            var onAnvil = placed(context);
            context.assertTrue(dropped(context, Items.IRON_SWORD), "The taken sword lies on the ground; hopper: " + contents(hopper));
            context.assertTrue(onAnvil.size() == 1 && onAnvil.get(0).stack().isOf(Items.DIAMOND_SWORD),
                    "The freed anvil takes the next sword, got " + onAnvil.stream().map(AnvilSalvageEntity::stack).toList());
            context.complete();
        });
    }

    /** A chest of mixed loot on top: only the gear comes through, everything else stays in the chest. */
    @GameTest(templateName = "test_empty")
    public static void pullsOnlyGearFromAChestAbove(TestContext context) {
        var hopper = station(context);
        context.setBlockState(ABOVE, Blocks.CHEST.getDefaultState());
        ChestBlockEntity chest = context.getBlockEntity(ABOVE);
        chest.setStack(0, new ItemStack(Items.DIRT, 16));
        chest.setStack(1, levelled(Items.IRON_SWORD, 3));
        chest.setStack(2, new ItemStack(Items.BREAD, 4));
        chest.setStack(3, levelled(Items.IRON_HELMET, 3));
        chest.setStack(4, new ItemStack(Items.IRON_SWORD));

        context.runAtTick(60, () -> {
            context.assertTrue(count(chest, Items.DIRT) == 16 && count(chest, Items.BREAD) == 4,
                    "Dirt and bread stay in the chest: " + contents(chest));
            context.assertTrue(count(chest, Items.IRON_HELMET) == 0, "The levelled helmet left the chest: " + contents(chest));
            context.assertTrue(count(hopper, Items.DIRT) == 0 && count(hopper, Items.BREAD) == 0,
                    "No junk in the Salvage Hopper: " + contents(hopper));
            context.assertTrue(placed(context).size() == 1, "One piece of gear is on the anvil");
            context.complete();
        });
    }

    @GameTest(templateName = "test_empty")
    public static void picksUpGearThrownOnTop(TestContext context) {
        var hopper = station(context);
        var top = context.getAbsolute(new net.minecraft.util.math.Vec3d(1.5, 3.1, 1.5));
        context.getWorld().spawnEntity(new ItemEntity(context.getWorld(), top.x, top.y, top.z, levelled(Items.IRON_AXE, 3)));
        context.getWorld().spawnEntity(new ItemEntity(context.getWorld(), top.x, top.y, top.z, new ItemStack(Items.DIRT, 8)));

        context.runAtTick(40, () -> {
            context.assertTrue(placed(context).size() == 1 && placed(context).get(0).stack().isOf(Items.IRON_AXE),
                    "The thrown axe ends up on the anvil; hopper: " + contents(hopper));
            context.assertTrue(dropped(context, Items.DIRT), "Thrown dirt is left lying on top");
            context.assertTrue(count(hopper, Items.DIRT) == 0, "No dirt inside: " + contents(hopper));
            context.complete();
        });
    }

    @GameTest(templateName = "test_empty")
    public static void vanillaHopperNoLongerFeedsAnvils(TestContext context) {
        context.setBlockState(FLOOR, Blocks.STONE.getDefaultState());
        context.setBlockState(ANVIL, Blocks.ANVIL.getDefaultState());
        context.setBlockState(HOPPER, Blocks.HOPPER.getDefaultState());
        HopperBlockEntity hopper = context.getBlockEntity(HOPPER);
        hopper.setStack(0, levelled(Items.IRON_SWORD, 3));
        context.runAtTick(40, () -> {
            context.assertTrue(placed(context).isEmpty(), "A plain hopper places nothing");
            context.assertTrue(count(hopper, Items.IRON_SWORD) == 1, "The sword stays in the plain hopper");
            context.complete();
        });
    }

    @GameTest(templateName = "test_empty")
    public static void breakingItDropsItsContents(TestContext context) {
        context.setBlockState(FLOOR, Blocks.STONE.getDefaultState());
        context.setBlockState(ANVIL, Blocks.STONE.getDefaultState());
        context.setBlockState(HOPPER, RunicForge.SALVAGE_HOPPER.get().getDefaultState());
        SalvageHopperBlockEntity hopper = context.getBlockEntity(HOPPER);
        hopper.setStack(0, levelled(Items.IRON_SWORD, 3));
        context.runAtTick(5, () -> context.setBlockState(HOPPER, Blocks.AIR.getDefaultState()));
        context.runAtTick(15, () -> {
            context.assertTrue(dropped(context, Items.IRON_SWORD), "The sword inside drops when the block is removed");
            context.complete();
        });
    }

    /**
     * The salvage line it is for: fill it with gear, then only swing the hammer. Each item takes
     * three strikes (six ticks apart), drops one fragment, and the next item is placed by itself.
     */
    @GameTest(templateName = "test_empty", tickLimit = 220)
    public static void feedsASalvageLine(TestContext context) {
        var hopper = station(context);
        for (int slot = 0; slot < 3; slot++) hopper.setStack(slot, levelled(Items.IRON_SWORD, 3));
        var player = smith(context, RunicForge.DIAMOND_HAMMER.get(), "dda_salvage_line");

        for (int item = 0; item < 3; item++) {
            int start = 20 + item * 45;
            for (int hit = 0; hit < SalvageProgress.REQUIRED_HITS; hit++) {
                int number = item + 1;
                context.runAtTick(start + hit * (SalvageProgress.INTERVAL_TICKS + 2), () -> {
                    var onAnvil = placed(context);
                    context.assertTrue(onAnvil.size() == 1, "Sword " + number + " is on the anvil before each strike: " + contents(hopper));
                    onAnvil.get(0).strike(player);
                });
            }
        }
        context.runAtTick(170, () -> {
            var drops = fragments(context);
            int total = drops.stream().mapToInt(entity -> entity.getStack().getCount()).sum();
            context.assertTrue(total == 3, "Three swords give three fragments, got " + total + "; on anvil: "
                    + placed(context).stream().map(entity -> entity.stack() + " hits=" + entity.hits()).toList()
                    + "; hopper: " + contents(hopper) + "; hammer damage: " + player.getMainHandStack().getDamage());
            context.assertTrue(drops.stream().allMatch(entity -> entity.getStack().isOf(RunicForge.WEAPON_FRAGMENT.get())
                    && LevelGemItem.level(entity.getStack()) == 3), "Each is a level 3 weapon fragment");
            context.assertTrue(placed(context).isEmpty(), "The anvil is empty when the hopper runs out");
            context.assertTrue(hopper.isEmpty(), "Every sword went through the anvil: " + contents(hopper));
            context.assertTrue(player.getMainHandStack().getDamage() == 9, "Nine strikes cost nine durability, got "
                    + player.getMainHandStack().getDamage());
            var hopperBlock = new Box(context.getAbsolutePos(HOPPER));
            for (var drop : drops) {
                LOGGER.info("Salvage line fragment at {} (inside the Salvage Hopper block: {})", drop.getPos(), hopperBlock.contains(drop.getPos()));
            }
            context.complete();
        });
    }

    @GameTest(templateName = "test_empty")
    public static void weakHammerLeavesTheItem(TestContext context) {
        var hopper = station(context);
        hopper.setStack(0, levelled(Items.IRON_SWORD, 5));
        var player = smith(context, RunicForge.GOLD_HAMMER.get(), "dda_weak_hammer");
        for (int hit = 0; hit < 3; hit++) {
            context.runAtTick(20 + hit * 8, () -> placed(context).forEach(entity -> entity.strike(player)));
        }
        context.runAtTick(60, () -> {
            var onAnvil = placed(context);
            context.assertTrue(onAnvil.size() == 1 && onAnvil.get(0).hits() == 0,
                    "A gold hammer (up to level 3) cannot start a level 5 item");
            context.assertTrue(fragments(context).isEmpty(), "No fragment from a refused strike");
            context.assertTrue(player.getMainHandStack().getDamage() == 0, "Refused strikes cost no durability");
            context.complete();
        });
    }

    @GameTest(templateName = "test_empty")
    public static void brokenAnvilDropsItemAndHopperKeepsTheRest(TestContext context) {
        var hopper = station(context);
        hopper.setStack(0, levelled(Items.IRON_SWORD, 3));
        hopper.setStack(1, levelled(Items.DIAMOND_SWORD, 3));
        context.runAtTick(20, () -> {
            context.assertTrue(placed(context).size() == 1, "The first sword is placed");
            context.setBlockState(ANVIL, Blocks.AIR.getDefaultState());
        });
        context.runAtTick(50, () -> {
            context.assertTrue(placed(context).isEmpty(), "Nothing stays placed without an anvil");
            context.assertTrue(dropped(context, Items.IRON_SWORD), "The placed sword drops instead of vanishing");
            context.assertTrue(count(hopper, Items.DIAMOND_SWORD) == 1, "The hopper keeps the rest: " + contents(hopper));
            context.complete();
        });
    }

    @GameTest(templateName = "test_empty")
    public static void hopperBelowCannotTakeThePlacedItem(TestContext context) {
        context.setBlockState(FLOOR, Blocks.HOPPER.getDefaultState());
        context.setBlockState(ANVIL, Blocks.ANVIL.getDefaultState());
        context.setBlockState(HOPPER, RunicForge.SALVAGE_HOPPER.get().getDefaultState());
        SalvageHopperBlockEntity above = context.getBlockEntity(HOPPER);
        HopperBlockEntity below = context.getBlockEntity(FLOOR);
        above.setStack(0, levelled(Items.IRON_SWORD, 3));

        context.runAtTick(40, () -> {
            context.assertTrue(placed(context).size() == 1, "The sword is placed on the anvil");
            context.assertTrue(below.isEmpty(), "A hopper under the anvil pulls nothing: " + contents(below));
            context.complete();
        });
    }
}
