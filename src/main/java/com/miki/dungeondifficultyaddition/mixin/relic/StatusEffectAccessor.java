package com.miki.dungeondifficultyaddition.mixin.relic;

import net.minecraft.entity.attribute.EntityAttribute;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.registry.entry.RegistryEntry;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.Map;

/**
 * A status effect's own attribute modifiers: the ones it adds when it lands, which StatusEffectMixin scales. An effect
 * that adds its bonus in its own code (Blightcaller's curses) lists that bonus in forEachAttributeModifier only.
 */
@Mixin(StatusEffect.class)
public interface StatusEffectAccessor {
    @Accessor("attributeModifiers")
    Map<RegistryEntry<EntityAttribute>, StatusEffect.EffectAttributeModifierCreator> dungeonDifficultyAddition$attributeModifiers();
}
