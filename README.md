# Dungeon Difficulty Additions

A NeoForge mod for Minecraft 1.21.1 that expands
[Dungeon Difficulty](https://www.curseforge.com/minecraft/mc-mods/dungeon-difficulty) loot scaling.

## What It Does

- Scales jewellery and relics with the local dungeon level: Jewelry and Relics by default,
  and any other mod's worn accessories you list. Relics are found by themselves.
- Scales damage, healing, duration, cooldown, proc chance, range, and radius.
- Shows the scaled values directly in item tooltips.
- Supports fixed levels for boss drops, crafted items, and other modded equipment.
- Supports JEI and EMI recipe-output previews.
- Optionally applies dungeon damage penalties based on your gear score, shown in the inventory.
- Salvage leveled equipment on vanilla anvils and upgrade equipment with Ascension Gems.

Level `1` is the item's base stats. Scaling bonuses begin at level `2`, so a level 5
item has four levels of bonus. Items rolled by older versions re-roll once at their
current level the next time they are in a player's inventory.

Dungeon Difficulty mobs follow the same rule: a level 1 mob has vanilla stats and drops
vanilla experience, and spawners in level 1 zones keep their vanilla settings. Mob,
experience and spawner bonuses also begin at level `2`. Mobs that already spawned
keep their stats until they despawn or are replaced.

This level 1 rule is tied to `minimum_equipment_level_enabled` (on by default). Turning
it off, or turning off `enabled`, restores Dungeon Difficulty's original math for both
equipment and mobs, where level 1 already has one level of bonus. Changing the setting
re-rolls existing equipment once, so its stats match the new math.

## Requirements

- Minecraft 1.21.1
- NeoForge 21.1 or newer
- Dungeon Difficulty 3.8.0 or newer

Optional integrations:

- Jewelry 2.3.2 or newer
- Relics (RPG Series) 1.3.0 or newer
- Additional Jewelry
- More Relics
- Spell Engine 1.10.1 or newer
- Curios (or Accessories)
- JEI or EMI

## Installation

1. Install NeoForge and Dungeon Difficulty.
2. Add this mod and any optional integration mods to the `mods` folder.
3. Start Minecraft once to generate the config files.

The configs are created in:

```text
config/dungeon_difficulty_addition/
├── settings.json
└── fixed_item_levels.json
```

`settings.json` contains three sections: `scaling`, `encounters`, and `anvil`.

## Command

Operators can give a player an item at any positive level:

```text
/dda give <player> <item> <level>
```

Example:

```text
/dda give @s minecraft:diamond_sword 5
```

Items configured in `fixed_item_levels.json` always use their configured fixed
level, even when the command requests a different level. Items that cannot be
scaled, such as blocks, are refused.

## Accessory Settings

The `scaling` section in `settings.json` controls accessory scaling and tooltip display.
The following is the content of that section, not the whole settings file:

```jsonc
{
  // Enables this section's scaling features, not the independent anvil/readiness systems.
  "enabled": true,
  // Gives unlevelled equipment level 1 and makes level 1 base stats for equipment
  // and mobs (bonuses from level 2). Requires enabled = true.
  "minimum_equipment_level_enabled": true,
  // Scales the listed accessories that are not relics.
  "scale_jewelry": true,
  // Scales the listed relics (worn in Spell Engine's trinket slot), and the spells they hold.
  "scale_relics": true,
  // Accessories that scale: mod ids, item ids or #item tags.
  "accessories": ["jewelry", "additional_rpg_jewelry", "relics_rpgs", "more_relics"],
  // Prevents duplicate accessory stat lines.
  "merge_accessory_modifiers": true,
  // Shows scaled values in tooltips.
  "show_compat_tooltip": true,
  // Controls stat scaling per level. Supports attribute IDs and regex.
  "attributes": [
    {
      "attribute": ".*",
      "operation": "MULTIPLY_BASE",
      "randomness": 0.05,
      "value": 0.1,
      "offset": 0.0
    }
  ]
}
```

With `value: 0.1`, an item gains roughly 10% of its base value per level above 1.
For example, a 20% effect at level 4 becomes 26% before randomness.
Cooldowns scale inversely, so higher levels reduce them instead.

`accessories` takes three kinds of entry: a mod id (`"jewelry"`), an item id
(`"stormcaller:storm_orb"`) or an item tag (`"#c:rings"`). Only Curios or Accessories
items ever match (not items put in a slot by a slot tag alone), so listing a mod never
scales its weapons, armour or materials; Dungeon Difficulty scales weapons and armour
itself.

A listed item is a relic when it is in Spell Engine's trinket tag
(`#spell_engine:spell_trinket`); every other listed item scales like jewellery.
`scale_jewelry` and `scale_relics` turn everything for their items on or off together:
worn stats, spell effects, cooldowns and tooltips.

A relic grows the spells in its own spell container, and the status effects of its own
mod that those spells apply; the status effects of a mod listed by its id grow too. A
spell held by a class weapon or a spell book never grows, so a mod with both relics and
rings is listed once:

```json
"accessories": ["jewelry", "additional_rpg_jewelry", "relics_rpgs", "more_relics",
  "stormcaller", "blightcaller"]
```

A status effect grows through the attribute bonuses it carries as an effect. A bonus a mod
adds in its own code keeps its base value, and so does its tooltip: Blightcaller's curses,
such as the Wailing Skull's Enfeeble, do not grow.

### For Mod Authors

Add your rings, necklaces and relics to the item tag `dungeon_difficulty_addition:accessories`
and they scale in every pack, with no config change: Dungeon Difficulty Addition always reads
this tag, whatever the pack's `accessories` list says. It is a plain data file in your mod, so
your mod does not need Dungeon Difficulty Addition installed:

```json
// data/dungeon_difficulty_addition/tags/item/accessories.json
{ "values": ["yourmod:storm_ring", "yourmod:storm_orb"] }
```

Relics are told apart by Spell Engine's `#spell_engine:spell_trinket` tag, as above. If your mod applies an
item's power in its own code, `com.miki.dungeondifficultyaddition.api.DdaApi` gives its level
(`itemLevel`, `bonusLevels`) and scales a value with the pack's rules (`scaledValue`).

## Anvil Settings

The `anvil` section in `settings.json` controls salvaging and ascension upgrades:

```json
{
  "enabled": true,
  "upgrade_xp_levels": 5,
  "gold_max_level": 3,
  "diamond_max_level": 5,
  "gold_durability": 32,
  "diamond_durability": 1561,
  "netherite_durability": 2031
}
```

These are the 2.2.0 defaults.
The cost accepts 1–39 XP levels; it is not the equipment's target level.
`enabled` controls both salvaging and gem upgrades. Hammer level limits and durability
are independent: gold defaults to level 3, diamond to level 5, and netherite has no salvage cap.

### Salvaging and Upgrading

1. Sneak-right-click a vanilla anvil with leveled equipment to place one item.
2. Strike it three times with a suitable Salvage Hammer to receive one matching-level fragment.
3. Craft four matching-type, matching-level fragments in four separate slots into one Ascension Gem.
4. Put equipment on the left and its matching gem on the right of a normal anvil.

Upgrades advance exactly one level: level 3 equipment needs a level 4 gem.
Each upgrade consumes one gem and, by default, 5 XP levels. Fixed-level equipment upgrades
from its fixed level, and the upgraded level is kept even though the fixed rule still matches.
Sneak-right-click with an empty hand to retrieve placed equipment before salvaging finishes.
A **Salvage Hopper** (crafted like a hopper, with a trapped chest instead of a chest) on top of the anvil places leveled
equipment for you, one item at a time: the next item waits until the current one is salvaged or
retrieved. It only holds leveled equipment, so it pulls just the gear from a chest above and picks
up gear thrown on top, leaving everything else behind. Ordinary hoppers do not feed anvils.

Gems and fragments show a display-only Power Level; they are not scaled equipment.
Hold Shift for gem and hammer usage details. 

## Fixed Item Levels

Use `fixed_item_levels.json` to force specific items to a chosen level:

```jsonc
{
  // Add any level number here.
  // Put item IDs or regex patterns in its list.
  // The highest matching level wins.
  "levels": {
    "3": [
      "example_mod:boss_weapon"
    ],
    "20": [
      "example_mod:endgame_relic",
      "another_mod:.*sword.*"
    ]
  }
}
```

Any positive whole-number level is supported.
Exact item IDs and Java regular expressions can be used. If several rules match,
the highest level wins.

Fixed levels work on loot, boss drops, crafted items, commands, ground items,
and items already held in an inventory.

## Encounter Settings

The `encounters` section in `settings.json` controls equipment requirements and dungeon damage penalties.
The example below shows this section's contents.
This feature is **disabled by default** and is independent of accessory scaling.

```jsonc
{
  "player_readiness": {
    // Enables equipment readiness and its damage rules.
    "enabled": false,
    // Level used for items without a Dungeon Difficulty level marker.
    "unmarked_item_level": 0,
    // Adds 25% damage taken per level your gear score is below the mob.
    "incoming_penalty_per_level": 0.25,
    // Enables the gear score requirement for damage dealt.
    "outgoing_penalty_enabled": true,
    // Removes 10% damage dealt per level your gear score is below the mob.
    "outgoing_penalty_per_level": 0.10,
    // Limits the outgoing damage reduction to 90%.
    "maximum_outgoing_reduction": 0.90
  },
  // Dungeon Difficulty encounter scopes that use these rules.
  "scopes": ["dungeon", "heroic"],
  // Highest level used in readiness calculations.
  "max_level": 1000
}
```

### Gear Score

Your gear score is one number for both damage taken and damage dealt: the
average level of your four armor slots and your weapon, which counts twice. The
weapon is the one in your main hand; while you hold food, blocks or a torch, the
last weapon you held still counts, so your score does not drop mid-fight. A
pickaxe, shovel or hoe takes the weapon's place only when it is higher, so tools
can raise your score but never lower it, and without a weapon your best tool
keeps counting. Holding a weapon always counts that weapon, even a weaker one.
An empty armor slot, or nothing held since joining, counts as level 0.

While level 1 is base stats (`minimum_equipment_level_enabled`), every player starts
at gear score 1: the score never drops below 1, so level 1 zones never penalise
anyone. Empty slots still lower a score that is above 1.

Worn functional Curios count only when they raise your score, highest first, so
an old low-level ring never makes you weaker. Empty and cosmetic Curios slots
never count.

The score is not rounded, so every upgraded piece lowers the penalties a little.
For example, level 4 armor, a level 5 weapon and two level 5 rings give a gear
score of `(4 × 4 + 5 × 2 + 5 + 5) / 8 = 4.5`. Adding a level 1 ring changes
nothing. A few high-level accessories cannot make up for low-level armor.

While readiness is enabled, a small tab with a sword icon on top of the survival
inventory shows your gear score. Hover over it for a short explanation.

### Damage Multipliers

Against a level 5 mob, gear score 4.5 is half a missing level:

- Damage taken, with `incoming_penalty_per_level: 0.25`: `1 + 0.5 × 0.25 = 1.125`,
  or 12.5% more.
- Damage dealt, with `outgoing_penalty_per_level: 0.10`: `1 − 0.5 × 0.10 = 0.95`,
  or 5% less. The reduction cannot exceed `maximum_outgoing_reduction`.

Gear score 5 or higher removes both penalties.

### Checking Your Settings

Use `/dda_readiness` to see each counted slot's level and your gear score.
`/dda_readiness encounter <target>` also previews the incoming and outgoing
multipliers for that mob.
In Survival with cheats/operator permission,
use `/dda_damage_debug on` to log your next 20 incoming or outgoing hits in chat
and `logs/latest.log`. Use `/dda_damage_debug off` to stop early.

## License

All Rights Reserved.
