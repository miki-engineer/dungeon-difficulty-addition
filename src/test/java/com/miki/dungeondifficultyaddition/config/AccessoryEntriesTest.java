package com.miki.dungeondifficultyaddition.config;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;
import java.util.function.Predicate;

import static org.junit.jupiter.api.Assertions.*;

class AccessoryEntriesTest {
    private static final Predicate<String> NO_TAGS = tag -> false;

    @Test void defaultJewelryCoversRpgJewelryAndThePacksAccessories() {
        var jewelry = AccessoryEntries.parse("jewelry_mods", AccessoryEntries.DEFAULT_JEWELRY);
        for (var mod : List.of("jewelry", "additional_rpg_jewelry", "realmboundcore", "mikis_adornment"))
            assertTrue(jewelry.matches(mod, mod + ":any_ring", NO_TAGS), mod);
        assertFalse(jewelry.matches("relics_rpgs", "relics_rpgs:any_relic", NO_TAGS));
        assertFalse(jewelry.matches("minecraft", "minecraft:diamond", NO_TAGS));
    }

    @Test void defaultRelicsAreTheRpgRelicMods() {
        var relics = AccessoryEntries.parse("relic_items", AccessoryEntries.DEFAULT_RELICS);
        assertTrue(relics.namesMod("relics_rpgs"));
        assertTrue(relics.namesMod("more_relics"));
        // An unrelated mod named "relics" is not one of them.
        assertFalse(relics.namesMod("relics"));
        assertFalse(relics.namesMod("additional_rpg_jewelry"));
        assertFalse(relics.hasItemEntries());
    }

    @Test void entriesAreModsItemsOrTags() {
        var entries = AccessoryEntries.parse("jewelry_mods",
                List.of("stormcaller", " Blightcaller:Witchbone_Ring ", "#c:rings", "#curios:necklace"));
        assertEquals(Set.of("stormcaller"), entries.mods());
        assertEquals(Set.of("blightcaller:witchbone_ring"), entries.items());
        assertEquals(List.of("c:rings", "curios:necklace"), entries.tags());
        assertTrue(entries.hasItemEntries());
    }

    @Test void itemAndTagEntriesMatchOnlyTheirItems() {
        var entries = AccessoryEntries.parse("jewelry_mods", List.of("blightcaller:witchbone_ring", "#c:rings"));
        assertTrue(entries.matches("blightcaller", "blightcaller:witchbone_ring", NO_TAGS));
        assertFalse(entries.matches("blightcaller", "blightcaller:rotheart_ring", NO_TAGS));
        assertTrue(entries.matches("othermod", "othermod:ring", "c:rings"::equals));
        assertFalse(entries.matches("othermod", "othermod:ring", "c:necklaces"::equals));
    }

    @Test void relicsNamedByItemGrowOnlyThoseRelicsNotTheirModsClassSpells() {
        var relics = AccessoryEntries.parse("relic_items", List.of("relics_rpgs", "more_relics",
                "stormcaller:static_lodestone", "stormcaller:storm_orb", "stormcaller:caged_ball_lightning"));
        assertTrue(relics.matchesByItem("stormcaller:storm_orb", NO_TAGS));
        assertFalse(relics.matchesByItem("stormcaller:stormheart_ring", NO_TAGS));
        assertFalse(relics.matchesByItem("stormcaller:stormbringer_staff", NO_TAGS));
        // Storm Caller's spells are not grown by their mod's name, only through the listed relics.
        assertFalse(relics.namesMod("stormcaller"));
        // Relics listed by mod still grow as before 2.5, but not by item.
        assertTrue(relics.namesMod("relics_rpgs"));
        assertFalse(relics.matchesByItem("relics_rpgs:any_relic", NO_TAGS));
    }

    @Test void anEmptyOrMissingListMatchesNothing() {
        for (var entries : new AccessoryEntries[]{AccessoryEntries.parse("relic_items", null),
                AccessoryEntries.parse("relic_items", List.of())}) {
            assertFalse(entries.matches("relics_rpgs", "relics_rpgs:any_relic", tag -> true));
            assertFalse(entries.hasItemEntries());
        }
    }

    @Test void badEntriesAreRejectedWhenSettingsLoad() {
        for (var bad : new String[]{"", "two words", "#rings", "a:b:c", "mod:"}) {
            var error = assertThrows(IllegalArgumentException.class,
                    () -> AccessoryEntries.parse("jewelry_mods", List.of("jewelry", bad)), bad);
            assertTrue(error.getMessage().startsWith("scaling.jewelry_mods: \"" + bad + "\""), error.getMessage());
        }
        assertThrows(IllegalArgumentException.class,
                () -> AccessoryEntries.parse("relic_items", java.util.Arrays.asList("relics_rpgs", null)));
    }
}
