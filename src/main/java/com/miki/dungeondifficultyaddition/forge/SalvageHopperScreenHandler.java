package com.miki.dungeondifficultyaddition.forge;

import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.HopperScreenHandler;
import net.minecraft.screen.slot.Slot;

/**
 * The vanilla hopper screen, so clients need no new screen. On the server its five slots are
 * swapped for ones that refuse anything but salvageable gear; the client is corrected on sync.
 */
final class SalvageHopperScreenHandler extends HopperScreenHandler {
    SalvageHopperScreenHandler(int syncId, PlayerInventory playerInventory, Inventory inventory) {
        super(syncId, playerInventory, inventory);
        for (int index = 0; index < inventory.size(); index++) {
            var original = slots.get(index);
            var filtered = new Slot(inventory, original.getIndex(), original.x, original.y) {
                @Override public boolean canInsert(ItemStack stack) { return inventory.isValid(getIndex(), stack); }
            };
            filtered.id = original.id;
            slots.set(index, filtered);
        }
    }
}
