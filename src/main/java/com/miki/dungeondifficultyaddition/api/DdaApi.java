package com.miki.dungeondifficultyaddition.api;

import com.miki.dungeondifficultyaddition.compat.AccessoryFamilies;
import com.miki.dungeondifficultyaddition.config.AccessoryScalingConfig;
import com.miki.dungeondifficultyaddition.scaling.AccessoryItemScaling;
import com.miki.dungeondifficultyaddition.scaling.LevelBonus;
import net.dungeon_difficulty.logic.ItemScaling;
import net.minecraft.item.ItemStack;

/**
 * For other mods. Most need none of this: add your rings, necklaces and relics to the item tag
 * {@code dungeon_difficulty_addition:accessories} and Dungeon Difficulty Addition scales them (relics are told apart
 * by Spell Engine's {@code spell_engine:spell_trinket} tag). Use these when your mod applies an item's power itself,
 * outside its attribute modifiers.
 */
public final class DdaApi {
    private DdaApi() {}

    /** The item's level, or 0 when it has none. */
    public static int itemLevel(ItemStack stack) {
        return stack == null || stack.isEmpty() ? 0 : Math.max(0, ItemScaling.getScaleFactor(stack));
    }

    /** Levels of bonus the item has. While level 1 is base stats (the default) this is one less than its level. */
    public static int bonusLevels(ItemStack stack) {
        return LevelBonus.bonusLevels(itemLevel(stack));
    }

    /** Whether the item is a listed accessory (jewellery or relic), whatever its scale switch. */
    public static boolean isAccessory(ItemStack stack) {
        return AccessoryFamilies.accessory(stack);
    }

    /** Whether the item is a relic: a listed accessory in Spell Engine's trinket slot. */
    public static boolean isRelic(ItemStack stack) {
        return AccessoryFamilies.relic(stack);
    }

    /**
     * A value of this item scaled by its level with the pack's scaling rules (settings.json, scaling.attributes), exactly as
     * its stats are. {@code attributeId} picks the rule, e.g. "minecraft:generic.attack_damage". Returns {@code baseValue}
     * when the item has no level or its scaling is switched off.
     */
    public static double scaledValue(ItemStack stack, String attributeId, double baseValue) {
        var level = itemLevel(stack);
        if (level <= 0 || !AccessoryItemScaling.isScalingEnabled(stack)) return baseValue;
        return AccessoryItemScaling.configuredCuriosValue(stack, baseValue, attributeId, level);
    }

    /** Whether the pack scales accessories at all (settings.json, scaling.enabled). */
    public static boolean scalingEnabled() {
        return AccessoryScalingConfig.get().enabled;
    }
}
