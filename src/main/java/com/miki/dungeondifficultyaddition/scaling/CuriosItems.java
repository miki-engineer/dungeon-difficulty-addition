package com.miki.dungeondifficultyaddition.scaling;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.type.capability.ICurioItem;

/**
 * Loaded only when Curios is installed. A Curios item is one with Curios behaviour: an ICurioItem or an item
 * registered with one. Items placed in a slot by tag alone (Realmbound's feather) carry no stats of their own.
 */
final class CuriosItems {
    private CuriosItems() {
    }

    static boolean isCurio(Item item) {
        return item instanceof ICurioItem || CuriosApi.getCurio(new ItemStack(item)).isPresent();
    }
}
