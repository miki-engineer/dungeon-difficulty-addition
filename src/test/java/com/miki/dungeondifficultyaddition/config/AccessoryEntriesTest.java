package com.miki.dungeondifficultyaddition.config;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;
import java.util.function.Predicate;

import static org.junit.jupiter.api.Assertions.*;

class AccessoryEntriesTest {
    private static final Predicate<String> NO_TAGS = tag -> false;

    @Test void defaultsAreTheRpgJewelryAndRelicMods() {
        var entries = AccessoryEntries.parse("accessories", AccessoryEntries.DEFAULTS);
        for (var mod : List.of("jewelry", "additional_rpg_jewelry", "relics_rpgs", "more_relics")) {
            assertTrue(entries.matches(mod, mod + ":any_item", NO_TAGS), mod);
            assertTrue(entries.namesMod(mod), mod);
        }
        assertFalse(entries.matches("minecraft", "minecraft:diamond", NO_TAGS));
        // Other mods' accessories scale only once listed.
        for (var mod : List.of("realmboundcore", "mikis_adornment", "stormcaller"))
            assertFalse(entries.matches(mod, mod + ":any_item", NO_TAGS), mod);
        // An unrelated mod named "relics" is not one of them.
        assertFalse(entries.namesMod("relics"));
        // Other mods opt in by tagging their items; nothing else in the tag list.
        assertEquals(List.of("dungeon_difficulty_addition:accessories"), entries.tags());
        assertTrue(entries.matches("stormcaller", "stormcaller:storm_ring",
                tag -> tag.equals("dungeon_difficulty_addition:accessories")));
    }

    @Test void entriesAreModsItemsOrTags() {
        var entries = AccessoryEntries.parse("accessories",
                List.of("stormcaller", " Blightcaller:Witchbone_Ring ", "#c:rings", "#curios:necklace"));
        assertEquals(Set.of("stormcaller"), entries.mods());
        assertEquals(Set.of("blightcaller:witchbone_ring"), entries.items());
        assertEquals(List.of("c:rings", "curios:necklace"), entries.tags());
    }

    @Test void itemAndTagEntriesMatchOnlyTheirItems() {
        var entries = AccessoryEntries.parse("accessories", List.of("blightcaller:witchbone_ring", "#c:rings"));
        assertTrue(entries.matches("blightcaller", "blightcaller:witchbone_ring", NO_TAGS));
        assertFalse(entries.matches("blightcaller", "blightcaller:rotheart_ring", NO_TAGS));
        assertTrue(entries.matches("othermod", "othermod:ring", "c:rings"::equals));
        assertFalse(entries.matches("othermod", "othermod:ring", "c:necklaces"::equals));
        // Only a mod entry names a mod, so an item entry's spell effects grow through the relic's own mod.
        assertFalse(entries.namesMod("blightcaller"));
    }

    @Test void anEmptyOrMissingListMatchesNothing() {
        for (var entries : new AccessoryEntries[]{AccessoryEntries.parse("accessories", null),
                AccessoryEntries.parse("accessories", List.of())}) {
            assertFalse(entries.matches("relics_rpgs", "relics_rpgs:any_relic", tag -> true));
            assertFalse(entries.namesMod("relics_rpgs"));
        }
    }

    @Test void badEntriesAreRejectedWhenSettingsLoad() {
        for (var bad : new String[]{"", "two words", "#rings", "a:b:c", "mod:"}) {
            var error = assertThrows(IllegalArgumentException.class,
                    () -> AccessoryEntries.parse("accessories", List.of("jewelry", bad)), bad);
            assertTrue(error.getMessage().startsWith("scaling.accessories: \"" + bad + "\""), error.getMessage());
        }
        assertThrows(IllegalArgumentException.class,
                () -> AccessoryEntries.parse("accessories", java.util.Arrays.asList("relics_rpgs", null)));
    }
}
