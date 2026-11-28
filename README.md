# td-vanilla-structures

Fabric mods for **Minecraft 26.3** that make the vast, realistic landscapes of
[Terrain Diffusion](https://github.com/deforcy/terrain-diffusion-mc_deforce) worth exploring.

| Mod | Jar | In short |
|---|---|---|
| [**Terrain Diffusion Vast Structures**](#terrain-diffusion-vast-structures) (`td_vast_structures`) | [`releases/td-vast-structures-1.0.3+26.3.jar`](releases/td-vast-structures-1.0.3+26.3.jar) | Retunes **vanilla** structures for vast terrain and adds explorer camps. Works in **every** world. |
| [**Terrain Diffusion Expeditions**](#terrain-diffusion-expeditions) (`td_expeditions`) | [`releases/td-expeditions-1.2.0+26.3.jar`](releases/td-expeditions-1.2.0+26.3.jar) | **Ten new structures**: four multi-chunk megastructures and six smaller ones. Generates **only in Terrain Diffusion worlds** by default. |

Install either mod or both. They share a library, **TD Core** (`td_core`), which is nested inside each jar, so you never
install it separately. With both installed, Fabric loads one copy (the newest).

## Requirements & installation

| | Version |
|---|---|
| Minecraft | 26.3 |
| Fabric Loader | 0.20.1 or newer |
| Fabric API | 0.167.0+26.3 or newer |
| Java | 25 |
| Terrain Diffusion | required for Expeditions to generate anything; optional for Vast Structures |

1. Install Fabric Loader for Minecraft 26.3 and put **Fabric API** in your `mods` folder.
2. Download the jar(s) you want from [`releases/`](releases/) and drop them into `mods`. Each file is a complete,
   ready-to-use mod.
3. Create a world with the Terrain Diffusion world preset. Changes only apply to chunks generated after installing.

## Commands

**Neither mod adds new commands.** The structures work with these vanilla commands (operator permission required):

| Command | Works with | What it does |
|---|---|---|
| `/locate structure <id>` | vanilla structures; Expeditions megastructures | Finds the nearest one. Feature structures (the six smaller Expeditions structures and the explorer camp) can't be located; that's a vanilla limitation for features. |
| `/place structure <id> [pos]` | vanilla structures; Expeditions megastructures | Generates one at the chunk of `pos`, if its planner finds suitable terrain there. |
| `/place feature <id> [pos]` | Expeditions feature structures; explorer camp | Builds one near `pos`, if the site meets its terrain rules. |
| `/loot give @s loot <table>` | every loot table below | Gives you a roll of a chest's loot. |
| `/datapack list enabled` | Vast Structures | Shows the built-in pack `td_vast_structures:vast_structures` (always enabled). |

All IDs:

```
# Expeditions megastructures (/locate structure, /place structure)
td_expeditions:great_hall          td_expeditions:titans_stairway
td_expeditions:valley_aqueduct     td_expeditions:caldera_colosseum

# Expeditions feature structures (/place feature)
td_expeditions:sky_watcher_observatory   td_expeditions:cliff_mine_entrance
td_expeditions:abandoned_lumber_mill     td_expeditions:canyon_barricade
td_expeditions:highland_cairn            td_expeditions:leviathan_ribcage

# Vast Structures feature (/place feature)
td_vast_structures:explorer_camp

# Loot tables (/loot give @s loot ...)
td_expeditions:chests/great_hall_vault   td_expeditions:chests/sky_citadel
td_expeditions:chests/aqueduct_fortress  td_expeditions:chests/colosseum_vault
td_expeditions:chests/observatory        td_expeditions:chests/cliff_mine
td_expeditions:chests/lumber_mill        td_expeditions:chests/canyon_barricade
td_expeditions:chests/traveler_bunker    td_expeditions:chests/excavation
td_vast_structures:chests/explorer_camp
```

In a non-Terrain Diffusion world, Expeditions refuses to generate anything by default: `/locate` finds nothing and
`/place` fails. Set `onlyInTerrainDiffusion` to `false` in the [config](#configuration-configtd_expeditionsjson) to
test it in a normal world.

---

## Terrain Diffusion Vast Structures

**Mod ID:** `td_vast_structures`. **Works in:** every world, Terrain Diffusion or not.

A built-in, always-enabled datapack (`td_vast_structures:vast_structures`) changes where and how often **vanilla**
structures generate, and adds one new small feature, the explorer camp. Nothing needs to be installed or enabled by
hand.

### Vanilla structures in more biomes
Terrain Diffusion makes huge biomes with broad elevation changes, and vanilla's narrow biome lists left most of them
empty. Each structure keeps its vanilla biomes and gains these:

| Structure | Added biomes |
|---|---|
| Plains village | sunflower plains, windswept hills, windswept forest, windswept gravelly hills, forest, flower forest, birch forest, dappled forest, cherry grove, Terrain Diffusion's sparse forest |
| Taiga village | all taigas (incl. snowy and old-growth), windswept forest, Terrain Diffusion's sparse taiga |
| Savanna village | savanna plateau, windswept savanna, wooded badlands |
| Desert village | badlands, eroded badlands, wooded badlands |
| Snowy village | ice spikes, snowy taiga, grove, snowy slopes, Terrain Diffusion's sparse snowy taiga |
| Pillager outpost | all Overworld land except mushroom fields (no oceans or rivers) |
| Ruined portal (standard and mountain) | all Overworld land (no oceans or rivers) |
| Trail ruins | all forests, taigas, jungles, windswept hills, rivers |
| Igloo | grove, ice spikes, snowy beach, Terrain Diffusion's sparse snowy taiga |
| Swamp hut | mangrove swamp |
| Desert pyramid | badlands, eroded badlands |
| Jungle temple | all jungles (adds sparse jungle) |

Terrain Diffusion's custom biomes (`forest_sparse`, `taiga_sparse`, `snowy_taiga_sparse`) are also added to
`#minecraft:is_overworld`, `#minecraft:is_forest` and `#minecraft:is_taiga`. Other vanilla structures that use those
tags, such as mineshafts and strongholds, can then appear there too. All Terrain Diffusion entries are optional, so
worlds without it load normally.

### Foundations on steep terrain
Minecraft builds stone and dirt foundations under these structures instead of leaving them floating on slopes:

| Structure | Terrain adaptation |
|---|---|
| All five villages, standard ruined portal | `beard_thin` |
| Pillager outpost, desert pyramid, jungle temple | `beard_box` (a full foundation box) |

### Denser spacing
Spacing and separation (in chunks) are about 30% lower, so vast terrain has steady points of interest:

| Structure set | Spacing | Separation |
|---|---|---|
| Villages | 34 → **24** | 8 → **6** |
| Pillager outposts | 32 → **22** | 8 → **6** |
| Ruined portals | 40 → **28** | 15 → **10** |
| Trail ruins | 34 → **24** | 8 → **6** |
| Desert pyramids, jungle temples, igloos, swamp huts | 32 → **22** | 8 → **6** |
| Shipwrecks | 24 → **17** | 4 → **3** |

### Explorer camp (`td_vast_structures:explorer_camp`)
| | |
|---|---|
| **Size** | 7×7 blocks, up to 3 tall |
| **Where** | Any Overworld land biome (not oceans or rivers) |
| **Rarity** | About 1 per 80 chunks (random, not a grid) |
| **Conditions** | Dry, sturdy ground (not leaves, logs or ice); the 7×7 footprint must be within 2 blocks of the centre's height |
| **Contents** | A campfire (lit 70% of the time) on a coarse-dirt and gravel patch, a crumbling cobblestone ruin wall, a lantern on a wall post, a spruce log bench, and a supply barrel |

**Loot (`td_vast_structures:chests/explorer_camp`), from four independent pools:**
- **Food, 2–3 rolls:** bread, cooked beef, porkchop, mutton or chicken, baked potatoes.
- **Supplies, 2–4 rolls:** torches, coal, copper ingots, iron ingots, arrows, leather.
- **Gear, 1 roll:** a compass, an empty map, worn leather boots or worn iron boots (12% nothing).
- **Treasure, 1 roll:** 1–3 emeralds (27%) or a golden apple (9%).

---

## Terrain Diffusion Expeditions

**Mod ID:** `td_expeditions`. **Works in:** Terrain Diffusion worlds only, by default.

Ten new structures in two kinds:
- **Four megastructures:** real multi-chunk Minecraft structures, generated chunk by chunk like villages. You can
  `/locate` them.
- **Six feature structures:** smaller builds that fit within a few chunks.

All are built in 3D with weathered block palettes, walls recessed behind structural pillars, stair and slab trim,
foundations down to solid ground, air carved out of hillsides, and rotation to any of the four directions.

### Terrain Diffusion only
- **Megastructures:** planning stops before any terrain is sampled in a non-Terrain Diffusion world, so `/locate` and
  `/place` find nothing.
- **Feature structures:** the placement step emits no positions, and each structure checks again before placing a
  single block.

Terrain Diffusion has no chunk generator class of its own. Its world preset uses the vanilla `minecraft:noise`
generator with Terrain Diffusion noise settings (`terrain-diffusion-mc:terrain_diffusion`) and a Terrain Diffusion
biome source. TD Core's `TerrainDiffusionDetector` checks the noise-settings key, then the generator and biome-source
class names.

### Megastructures

<table>
<tr>
<td><img src="docs/previews/titans_stairway.png" alt="Titan's Stairway" width="280"></td>
<td><img src="docs/previews/valley_aqueduct.png" alt="Valley Aqueduct" width="280"></td>
<td><img src="docs/previews/caldera_colosseum.png" alt="Caldera Colosseum" width="280"></td>
</tr>
</table>

*Previews show only the blocks each structure places, on synthetic test terrain, with natural rock and foundation
fill hidden.*

#### Mountain Great Hall & Cliffside Clan Village (`td_expeditions:great_hall`)
A colossal chieftain's hall carved deep into a steep mountain, high above a separate village at the mountain's foot.

<table>
<tr>
<td><img src="docs/previews/great_hall.png" alt="Great Hall exterior" width="420"></td>
<td><img src="docs/previews/great_hall_interior.png" alt="Great Hall interior" width="420"></td>
</tr>
</table>

| | |
|---|---|
| **Size** | Hall interior 25 wide × 44 deep × **26 high**, inside a 3-block shell, with an 8×4 treasure vault behind it. Archway 15 wide × 18 tall; doors 9 wide × **15 tall**; statues about 31 tall on their pedestals. The village square lies 40–70 blocks out, and the whole site spans about 80 × 155 blocks. |
| **Biomes** | Mountains, windswept hills, taigas, forests, grove, Terrain Diffusion's sparse biomes |
| **Spacing** | 1 per 64×64 chunks (separation 24) |
| **Conditions** | <ul><li>A steep mountainside facing downhill.</li><li>Open ground in front: 6 and 12 blocks out, no more than 1 block above the doors.</li><li>The cliff rises at least 22 blocks within 6 blocks behind the doors (15 at the sides).</li><li>Minimum mountain depth: across the back half and back corners of the hall, the surface is at least 5 blocks above the 26-high vault.</li><li>Down the slope, 30–60 blocks out, the ground drops at least 15 blocks below the doors and leaves room for a dry village square (no more than 8 blocks of slope).</li><li>No water.</li></ul> |
| **Village conditions** | 6–10 buildings at fixed spots up to about 33 blocks around the square. A spot is used only if it's dry, varies by no more than 10 blocks, and sits between 24 below and 10 above the square. |

**Outside:**
- **The cliff is the facade:** a 15-wide archway is cut into the rock, framed by carved columns with copper bands and a
  carved lintel.
- **The doors:** a pair of banded dark-oak doors, 15 blocks tall (about eight people), each leaf with a normal-size
  wicket door to walk through.
- **Two colossal statues:** each a horned, bearded warrior riding a crouched dragon, raising a sword and holding a
  burning fire bowl, mirrored so the swords point outward.
- **The approach:** fire-bowl braziers stand on a stone landing, and a long lantern-lit stone staircase descends to the
  village below.

**The hall:**
- **Structure:** stone walls rise to 13 blocks, then a timber barrel vault with dark-oak arch ribs reaches 26. The
  floor is dirt, and eight 3×3 dark-oak pillars with copper bands rise into the vault.
- **Centre:** a round table rings the fire pit, whose chimney is carved up to the mountain surface. A golden dragon
  impaled on a great sword hangs above it on chains.
- **Furnishings:** long tables and benches with cakes, candles and lanterns; ancestor statues just inside the doors;
  red and gold battle tapestries; a row of chiefs' banners; and wall torches.
- **The back:** the floor steps up, leading to a speaker's dais and chief's seat in front of a carved ring-knot wall,
  with a treasure vault behind it.

**The village:** a square with a well and a bell, surrounded by longhouses, a smithy, a fish-drying platform and a
livestock pen. Each building stands on its own log stilts, linked to the square by auto-graded walkways.

**Mobs** (when `spawnMobs` is on): an armorer, weaponsmith, butcher, fisherman and cartographer working at their job
blocks, 3 iron golems, and sheep and a cow in the pen.

**Loot:**
- **Vault (2 chests, `great_hall_vault`):**
  - 3–6 rolls: gold ingots, emeralds, gold nuggets, diamonds, golden apples, amethyst shards.
  - 1–2 rolls: an enchanted iron or diamond axe, a level-30 enchanted book, a goat horn, or an enchanted golden apple
    (5%).
- **Village barrels:**
  - longhouses: `traveler_bunker` loot;
  - smithy: `cliff_mine` loot.

#### Titan's Stairway & Sky-Citadel (`td_expeditions:titans_stairway`)
| | |
|---|---|
| **Size** | Stair 9 wide (11 with balustrades), climbing 60–80 blocks over a 75–101 block run. Landings 15 wide; gatehouse towers 6×5×10. Citadel 28×28, with a 13×11 keep 14 tall and four 6×6 corner towers 11 tall. |
| **Biomes** | Any inland Overworld biome |
| **Spacing** | 1 per 56×56 chunks (separation 20) |
| **Conditions** | <ul><li>The highest dry point within 48 blocks of the start chunk is a summit above Y 150.</li><li>One side drops 60–80 blocks.</li><li>The stair's length must match that slope to within 30 blocks.</li><li>The whole structure fits within Minecraft's 8-chunk structure range.</li></ul> |

**Contents:**
- **The stair:** 10-block flights of stone-brick stairs on masonry foundations.
- **Landings:** 15-wide switchback landings (each flight jogs 3 blocks sideways), each guarded by two statues.
- **Gatehouses:** every 20 blocks of height, two crenellated towers and an arch with a raised portcullis.
- **The citadel:** crumbling curtain walls and corner towers, a well, and a three-storey ruined keep with a ladder.

**Loot (2 keep chests, `sky_citadel`):**
- 2–5 rolls: emeralds, gold ingots, experience bottles, diamonds, golden apples, arrows.
- 1 roll: a level-30 enchanted book, an enchanted iron chestplate or helmet, a spyglass or a name tag.

#### Great Valley Aqueduct & Sunken Reservoir Fortress (`td_expeditions:valley_aqueduct`)
| | |
|---|---|
| **Size** | Span 60–120 blocks long, 9 wide, 26 tall. Bastion 30×25, 13 tall plus crenellations. |
| **Biomes** | Any inland Overworld biome or river |
| **Spacing** | 1 per 60×60 chunks (separation 22) |
| **Conditions** | <ul><li>Measured along an axis through the valley floor: both sides climb to deck height (22 blocks above the floor) within 12–70 blocks, for a total span of 60–120.</li><li>The bastion site on the far side is dry ground between 8 below and 18 above the deck.</li></ul> |

**Contents:**
- **The aqueduct:** two tiers of Roman arches (15-tall lower arches, smaller upper ones) on piers every 9 blocks,
  carrying a 3-wide water channel between parapets, with an overhanging cornice.
- **The bastion:** the channel enters through a water-gate into a sunken reservoir courtyard with a colonnade.
  Around it are:
  - a three-storey barracks with bunks;
  - a three-storey armory with spear racks, a smithing table, grindstone and anvil;
  - a waterwheel room with a wheel turning in a water trough;
  - crenellated walls and a door out to the hillside.

**Loot:**
- **Barracks (3 chests, `aqueduct_fortress`):**
  - 3–5 rolls: bread, cooked beef, arrows, iron ingots, a bucket, emeralds, torches.
  - 1 roll: a worn iron sword, shield, crossbow or chainmail chestplate, or an enchanted book.
- **Armory (3 barrels):** `canyon_barricade` loot.

#### Hollow Caldera Colosseum (`td_expeditions:caldera_colosseum`)
| | |
|---|---|
| **Size** | 54 blocks across. A 23-wide sand arena, 8 tiers of seating, and an outer wall 16 tall. Underground complex about 34×38, 4 tall, 4–8 blocks below the arena floor. |
| **Biomes** | Savannas, badlands, windswept hills, meadow, plains, sunflower plains, snowy plains, desert, cherry grove |
| **Spacing** | 1 per 56×56 chunks (separation 20) |
| **Conditions** | <ul><li>A plateau or highland basin: centre at Y ≥ 80 and dry.</li><li>16 points on rings 13 and 26 blocks out vary by no more than 14 blocks, with no water.</li></ul> |

**Contents:**
- **Above ground:** a sand arena behind a podium wall with lanterns, and eight tiers of stone-brick seating on solid
  masonry. The arched outer colonnade opens onto an ambulatory corridor inside the stands, and two gate tunnels have
  raised portcullises.
- **Underground**, reached by a stair from the east gate:
  - corridors with eight barred gladiator cells (chains and cobwebs);
  - an armory with spear racks, a smithing table and grindstone;
  - the champion's vault behind an iron door, which opens with a button.

**Loot:**
- **Champion's vault (`colosseum_vault`):**
  - 2–4 rolls: diamonds, emeralds, golden apples, netherite scrap, gold ingots.
  - 1–2 rolls: a level-30 enchanted diamond sword, chestplate or helmet, a level-30 crossbow, a totem of undying (11%)
    or an enchanted golden apple (6%).
- **Armory barrel:** `canyon_barricade` loot.

#### Cave-proofing for interiors dug into terrain
Cave carvers and aquifers run before structures are placed, so the Great Hall and the colosseum's underground complex
use four rules:
1. **Structural shell (3 blocks):** before carving, every cave, aquifer or ravine cell around the interior becomes
   stone, andesite, tuff or deepslate, while natural rock is kept. Wherever the interior rises above the surface (a thin
   peak or the cliff face), a 3-block rock shell follows its shape, so it is always fully enclosed.
2. **Solid floor pad:** three layers under the whole footprint (deepslate, cobblestone, then polished andesite with a
   spruce aisle).
3. **Minimum mountain depth:** the Great Hall is placed only where the mountain is at least 5 blocks thicker than the
   vault over the whole rear half.
4. **Slope-stepping village:** each building samples its own terrain height and stands on log stilts down to the rock.

### Feature structures

<table>
<tr>
<td><img src="docs/previews/sky_watcher_observatory.png" alt="Sky-Watcher Observatory" width="280"></td>
<td><img src="docs/previews/cliff_mine_entrance.png" alt="Cliff Mine Entrance" width="280"></td>
<td><img src="docs/previews/abandoned_lumber_mill.png" alt="Abandoned Lumber Mill" width="280"></td>
</tr>
<tr>
<td><img src="docs/previews/canyon_barricade.png" alt="Canyon Barricade" width="280"></td>
<td><img src="docs/previews/highland_cairn.png" alt="Highland Cairn" width="280"></td>
<td><img src="docs/previews/leviathan_ribcage.png" alt="Leviathan Ribcage" width="280"></td>
</tr>
</table>

Feature structures use a spacing grid. One seed-chosen chunk per *spacing × spacing* cell gets an attempt, and that
chunk then searches nearby for a site meeting the rules below. Real frequency is lower wherever the terrain doesn't
qualify.

| Structure | Size | Biomes | Spacing | Conditions |
|---|---|---|---|---|
| **Sky-Watcher Observatory** (`sky_watcher_observatory`) | 11×11, 13 tall | mountains, windswept hills, grove, snowy slopes | 48 chunks | Surface at Y ≥ 125; the 11×11 footprint varies by no more than 18 blocks; dry |
| **Dwarven Cliffside Mine Entrance** (`cliff_mine_entrance`) | 7 wide, 20–24 long (14–18 block tunnel), 5 tall | all inland biomes | 28 chunks | Y 70–160; at least 6 blocks of height difference across 7×7; faces downhill; rock at least 4 blocks above the tunnel 4 and 8 blocks in; open air in front; dry |
| **Abandoned River Lumber Mill** (`abandoned_lumber_mill`) | 16×15 including the wheel and log piles, 10 tall | forests, taigas, rivers, Terrain Diffusion's sparse biomes | 32 chunks | Y 60–95; the 11×9 footprint varies by no more than 2 blocks; dry; the waterwheel turns toward water 7–10 blocks away if there is any |
| **Canyon Ambush Barricade** (`canyon_barricade`) | 11×13, 5 tall | badlands, savannas, windswept hills, forests | 30 chunks | Y 62–115; the 11×13 area varies by no more than 3 blocks; dry |
| **Highland Cairn & Traveler's Bunker** (`highland_cairn`) | 9×13; cairn 5–7 tall; bunker sunk 2 deep | plains, sunflower plains, snowy plains, meadow, cherry grove, grove, windswept hills | 16 chunks | Y 85–140; the 9×13 area varies by no more than 4 blocks; dry |
| **Leviathan Ribcage Excavation** (`leviathan_ribcage`) | about 22×22; ribs 6–9 tall | desert, badlands, plains, sunflower plains, stony shore | 52 chunks | The 17×21 area varies by no more than 4 blocks; dry |

**Contents:**
- **Observatory:**
  - a round stone base on a foundation skirt;
  - an 8-tall mossy-brick tower framed by 8 stripped-spruce pillars, with arrow slits, a door and a spiral staircase;
  - an overhanging oxidized-copper deck with a grate railing;
  - an open-slit copper and tinted-glass dome housing a telescope (a lectern with copper rods) and the chest.
- **Cliff mine:**
  - a dark-oak and spruce portal with stone buttresses and hanging lanterns;
  - a 3×3 tunnel with timber arches every 4 blocks, exposed raw iron, raw copper and coal veins, and broken rails;
  - 1–2 chest minecarts and a supply barrel at the end;
  - a loading platform on log stilts.
- **Lumber mill:**
  - an open-sided timber workshop on stone pilings with a steep spruce and mossy-cobblestone roof;
  - a vertical waterwheel;
  - a stonecutter saw table on a rail track, two barrels, and log piles.
- **Canyon barricade:**
  - a spiked log palisade with gravel and coarse-dirt sandbags;
  - an archer platform with a ladder, and a tattered wool tent holding the chest;
  - a **tripwire with TNT** buried under the gate posts (`trapsEnabled`);
  - **2–3 persistent pillagers or vindicators** (`spawnMobs`).
- **Highland cairn:**
  - a boulder cairn topped by a signal campfire (visible from far away) or a sheltered soul lantern;
  - a sunken mossy-stone shelter with a bed, crafting table, furnace and barrel.
- **Leviathan ribcage:**
  - a half-buried bone spine with 5–6 curved ribs of bone, calcite and smooth quartz;
  - fossil coal and diamond ore buried beneath it;
  - oak scaffolding with a ladder, and an archaeologist's tent.

**Loot:**
- **Observatory (`observatory`):**
  - 2–4 rolls: spyglass, clock, compass, empty map, amethyst shards, emeralds.
  - 1 roll: an enchanted book or paper.
- **Cliff mine (`cliff_mine`; carts and barrel):**
  - 3–5 rolls: torches, rails, coal, raw iron, copper and gold, TNT.
  - 1 roll: a worn iron pickaxe, a rare worn diamond pickaxe, or a Blast Protection I–III book.
- **Lumber mill (`lumber_mill`, 2 barrels):**
  - 3–5 rolls: oak and spruce logs and planks, apples, leather, honeycomb, iron ingots.
  - 1 roll: a worn iron or stone axe.
- **Canyon barricade (`canyon_barricade`):**
  - 2–4 rolls: arrows, emeralds, golden carrots, ominous bottles (level 1–3).
  - 1–2 rolls: worn crossbows, shields, iron swords and iron armor.
- **Highland cairn (`traveler_bunker`):**
  - 2–4 rolls: cooked beef, bread, torches, coal, white wool.
  - 1 roll: worn leather or iron boots, a compass, or a Healing potion.
- **Leviathan ribcage (`excavation`):**
  - 2–3 rolls: ten kinds of pottery sherd, bone blocks, bones, gold ingots.
  - 1 roll: a worn brush, a name tag, or an enchanted book.

### Configuration: `config/td_expeditions.json`
Created on first launch; new entries are added automatically on upgrade.

```json
{
  "onlyInTerrainDiffusion": true,
  "spawnMobs": true,
  "trapsEnabled": true,
  "globalSpacingMultiplier": 1.0,
  "structures": {
    "sky_watcher_observatory": { "enabled": true, "spacingMultiplier": 1.0, "rarityMultiplier": 1.0 },
    "cliff_mine_entrance":     { "enabled": true, "spacingMultiplier": 1.0, "rarityMultiplier": 1.0 },
    "abandoned_lumber_mill":   { "enabled": true, "spacingMultiplier": 1.0, "rarityMultiplier": 1.0 },
    "canyon_barricade":        { "enabled": true, "spacingMultiplier": 1.0, "rarityMultiplier": 1.0 },
    "highland_cairn":          { "enabled": true, "spacingMultiplier": 1.0, "rarityMultiplier": 1.0 },
    "leviathan_ribcage":       { "enabled": true, "spacingMultiplier": 1.0, "rarityMultiplier": 1.0 }
  },
  "megastructures": {
    "great_hall":        { "enabled": true, "rarityMultiplier": 1.0 },
    "titans_stairway":   { "enabled": true, "rarityMultiplier": 1.0 },
    "valley_aqueduct":   { "enabled": true, "rarityMultiplier": 1.0 },
    "caldera_colosseum": { "enabled": true, "rarityMultiplier": 1.0 }
  }
}
```

| Option | Effect |
|---|---|
| `onlyInTerrainDiffusion` | `false` also generates in other worlds (needed to test with `/place` or `/locate` in a normal world). |
| `spawnMobs` | The barricade's illagers, and the Great Hall's villagers, iron golems and livestock. |
| `trapsEnabled` | The barricade's TNT trap. |
| `globalSpacingMultiplier`, `spacingMultiplier` | Feature structures only: scales the spacing grid. For example, 2.0 makes cells twice as wide, which gives about a quarter as many structures. |
| `rarityMultiplier` | Keeps each attempt with probability 1 ÷ multiplier. For example, 2.0 halves the count. |
| `enabled` | Turns a structure off completely. |

Megastructure spacing is set by vanilla structure sets in `data/td_expeditions/worldgen/structure_set/`, which a data
pack can override. That keeps `/locate structure` working for them. Biomes come from data-pack-editable tags:
`#td_expeditions:has_expedition/<id>` and `#td_expeditions:has_megastructure/<id>`.

---

## TD Core (shared library)

Everything structural is shared by both mods rather than duplicated:

- **`StructurePlacer3D`:**
  - a rotated local frame (4-way rotation of positions and block states);
  - foundations (`fillFoundationDownward`), air carving (`carveInteriorAir`) and cave-proof shells
    (`encaseAndCarve`);
  - framed walls with recessed infill (`framedBox`), stair trim, ruin decay, auto-graded walkways and bridges
    (`walkway`, optionally lamp-lined), sculpting primitives (`ellipsoid`, `capsule`), loot containers and entity
    spawning;
  - three modes: *feature*, *clipped* (one chunk at a time) and *measuring* (computes bounds without a world).
- **Position-seeded randomness:** palette picks, decay and loot seeds come from each block's position, so a structure
  built chunk by chunk is identical to one built in a single pass.
- **`PlannedStructure`, `PlannedPiece`, `StructurePlan`:** a multi-chunk structure is planned once from terrain noise
  (`TerrainSampler`), saved with the world, and rebuilt per chunk. Plans reaching beyond Minecraft's 8-chunk
  structure-reference range are rejected.
- **Other shared pieces:**
  - `BlockPalette` and the shared weathered `Palettes`;
  - `SiteSurvey` for slope and liquid checks, downhill direction and site search;
  - `Builders` (the shared waterwheel);
  - `TerrainDiffusionDetector`, and the shared land biome tags `#td_core:overworld_land`,
    `#td_core:overworld_inland` and `#td_core:terrain_diffusion`.

## Building from source

Requires JDK 25. One Gradle build covers all modules.

```bash
./gradlew build
```

| Output | Path |
|---|---|
| Vast Structures | `td-vast-structures/build/libs/td-vast-structures-<version>+26.3.jar` |
| Expeditions | `td-expeditions/build/libs/td-expeditions-<version>+26.3.jar` |
| TD Core (library, already nested in both) | `td-core/build/libs/td-core-<version>+26.3.jar` |

To refresh `releases/` with the current drop-in jars:

```bash
./gradlew collectReleases
```

`./gradlew build` also runs headless worldgen tests that boot Minecraft's registries with no game or server:
- Every feature structure is generated across several seeds, checking for runtime errors and that writes stay inside
  the feature area.
- Every megastructure is planned on synthetic terrain. The test checks that a single-pass build matches the union of
  per-chunk builds block for block, that all writes stay inside the measured bounds and the reference range, that the
  plan survives a save/load round trip, and that flat lowland is rejected.

To dump the generated structures for review:

```bash
./gradlew :td-expeditions:test -Ptd.dumpDir=/tmp/td-dumps
```

To run a dev server (accept the Minecraft EULA in `run/eula.txt` on first launch):

```bash
./gradlew :td-expeditions:runServer
```

## Project layout

```
td-core/              Shared library (nested into both mods)
  build/              StructurePlacer3D, BlockPalette, Palettes, SiteSurvey, Builders
  structure/          PlannedStructure, PlannedPiece, StructurePlan(s), TerrainSampler, LocalTerrain
  world/              TerrainDiffusionDetector, TdBiomeTags
td-vast-structures/   Vanilla structure tuning (built-in datapack) and explorer camps
td-expeditions/       Expeditions: feature structures (world/structure), megastructures (world/mega), config, tests
releases/             Ready-to-use mod jars
build.gradle          Shared build logic for every module; gradle.properties holds all versions
```

### Minecraft 26.3 notes
- `worldgen/configured_feature` became `worldgen/feature`. A feature is a record implementing `Feature` with a
  `MapCodec` registered in `BuiltInRegistries.FEATURE_TYPE`; placement modifiers are registered the same way.
- Loot entries use `"modifier"` instead of `"functions"`.
- Entity types live in `EntityTypes`. Colored and weathering blocks are collections, for example
  `Blocks.WOOL.white()`, `Blocks.BED.red()` and `Blocks.CUT_COPPER.weathering().oxidized()`.
- Data pack format: 121.

## License

[MIT](LICENSE)
