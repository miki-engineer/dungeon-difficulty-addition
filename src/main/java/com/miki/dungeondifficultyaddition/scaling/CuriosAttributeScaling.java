package com.miki.dungeondifficultyaddition.scaling;

import com.google.common.collect.LinkedHashMultimap;
import net.dungeon_difficulty.logic.ItemScaling;
import net.minecraft.entity.attribute.EntityAttribute;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.registry.entry.RegistryEntry;
import net.neoforged.neoforge.common.NeoForge;
import top.theillusivec4.curios.api.SlotAttribute;
import top.theillusivec4.curios.api.event.CurioAttributeModifierEvent;

/**
 * Loaded only when Curios is installed. Scales the Curios stats of listed accessories that the jewellery and
 * relic mixins do not reach (their own ICurioItem classes: Miki's Adornment, Storm Caller, Blightcaller), with
 * the same values and roll as those mixins. Curios fires this for the stats it applies and for its tooltip.
 */
public final class CuriosAttributeScaling {
    private CuriosAttributeScaling() {
    }

    public static void register() {
        NeoForge.EVENT_BUS.addListener(CuriosAttributeScaling::scale);
    }

    private static void scale(CurioAttributeModifierEvent event) {
        var stack = event.getItemStack();
        var level = ItemScaling.getScaleFactor(stack);
        if (level <= 0 || ItemTraits.of(stack).curiosWrapper() || !AccessoryItemScaling.isScalingEnabled(stack)) {
            return;
        }

        var scaled = LinkedHashMultimap.<RegistryEntry<EntityAttribute>, EntityAttributeModifier>create();
        var changed = false;
        for (var entry : event.getModifiers().entries()) {
            var modifier = entry.getValue();
            var attributeId = entry.getKey().getKey().map(key -> key.getValue().toString()).orElse("");
            // Extra slots are counts, not stats; they have no registry id.
            if (entry.getKey().value() instanceof SlotAttribute || attributeId.isEmpty()) {
                scaled.put(entry.getKey(), modifier);
                continue;
            }
            var value = AccessoryItemScaling.configuredCuriosValue(stack, modifier.value(), attributeId, level);
            if (value == modifier.value()) {
                scaled.put(entry.getKey(), modifier);
                continue;
            }
            scaled.put(entry.getKey(), new EntityAttributeModifier(modifier.id(),
                    AccessoryItemScaling.compactCuriosValue(value, modifier.operation()), modifier.operation()));
            changed = true;
        }
        if (!changed) {
            return;
        }
        // Clear and re-add in order, so the tooltip keeps the item's own line order.
        event.clearModifiers();
        scaled.forEach(event::addModifier);
    }
}
