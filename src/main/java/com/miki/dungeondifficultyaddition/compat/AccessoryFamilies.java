package com.miki.dungeondifficultyaddition.compat;

import com.miki.dungeondifficultyaddition.config.AccessoryEntries;
import com.miki.dungeondifficultyaddition.config.AccessoryScalingConfig;
import com.miki.dungeondifficultyaddition.scaling.ItemTraits;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.tag.TagKey;
import net.minecraft.util.Identifier;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Which items are jewellery and which are relics: settings.json's {@code jewelry_mods} and {@code relic_items}.
 * Only wearable accessories match (Curios or Accessories items), so a listed mod's weapons, armour, materials and
 * slot-tag-only items such as a feather never do. Membership holds whether or not a family's scale switch is on.
 */
public final class AccessoryFamilies {
    private static final Map<String, TagKey<Item>> TAGS = new ConcurrentHashMap<>();

    private AccessoryFamilies() {}

    public static boolean jewelry(ItemStack stack) {
        return matches(AccessoryScalingConfig.get().jewelryEntries(), stack);
    }

    public static boolean relic(ItemStack stack) {
        return matches(AccessoryScalingConfig.get().relicEntries(), stack);
    }

    public static boolean accessory(ItemStack stack) {
        return jewelry(stack) || relic(stack);
    }

    /**
     * Whether a spell in this relic's container grows with it. A relic listed by item or tag grows every spell it
     * holds; one listed by its mod grows the spells of the listed relic mods, as before 2.5.
     */
    public static boolean relicSpell(ItemStack relic, String spellNamespace) {
        var entries = AccessoryScalingConfig.get().relicEntries();
        return entries.namesMod(spellNamespace)
                || entries.matchesByItem(ItemTraits.of(relic).id(), tag -> relic.isIn(tag(tag)));
    }

    /** False when no relic can grow this spell, so casting skips the search for the relic that holds it. */
    public static boolean mayBeRelicSpell(String spellNamespace) {
        var entries = AccessoryScalingConfig.get().relicEntries();
        return entries.hasItemEntries() || entries.namesMod(spellNamespace);
    }

    /** A status effect a relic's spell applies grows when it belongs to a listed relic mod or to the relic's own mod. */
    public static boolean relicEffect(String effectNamespace, String relicNamespace) {
        return AccessoryScalingConfig.get().relicEntries().namesMod(effectNamespace)
                || (relicNamespace != null && relicNamespace.equals(effectNamespace));
    }

    /** Crafting gems that share the jewellery namespace but are not worn. */
    public static boolean material(String id) {
        return "additional_rpg_jewelry:aquamarine".equals(id) || "additional_rpg_jewelry:malachite".equals(id);
    }

    private static boolean matches(AccessoryEntries entries, ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return false;
        }
        var traits = ItemTraits.of(stack);
        return traits.wearable() && entries.matches(traits.namespace(), traits.id(), tag -> stack.isIn(tag(tag)));
    }

    private static TagKey<Item> tag(String id) {
        return TAGS.computeIfAbsent(id, key -> TagKey.of(RegistryKeys.ITEM, Identifier.of(key)));
    }
}
