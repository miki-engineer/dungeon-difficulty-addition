package com.miki.dungeondifficultyaddition.gametest;

import com.miki.dungeondifficultyaddition.DungeonDifficultyAddition;
import com.miki.dungeondifficultyaddition.compat.OptionalModSupport;
import com.miki.dungeondifficultyaddition.scaling.AccessoryItemScaling;
import com.mojang.authlib.GameProfile;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.Identifier;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.SlotContext;

import java.nio.charset.StandardCharsets;
import java.util.UUID;

/**
 * Jewelry's curio stats (here a Netherite Sapphire Necklace, +4 max health) scale through Curios' attribute event
 * alone (no hook on Jewelry's own class), and only once.
 * Skipped when Jewelry or Curios is missing.
 */
@GameTestHolder(DungeonDifficultyAddition.MOD_ID)
@PrefixGameTestTemplate(false)
public final class CuriosScalingGameTests {
    private static final Identifier NECKLACE = Identifier.of("jewelry", "netherite_sapphire_necklace");
    private CuriosScalingGameTests() {}

    @GameTest(templateName = "test_empty")
    public static void jewelryStatsScaleOnceThroughCurios(TestContext context) {
        if (!OptionalModSupport.isLoaded("jewelry") || !OptionalModSupport.isLoaded("curios") || !Registries.ITEM.containsId(NECKLACE)) {
            context.complete();
            return;
        }
        var player = FakePlayerFactory.get(context.getWorld(), new GameProfile(
                UUID.nameUUIDFromBytes("dda_curios".getBytes(StandardCharsets.UTF_8)), "dda_curios"));
        var slot = new SlotContext("necklace", player, 0, false, true);
        var id = Identifier.of(DungeonDifficultyAddition.MOD_ID, "gametest_necklace");

        var levelOne = new ItemStack(Registries.ITEM.get(NECKLACE));
        AccessoryItemScaling.applyCommandLevel(levelOne, 1);
        var levelFive = levelOne.copy();
        AccessoryItemScaling.applyCommandLevel(levelFive, 5);

        var base = CuriosApi.getAttributeModifiers(slot, id, levelOne);
        var scaled = CuriosApi.getAttributeModifiers(slot, id, levelFive);
        context.assertTrue(!base.isEmpty(), "The sapphire necklace (+4 max health) has Curios stats to scale. Item " + levelOne.getItem().getClass().getName()
                + ", slots " + CuriosApi.getItemStackSlots(levelOne, context.getWorld()).keySet()
                + ", vanilla attributes " + levelOne.get(net.minecraft.component.DataComponentTypes.ATTRIBUTE_MODIFIERS)
                + ", curio present " + CuriosApi.getCurio(levelOne).isPresent());
        for (var entry : base.entries()) {
            var before = entry.getValue().value();
            if (before <= 0) continue; // Penalties are never scaled.
            var after = scaled.get(entry.getKey()).stream()
                    .filter(modifier -> modifier.id().equals(entry.getValue().id()))
                    .mapToDouble(modifier -> modifier.value()).findFirst().orElse(Double.NaN);
            var ratio = after / before;
            // Four bonus levels at the default 10% each (±5% roll): about 1.4. Scaled twice would be about 1.96.
            context.assertTrue(ratio > 1.3 && ratio < 1.5, entry.getKey().getIdAsString() + ": level 5 should be about 1.4x level 1, got "
                    + before + " -> " + after);
        }
        context.complete();
    }
}
