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
     * Worn accessories whose stats scale like jewellery: mod ids, item ids or #item tags. Only Curios or
     * Accessories items match, so a mod's weapons and armour stay with Dungeon Difficulty's own scaling.
     */
    public List<String> jewelry_mods = AccessoryEntries.DEFAULT_JEWELRY;
    /**
     * Relics: their stats scale and so do the spells they hold. A mod id also grows that mod's spells and effects
     * wherever a listed relic casts them; an item id or #tag grows only the spells in that relic's own container.
     */
    public List<String> relic_items = AccessoryEntries.DEFAULT_RELICS;
    public boolean merge_accessory_modifiers = true;
    public boolean show_compat_tooltip = true;
    public List<Config.AttributeModifier> attributes = List.of(defaultAttributeModifier());

    // Parsed once per loaded snapshot; Gson skips transient fields.
    private transient volatile AccessoryEntries jewelryEntries;
    private transient volatile AccessoryEntries relicEntries;

    public static AccessoryScalingConfig get() { return ModSettings.get().scaling(); }
    public static void reload() { ModSettings.reload(); }
    public List<Config.AttributeModifier> modifiers() { return attributes != null ? attributes : List.of(); }
    public int fixedLevel(ItemStack stack) {
        return ModSettings.get().fixedLevels().levelFor(ItemTraits.of(stack).id());
    }
    public AccessoryEntries jewelryEntries() {
        var entries = jewelryEntries;
        if (entries == null) jewelryEntries = entries = AccessoryEntries.parse("jewelry_mods", jewelry_mods);
        return entries;
    }
    public AccessoryEntries relicEntries() {
        var entries = relicEntries;
        if (entries == null) relicEntries = entries = AccessoryEntries.parse("relic_items", relic_items);
        return entries;
    }
    private static Config.AttributeModifier defaultAttributeModifier() {
        var modifier = new Config.AttributeModifier(".*", 0.1F);
        modifier.operation = Config.Operation.MULTIPLY_BASE;
        modifier.randomness = 0.05F;
        return modifier;
    }
}
