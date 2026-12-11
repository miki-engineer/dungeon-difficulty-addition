package com.miki.dungeondifficultyaddition.config;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.function.Predicate;
import java.util.regex.Pattern;

/**
 * settings.json's {@code accessories} list. Each entry is a mod id ({@code "jewelry"}), an item id
 * ({@code "stormcaller:storm_orb"}) or an item tag ({@code "#c:rings"}). Independent of game registries, so it is
 * checked when settings load and tested without Minecraft.
 */
public final class AccessoryEntries {
    /** Item tag other mods add their accessories to, so they scale without the pack listing them. Shipped empty. */
    public static final String MOD_TAG = "#dungeon_difficulty_addition:accessories";
    /** RPG Series jewellery and relics, plus whatever other mods put in {@link #MOD_TAG}. */
    public static final List<String> DEFAULTS =
            List.of("jewelry", "additional_rpg_jewelry", "relics_rpgs", "more_relics", MOD_TAG);
    private static final Pattern MOD_ID = Pattern.compile("[a-z0-9_.-]+");
    private static final Pattern RESOURCE_ID = Pattern.compile("[a-z0-9_.-]+:[a-z0-9_./-]+");
    private static final AccessoryEntries NONE = new AccessoryEntries(Set.of(), Set.of(), List.of());

    private final Set<String> mods;
    private final Set<String> items;
    private final List<String> tags;

    private AccessoryEntries(Set<String> mods, Set<String> items, List<String> tags) {
        this.mods = mods;
        this.items = items;
        this.tags = tags;
    }

    /** Throws for an entry that is none of the three forms, naming the setting and the entry. */
    public static AccessoryEntries parse(String setting, List<String> entries) {
        if (entries == null || entries.isEmpty()) {
            return NONE;
        }
        var mods = new LinkedHashSet<String>();
        var items = new LinkedHashSet<String>();
        var tags = new LinkedHashSet<String>();
        for (var raw : entries) {
            var entry = raw == null ? "" : raw.trim().toLowerCase(Locale.ROOT);
            if (entry.startsWith("#") && RESOURCE_ID.matcher(entry.substring(1)).matches()) {
                tags.add(entry.substring(1));
            } else if (RESOURCE_ID.matcher(entry).matches()) {
                items.add(entry);
            } else if (MOD_ID.matcher(entry).matches()) {
                mods.add(entry);
            } else {
                throw new IllegalArgumentException("scaling." + setting + ": \"" + raw
                        + "\" is not a mod id (jewelry), an item id (jewelry:gold_ring) or an item tag (#c:rings)");
            }
        }
        return new AccessoryEntries(Set.copyOf(mods), Set.copyOf(items), List.copyOf(new ArrayList<>(tags)));
    }

    public boolean namesMod(String namespace) {
        return namespace != null && mods.contains(namespace);
    }

    /** By mod, item or tag; {@code inTag} answers whether the item is in the tag with that id. */
    public boolean matches(String namespace, String itemId, Predicate<String> inTag) {
        if (namesMod(namespace) || items.contains(itemId)) {
            return true;
        }
        for (var tag : tags) {
            if (inTag.test(tag)) {
                return true;
            }
        }
        return false;
    }

    Set<String> mods() { return mods; }
    Set<String> items() { return items; }
    List<String> tags() { return tags; }
}
