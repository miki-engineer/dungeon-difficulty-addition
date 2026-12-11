package com.miki.dungeondifficultyaddition.compat;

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
 * Which items are accessories and which of them are relics. An accessory is listed by the pack (settings.json's
 * {@code accessories}) or tagged by its own mod ({@link #MOD_TAG}, recognised in every pack, whatever its config).
 * Only wearable items match (Curios or Accessories items), so a listed mod's weapons, armour, materials and
 * slot-tag-only items such as a feather never do. A relic is an accessory in Spell Engine's trinket slot tag, as every
 * Relics RPG and More Relics item is; rings, necklaces and the rest are jewellery. Membership holds whether or not a
 * scale switch is on.
 */
public final class AccessoryFamilies {
    /** Spell Engine's trinket slot: relics, as opposed to its spell rings and necklaces. */
    public static final String SPELL_TRINKETS = "spell_engine:spell_trinket";
    /** Other mods' opt-in: items they add to this tag scale in every pack, with no config entry. Shipped empty. */
    public static final String MOD_TAG = "dungeon_difficulty_addition:accessories";
    private static final Map<String, TagKey<Item>> TAGS = new ConcurrentHashMap<>();

    /** Relics scale their stats and the spells they hold; jewellery scales its stats. */
    public enum Family { JEWELRY, RELIC }

    private AccessoryFamilies() {}

    /**
     * The item's family, or null when it is not a listed accessory. Asked for every inventory stack each tick, so the
     * cached wearable check runs first and the list and tags are read once per call.
     */
    public static Family family(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return null;
        }
        var traits = ItemTraits.of(stack);
        if (!traits.wearable()) {
            return null;
        }
        if (!stack.isIn(tag(MOD_TAG)) && !AccessoryScalingConfig.get().accessoryEntries()
                .matches(traits.namespace(), traits.id(), tag -> stack.isIn(tag(tag)))) {
            return null;
        }
        return stack.isIn(tag(SPELL_TRINKETS)) ? Family.RELIC : Family.JEWELRY;
    }

    public static boolean accessory(ItemStack stack) {
        return family(stack) != null;
    }

    /** A listed accessory worn in the trinket slot: its stats scale and the spells it holds grow. */
    public static boolean relic(ItemStack stack) {
        return family(stack) == Family.RELIC;
    }

    /** A listed accessory that is not a relic: its stats scale. */
    public static boolean jewelry(ItemStack stack) {
        return family(stack) == Family.JEWELRY;
    }

    /**
     * A status effect a relic's spell applies grows when it is the relic's own mod's or a listed mod's (so a More Relics
     * relic still grows the Relics RPG effects it applies).
     */
    public static boolean relicEffect(String effectNamespace, String relicNamespace) {
        return AccessoryScalingConfig.get().accessoryEntries().namesMod(effectNamespace)
                || (relicNamespace != null && relicNamespace.equals(effectNamespace));
    }

    /** Crafting gems that share the jewellery namespace but are not worn. */
    public static boolean material(String id) {
        return "additional_rpg_jewelry:aquamarine".equals(id) || "additional_rpg_jewelry:malachite".equals(id);
    }

    private static TagKey<Item> tag(String id) {
        return TAGS.computeIfAbsent(id, key -> TagKey.of(RegistryKeys.ITEM, Identifier.of(key)));
    }
}
