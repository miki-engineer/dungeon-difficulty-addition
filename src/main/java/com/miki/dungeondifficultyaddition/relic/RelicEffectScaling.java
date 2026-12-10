package com.miki.dungeondifficultyaddition.relic;

import com.miki.dungeondifficultyaddition.compat.AccessoryFamilies;
import com.miki.dungeondifficultyaddition.config.AccessoryScalingConfig;
import com.miki.dungeondifficultyaddition.scaling.AccessoryItemScaling;
import com.miki.dungeondifficultyaddition.scaling.ItemTraits;
import com.miki.dungeondifficultyaddition.scaling.LevelBonus;
import net.dungeon_difficulty.config.Config;
import net.dungeon_difficulty.logic.ItemScaling;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.entry.RegistryEntry;
import net.spell_engine.api.spell.Spell;
import net.spell_engine.internals.container.SpellContainerSource;

import java.util.ArrayDeque;
import java.util.Deque;

public final class RelicEffectScaling {
    public static final String DAMAGE = "spell_engine:damage";
    public static final String HEALING = "spell_engine:healing";
    public static final String DURATION = "spell_engine:duration";
    public static final String COOLDOWN = "spell_engine:cooldown";
    public static final String PROC_CHANCE = "spell_engine:proc_chance";
    public static final String RANGE = "spell_engine:range";
    public static final String RADIUS = "spell_engine:radius";

    /** The level a running relic spell grows by, and the relic's mod, whose own status effects grow with it. */
    private record Scope(int level, String relicNamespace) {
        static final Scope NONE = new Scope(0, null);
    }

    private static final ThreadLocal<Deque<Scope>> ACTIVE_RELIC_SCOPES =
            ThreadLocal.withInitial(ArrayDeque::new);

    private RelicEffectScaling() {
    }

    public static void push(PlayerEntity player, RegistryEntry<Spell> spellEntry) {
        ACTIVE_RELIC_SCOPES.get().push(relicScope(player, spellEntry));
    }

    /** For a spell shown or measured from its source item: the item's level when it is a relic. */
    public static void push(ItemStack sourceStack) {
        var level = scaledRelicLevel(sourceStack);
        ACTIVE_RELIC_SCOPES.get().push(level > 0 ? new Scope(level, ItemTraits.of(sourceStack).namespace()) : Scope.NONE);
    }

    public static void pop() {
        var scopes = ACTIVE_RELIC_SCOPES.get();
        if (!scopes.isEmpty()) {
            scopes.pop();
        }
    }

    /**
     * Push/pop pairs are HEAD/RETURN injections, and RETURN is skipped when another mod throws
     * mid-spell. Called at the start of every tick, when no spell scope can be active, so a
     * leaked level never keeps scaling unrelated effects and radii.
     */
    public static void reset() {
        ACTIVE_RELIC_SCOPES.get().clear();
    }

    public static int currentLevel() {
        var scopes = ACTIVE_RELIC_SCOPES.get();
        return scopes.isEmpty() ? 0 : scopes.peek().level();
    }

    /** Whether a status effect applied now grows: a relic spell is running and the effect is its relic's kind. */
    public static boolean scalesEffect(String effectNamespace) {
        var scopes = ACTIVE_RELIC_SCOPES.get();
        var scope = scopes.isEmpty() ? Scope.NONE : scopes.peek();
        return scope.level() > 0 && AccessoryFamilies.relicEffect(effectNamespace, scope.relicNamespace());
    }

    public static double scaledValue(String attributeId, double baseValue, int level) {
        var bonusLevels = LevelBonus.bonusLevels(level);
        // A negative value can be a drawback (-30% movement speed) or a benefit (-65% damage
        // taken, which would pass -100% within a few levels). Keep both at base, like equipment.
        if (bonusLevels <= 0 || baseValue < 0D) {
            return baseValue;
        }

        var config = AccessoryScalingConfig.get();
        var scaledValue = baseValue;

        for (var modifier : config.modifiers()) {
            if (!AccessoryItemScaling.matchesAttribute(attributeId, modifier.attribute)) {
                continue;
            }

            // Keep active-effect runtime values and tooltips identical.
            var scaling = modifier.value * bonusLevels + modifier.offset;
            scaledValue += modifier.operation == Config.Operation.ADDITION
                    ? scaling
                    : baseValue * scaling;
        }

        return scaledValue;
    }

    public static float scaledValue(String attributeId, float baseValue) {
        return (float) scaledValue(attributeId, baseValue, currentLevel());
    }

    public static float scaledCooldown(float baseValue, int level) {
        var potency = scaledValue(COOLDOWN, 1D, level);
        return potency > 0D ? (float) (baseValue / potency) : baseValue;
    }

    public static float scaledProcChance(float baseValue) {
        var scaled = scaledValue(PROC_CHANCE, baseValue, currentLevel());
        return (float) Math.max(0D, Math.min(1D, scaled));
    }

    public static int level(PlayerEntity player, RegistryEntry<Spell> spellEntry) {
        return relicScope(player, spellEntry).level();
    }

    public static int level(ItemStack stack) {
        return scaledRelicLevel(stack);
    }

    private static Scope relicScope(PlayerEntity player, RegistryEntry<Spell> spellEntry) {
        if (player == null || !relicScalingEnabled()) {
            return Scope.NONE;
        }

        var spellId = spellEntry.getKey()
                .map(key -> key.getValue())
                .orElse(null);
        if (spellId == null || !AccessoryFamilies.mayBeRelicSpell(spellId.getNamespace())) {
            return Scope.NONE;
        }

        // Spell Engine merges one spell granted by several items, so no single item casts it.
        // Use the best equipped copy: the first source depended on slot order and could leave
        // damage at level 1 while the tooltip of a level 10 copy showed scaled values.
        // Only relics count, and only for spells they grow, so a class weapon's spells never do.
        var spellIdText = spellId.toString();
        var best = Scope.NONE;
        for (var source : SpellContainerSource.getSpellsOf(player).sources()) {
            var container = source.container();
            if (container == null || !container.spell_ids().contains(spellIdText)) {
                continue;
            }
            var stack = source.itemStack();
            var level = scaledRelicLevel(stack);
            if (level > best.level() && AccessoryFamilies.relicSpell(stack, spellId.getNamespace())) {
                best = new Scope(level, ItemTraits.of(stack).namespace());
            }
        }
        return best;
    }

    // Also gates the stack-based path used by cooldowns, estimates and spell tooltips.
    private static int scaledRelicLevel(ItemStack stack) {
        if (stack == null || stack.isEmpty() || !relicScalingEnabled()) {
            return 0;
        }

        if (!AccessoryFamilies.relic(stack)) {
            return 0;
        }

        return Math.max(0, ItemScaling.getScaleFactor(stack));
    }

    private static boolean relicScalingEnabled() {
        var config = AccessoryScalingConfig.get();
        return config.enabled && config.scale_relics;
    }
}
