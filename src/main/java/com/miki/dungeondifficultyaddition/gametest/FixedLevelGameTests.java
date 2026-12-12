package com.miki.dungeondifficultyaddition.gametest;

import com.miki.dungeondifficultyaddition.DungeonDifficultyAddition;
import com.miki.dungeondifficultyaddition.config.AccessoryScalingConfig;
import com.miki.dungeondifficultyaddition.scaling.AccessoryItemScaling;
import net.dungeon_difficulty.logic.ItemScaling;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.nio.file.Files;

/**
 * A fixed level is a floor (2.5.2): an item below it is raised to it, an item above it keeps its level.
 * Writes this server's real fixed_item_levels.json, reloads, and restores it even if an assertion fails.
 * Run with: gradlew runGameTestServer (development only; excluded from the published jar).
 */
@GameTestHolder(DungeonDifficultyAddition.MOD_ID)
@PrefixGameTestTemplate(false)
public final class FixedLevelGameTests {
    private FixedLevelGameTests() {}

    /** An iron sword as Dungeon Difficulty's loot scaling rolls it at that level (0: unlevelled, as crafted). */
    private static ItemStack sword(int level) {
        var stack = new ItemStack(Items.IRON_SWORD);
        if (level > 0) ItemScaling.scale(stack, level);
        return stack;
    }

    @GameTest(templateName = "test_empty")
    public static void fixedLevelIsAFloor(TestContext context) throws Exception {
        var file = FMLPaths.CONFIGDIR.get().resolve("dungeon_difficulty_addition").resolve("fixed_item_levels.json");
        var original = Files.exists(file) ? Files.readString(file) : null;
        try {
            Files.writeString(file, "{\"levels\":{\"5\":[\"minecraft:iron_sword\"]}}");
            AccessoryScalingConfig.reload();

            var crafted = sword(0);
            AccessoryItemScaling.enforceFixedLevel(crafted);
            context.assertTrue(ItemScaling.getScaleFactor(crafted) == 5,
                    "An unlevelled sword is raised to 5, got " + ItemScaling.getScaleFactor(crafted));
            var settled = crafted.copy();
            AccessoryItemScaling.enforceFixedLevel(crafted);
            context.assertTrue(ItemStack.areItemsAndComponentsEqual(settled, crafted),
                    "A sword raised to its fixed level is not rolled again on later ticks");

            var low = sword(3);
            context.assertTrue(ItemScaling.getScaleFactor(low) == 3,
                    "Loot rolls the low sword at 3, got " + ItemScaling.getScaleFactor(low));
            AccessoryItemScaling.enforceFixedLevel(low);
            context.assertTrue(ItemScaling.getScaleFactor(low) == 5,
                    "Level 3 loot is raised to 5, got " + ItemScaling.getScaleFactor(low));

            var high = sword(7);
            context.assertTrue(ItemScaling.getScaleFactor(high) == 7,
                    "Loot rolls the high sword at 7, got " + ItemScaling.getScaleFactor(high));
            var rolled = high.copy();
            AccessoryItemScaling.enforceFixedLevel(high);
            AccessoryItemScaling.enforceFixedLevel(high);
            context.assertTrue(ItemScaling.getScaleFactor(high) == 7,
                    "Level 7 loot keeps level 7, got " + ItemScaling.getScaleFactor(high));
            context.assertTrue(ItemStack.areItemsAndComponentsEqual(rolled, high), "Level 7 loot keeps its own roll");

            context.assertTrue(AccessoryItemScaling.applyCommandLevel(new ItemStack(Items.IRON_SWORD), 2) == 5,
                    "A command for level 2 gives level 5");
            var given = new ItemStack(Items.IRON_SWORD);
            context.assertTrue(AccessoryItemScaling.applyCommandLevel(given, 8) == 8, "A command for level 8 gives level 8");
            AccessoryItemScaling.enforceFixedLevel(given);
            context.assertTrue(ItemScaling.getScaleFactor(given) == 8,
                    "A level 8 sword from a command stays 8, got " + ItemScaling.getScaleFactor(given));
        } finally {
            if (original != null) Files.writeString(file, original);
            else Files.deleteIfExists(file);
            AccessoryScalingConfig.reload();
        }
        context.complete();
    }
}
