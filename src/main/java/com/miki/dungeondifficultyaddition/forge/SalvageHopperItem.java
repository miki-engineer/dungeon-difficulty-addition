package com.miki.dungeondifficultyaddition.forge;

import net.minecraft.block.Block;
import net.minecraft.item.BlockItem;
import net.minecraft.item.ItemStack;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

import java.util.List;

final class SalvageHopperItem extends BlockItem {
    SalvageHopperItem(Block block, Settings settings) {
        super(block, settings);
    }

    @Override public void appendTooltip(ItemStack stack, TooltipContext context, List<Text> tooltip, TooltipType type) {
        ForgeTooltips.addWrapped(tooltip, Text.translatable("salvage.dungeon_difficulty_addition.salvage_hopper")
                .formatted(Formatting.GRAY));
        if (ForgeTooltips.showDetails()) {
            ForgeTooltips.addWrapped(tooltip, Text.translatable("salvage.dungeon_difficulty_addition.salvage_hopper_hint")
                    .formatted(Formatting.GRAY));
        } else ForgeTooltips.addHint(tooltip);
    }
}
