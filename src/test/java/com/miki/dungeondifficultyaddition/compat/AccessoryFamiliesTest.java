package com.miki.dungeondifficultyaddition.compat;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class AccessoryFamiliesTest {
    @Test void rawCraftingGemsAreExcludedButWearablesAreNot() {
        assertTrue(AccessoryFamilies.material("additional_rpg_jewelry:aquamarine"));
        assertTrue(AccessoryFamilies.material("additional_rpg_jewelry:malachite"));
        assertFalse(AccessoryFamilies.material("additional_rpg_jewelry:aquamarine_ring"));
        assertFalse(AccessoryFamilies.material("additional_rpg_jewelry:malachite_necklace"));
    }
}
