package com.miki.dungeondifficultyaddition.scaling;

import com.miki.dungeondifficultyaddition.forge.ForgeRules;

/** A configured fixed level is a floor; a level earned at the anvil raises that floor. */
final class AnvilLevelPolicy {
    private AnvilLevelPolicy() {}
    static int enforcedLevel(int fixed, int earned) {
        return Math.max(fixed, ForgeRules.validLevel(earned) ? earned : 0);
    }
    static boolean canAdvance(int current, int target, int fixed, int earned) {
        return ForgeRules.validLevel(current) && ForgeRules.validLevel(target)
                && target == current + 1
                && current >= enforcedLevel(fixed, earned);
    }
}
