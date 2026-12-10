package com.miki.dungeondifficultyaddition.config;

import net.dungeon_difficulty.config.Config;
import com.miki.dungeondifficultyaddition.scaling.ItemTraits;
import net.minecraft.item.ItemStack;
import java.util.List;

/** The scaling section of settings.json. Fixed item lists remain in their own file. */
public final class AccessoryScalingConfig {
    public boolean enabled = true;
    public boolean minimum_equipment_level_enabled = true;
    public boolean scale_jewelry = true;
    public boolean scale_relics = true;
    /**
     * Worn accessories that scale: mod ids, item ids or #item tags. Only Curios or Accessories items match, so a mod's
     * weapons and armour stay with Dungeon Difficulty's own scaling. Items in Spell Engine's trinket slot
     * (#spell_engine:spell_trinket) are relics: the spells they hold grow too. The rest scale their stats only.
     */
    public List<String> accessories = AccessoryEntries.DEFAULTS;
    public boolean merge_accessory_modifiers = true;
    public boolean show_compat_tooltip = true;
    public List<Config.AttributeModifier> attributes = List.of(defaultAttributeModifier());

    // Parsed once per loaded snapshot; Gson skips transient fields.
    private transient volatile AccessoryEntries accessoryEntries;

    public static AccessoryScalingConfig get() { return ModSettings.get().scaling(); }
    public static void reload() { ModSettings.reload(); }
    public List<Config.AttributeModifier> modifiers() { return attributes != null ? attributes : List.of(); }
    public int fixedLevel(ItemStack stack) {
        return ModSettings.get().fixedLevels().levelFor(ItemTraits.of(stack).id());
    }
    public AccessoryEntries accessoryEntries() {
        var entries = accessoryEntries;
        if (entries == null) accessoryEntries = entries = AccessoryEntries.parse("accessories", accessories);
        return entries;
    }
    private static Config.AttributeModifier defaultAttributeModifier() {
        var modifier = new Config.AttributeModifier(".*", 0.1F);
        modifier.operation = Config.Operation.MULTIPLY_BASE;
        modifier.randomness = 0.05F;
        return modifier;
    }
}
