# td-vanilla-structures

Fabric mods for **Minecraft 26.3 and 26.2** that make the vast, realistic landscapes of
[Turbocharged Terrain Diffusion](https://github.com/RyanMichalak9808/turbocharged-terrain-diffusion-mc) (TTD 3.9.0 and
newer) worth exploring. Other Terrain Diffusion builds for 26.3 still work, without the TTD-only speed-ups below.

**Pick one of these. Every jar works on both Minecraft 26.3 and 26.2:**

| You want | Download |
|---|---|
| **Both mods in one jar** | [`Vast Structures + Expeditions-1.4.16+26.2-26.3.jar`](releases/1.4.16/26.2-26.3/Vast%20Structures%20+%20Expeditions-1.4.16+26.2-26.3.jar) |
| **Only Vast Structures** | [`td-vast-structures-1.1.12+26.2-26.3.jar`](releases/1.4.16/26.2-26.3/separate-mods/td-vast-structures-1.1.12+26.2-26.3.jar) |
| **Only Expeditions** | [`td-expeditions-1.4.15+26.2-26.3.jar`](releases/1.4.16/26.2-26.3/separate-mods/td-expeditions-1.4.15+26.2-26.3.jar) |

They need Fabric Loader 0.20.1+, Fabric API (0.167.0+26.3, or 0.161.2+26.2 on 26.2) and Java 25. Do not put the combined jar and
a single-mod jar in `mods` together: they contain the same mods.

**Minecraft 1.21.11** (needs Fabric API 0.141.6+1.21.11 and Java 21+): [both mods in one jar](releases/archived%20releases/1.21.11/terrain-diffusion-mods-1.3.4+1.21.11.jar), or [each on its own](releases/archived%20releases/1.21.11/separate-mods/).

What the two mods do:

| Mod | In short |
|---|---|
| [**Terrain Diffusion Vast Structures**](#terrain-diffusion-vast-structures) (`td_vast_structures`) | Retunes **vanilla** structures for vast terrain and adds explorer camps. Works in **every** world. |
| [**Terrain Diffusion Expeditions**](#terrain-diffusion-expeditions) (`td_expeditions`) | **Fourteen new structures**: four One-Per-World Wonders guarded by bosses, four multi-chunk megastructures and six smaller ones, plus clue books that lead to the wonders. Generates **only in Terrain Diffusion worlds** by default. |

The shared library, **TD Core** (`td_core`), is nested inside every jar, so you never install it separately.

**Older versions** are in [`releases/archived releases/`](releases/archived%20releases/): one folder per bundle version (and
`1.21.11/` for the last 1.21.11 build). `releases/` itself only ever holds the current version.

## Requirements & installation

| | Version |
|---|---|
| Minecraft | 26.3 or 26.2 (same jar) |
| Fabric Loader | 0.20.1 or newer |
| Fabric API | 0.167.0+26.3 or newer, or 0.161.2+26.2 for 26.2 |
| Java | 25 |
| Terrain Diffusion | required for Expeditions to generate anything; optional for Vast Structures |

1. Install Fabric Loader for Minecraft 26.3 or 26.2 and put **Fabric API** in your `mods` folder.
2. Download the jar you want (table above) and drop it into `mods`. It is complete and
   ready to use.
3. Create a world with the Terrain Diffusion world preset. Changes only apply to chunks generated after installing.

**About the 1.21.11 version:** it has the same structures as the 26.3 version, wonders included, but not the 1.4.0 Turbocharged Terrain Diffusion support (TTD is only for 26.3 and 26.2). Its source is a separate
build in [`mc1.21.11/`](mc1.21.11/README.md).

**Prefer the version without the One-Per-World Wonders?** [`releases/archived releases/pre-wonders/`](releases/archived%20releases/pre-wonders/) holds the
last release before them: Expeditions 1.2.0 (the six feature structures and four megastructures, with no wonders,
bosses, clue books or Mending changes) and Vast Structures 1.0.3. Use the jars from **one** folder only; never put
two versions of the same mod in `mods`.

## Commands

**Neither mod adds new commands.** The structures work with these vanilla commands (operator permission required):

| Command | Works with | What it does |
|---|---|---|
| `/locate structure <id>` | vanilla structures; Expeditions megastructures and wonders | Finds the nearest one. Feature structures (the six smaller Expeditions structures and the explorer camp) can't be located; that's a vanilla limitation for features. |
| `/place structure <id> [pos]` | vanilla structures; Expeditions megastructures | Generates one at the chunk of `pos`, if its planner finds suitable terrain there. Wonders only generate at their one site, so use `/locate` for them. |
| `/place feature <id> [pos]` | Expeditions feature structures; explorer camp | Builds one near `pos`, if the site meets its terrain rules. |
| `/loot give @s loot <table>` | every loot table below | Gives you a roll of a chest's loot. |
| `/datapack list enabled` | Vast Structures | Shows the built-in pack `td_vast_structures:vast_structures` (always enabled). |

All IDs:

```
# Expeditions One-Per-World Wonders (/locate structure)
td_expeditions:isle_of_berk             td_expeditions:atlas_monolith
td_expeditions:grand_mountain_archive   td_expeditions:dwarven_kingdom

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
td_expeditions:chests/berk_chieftain_vault  td_expeditions:chests/celestial_vault
td_expeditions:chests/archive_reliquary     td_expeditions:chests/dwarven_treasury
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

A built-in, always-enabled datapack (`td_vast_structures:vast_structures`) changes where **vanilla**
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

### Ancient cities at the right depth
Terrain Diffusion worlds are deeper than vanilla at higher scales (floor -64 at scale 1 down to -464 at scale 6).
Ancient cities start 37 blocks above the world floor instead of at a fixed Y -27: the same height in a vanilla world,
and on the underlands cavern floor in every Terrain Diffusion scale.

### Vanilla spacing
Since 1.0.6 structures use Minecraft's own spacing (villages every 34 chunks with 8 separation, and so on); only the
biomes, foundations and ancient city depth above are changed.

### Explorer camp (`td_vast_structures:explorer_camp`)
| | |
|---|---|
| **Size** | 7×7 blocks, up to 3 tall |
| **Where** | Any Overworld land biome (not oceans or rivers) |
| **Rarity** | About 1 per 2,000 chunks (random, not a grid) |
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

Fourteen new structures in three kinds:
- **Four One-Per-World Wonders:** colossal structures that exist at most once per world, at least 4,500 blocks from
  spawn, each held by a boss who summons reinforcements and each holding one named title artifact. Clue books found
  in the other structures lead to them.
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

### With Turbocharged Terrain Diffusion (TTD)
Expeditions 1.4.x is built for TTD 3.9.0 and newer (Fabric 26.3, Java 25). TTD is optional at build time: every hook below is
looked up by reflection and skipped when it is missing.
- **Heights follow the world scale.** TTD stretches everything above sea level by its world scale (1-6). Every height
  rule (cliff wonders, Atlas's coastal plain, the colosseum, the Titan's Stairway summit and the six feature
  structures) was written for scale 2, TTD's default, and is now stretched the same way: at scale 6 the Grand
  Mountain Archive looks for a cliff between Y 279 and 564 instead of Y 135 and 230. Below sea level nothing moves.
  Scale 2 worlds behave exactly as before.
- **Wonder site searches use TTD's coarse map.** Finding a wonder's site probes thousands of far, ungenerated
  columns; in TTD each exact probe would build AI terrain tiles. The search now screens every candidate on the coarse
  map first (elevation band, open sea) and only builds real terrain for the few that could fit. The chosen site is always checked on the exact terrain.
- **Searches wait for TTD.** The site search starts after TTD has bound the world's seed and scale, so it never reads
  terrain from the wrong seed.
- **Clear of Overboost.** Megastructures and wonders keep 8 chunks away from any spot where TTD's own Overboost
  mega-structures (`terrain-diffusion-mc:overboost`) may start, so the two never land on top of each other. This
  costs roughly one megastructure in eight.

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

### One-Per-World Wonders

<table>
<tr>
<td><img src="docs/previews/isle_of_berk.png" alt="Isle of Berk" width="420"></td>
<td><img src="docs/previews/atlas_monolith.png" alt="Atlas Holding the World" width="420"></td>
</tr>
</table>

*Previews: elevations and plan view of the blocks each wonder places, on synthetic test terrain.*

Each wonder generates **at most once per world**. Its site is chosen from the world seed alone:

1. A starting angle and a starting radius of at least `minWonderDistanceFromOrigin` (4,500 blocks; plus up to 1,500
   more) are derived from `worldSeed ^ wonderId.hashCode()`.
2. A background search works outward from there until a site meets the wonder's terrain rules. There is no distance cap
   (since 1.4.1): the only distance rule is the minimum, and the search may go as far as the world border.
   - Berk and Atlas are sampled every ~190 blocks along an Archimedean spiral (its radius only ever grows).
   - The Archive needs a sheer cliff and the Dwarven Kingdom a steep mountainside, which such samples nearly always miss. With TTD (since
     1.4.12) their search goes area by area, 256 x 256 blocks each, in rings around (0, 0), and looks at every column of
     each area that is not clearly too low or too high.
   - The search leaves out land that an earlier session already generated, where a wonder can't be built any more
     (it goes by whole region files, 512 x 512 blocks each). Its progress is saved (`data/td_core/search_progress.dat`), so a restart carries on where it stopped (both since 1.4.12).
3. The site is saved in the world (`data/td_core/unique_wonders.dat`), so it never moves, even if you change the
   config or update the mod later. The search runs once per world.

`/locate structure td_expeditions:<wonder>` answers as soon as the search has finished (in testing on vanilla terrain: 1–2 s
after the world loads for Berk and Atlas, 10–20 s for the mountain wonders). Until then, and in a
world where a wonder found no suitable site, it reports that nothing was found. Chunk generation never waits for a
search except for chunks beyond its current search radius.

| Wonder | Terrain rule | Size |
|---|---|---|
| Isle of Berk (`isle_of_berk`) | Deep open ocean: every sampled point of a 110×110 footprint is water at least 22 blocks deep. | 110×110 island, from the ocean floor to Y 135 |
| Atlas Holding the World (`atlas_monolith`) | An ocean basin or plateau with its surface at Y 62–95, at most 5 blocks of relief over 75×75 (a flooded basin may be at most 20 blocks deep). | 61×76 plinth; 185 blocks tall |
| Grand Mountain Archive (`grand_mountain_archive`) | A cliff whose foot is at Y ≥ 135, open air in front, and at least 50 blocks of mountain behind the facade. | 32×26 colonnade, 36×44×26 library, reliquary; about 36×90 |
| Dwarven Kingdom (`dwarven_kingdom`) | A mountainside of about 35° or steeper, its foot at Y 85–260, with fairly level or falling ground in front. The mod levels the forecourt and builds the slope up into a cliff around the gate. | 35×28 gatehouse, 38×56×22 hall, foundry, treasury; about 58×90 |

All subterranean halls use the same 3-block cave-proof shell as the megastructures.

#### Isle of Berk (`td_expeditions:isle_of_berk`)
A craggy basalt, deepslate and stone island raised from the ocean floor (around Y 30) to twin snow-capped crags at
Y 135, with a grassy plateau around them.
- A spruce harbor pier at sea level (Y 63) with a T-head and mooring posts, and a lantern-lit stair cut up through
  the plateau.
- Six Nordic longhouses on stilts around the slopes, with villagers (fisherman, farmer, armorer, shepherd,
  leatherworker, weaponsmith) and two iron golems.
- A Great Hall carved into the saddle between the crags, behind dragon totems, with ram totems at the top of the
  harbor stair. Inside: spruce pillars, a fire pit, long tables, banners, the Chieftain's dais and throne, and the
  vault behind it.
- **Boss:** *Draugr Jarl Skallagrim* (Drowned, 285 HP, knockback resistance 0.85, Protection II diamond armor,
  Sharpness XXIV + Channeling trident). **Guards:** 5 *Berserker Draugr* (Husks and Drowned, 78 HP, diamond
  armor, Sharpness IV diamond swords or Sharpness IX tridents). **Waves:** *Drowned Shield-Maidens*, *Drowned
  Spear-Throwers* and *Draugr Husks*.

#### Atlas Holding the World (`td_expeditions:atlas_monolith`)
A kneeling titan of stone bricks, tuff and oxidized copper, 185 blocks from his plinth to the treetops, hunched far
forward under a 48-block world-sphere. His torso bends about 30° from upright and his head hangs low before his chest.
The world rests across his broad, flat shoulders where his spine curves up to meet it, steadied by both raised hands.
- The sphere is wrapped in seas, continents, deserts and polar ice, girdled by raised gold meridian and equator
  bands, and streaked with four glass-sealed waterfalls running from the lake on its floating crown island.
- A 61×76 stepped plinth with a gold inlay ring and four copper-banded Sky-Pillars crowned with braziers.
- **The climb:** a door in the kneeling knee opens onto a spiral stair up the thigh, a chamber in the pelvis, a
  spiral that leans forward with his spine up the bent torso to the shoulders, a ramp along the right upper arm, a ladder up the forearm, and a tunnel through
  the palm into the **Celestial Core Vault** at the heart of the sphere (Y +146): a starfield of sea lanterns, gold
  rings and a lodestone.
- **Boss:** *Aethelon, Warden of the Sphere* (Wither Skeleton, 260 HP, knockback resistance 0.90, Protection II
  netherite armor, Sharpness V + Knockback II netherite sword). **Guards:** 4 *Sky-Pillar Sentinels* (2 Strays with
  Power X + Punch II bows on the plinth, 78 HP, and 2 Breezes inside, 75 HP). **Waves:** *Gale-Bound Acolytes* (Breezes and
  armored Skeletons with Punch I bows).

#### Grand Mountain Archive (`td_expeditions:grand_mountain_archive`)
A colonnade carved into a high cliff, opening into a mega-library dug deep into the mountain.
- **Colonnade (32 wide, 26 tall, 26 deep):** stone brick, chiseled tuff and oxidized copper columns, a copper-banded
  frieze pierced by three stained-glass rose windows, and an inner vaulted hall where librarians work at their
  lecterns. Two iron golems guard the forecourt, which has a grand stair down the cliff.
- **Library (36×44×26, three storeys):** bookshelf-lined walls on every storey, two galleries ringing the hall,
  three catwalks crossing it at the top storey, two spiral stairs, rows of shelf stacks, chain chandeliers, and an
  enchanting atrium at the center with enough shelves for level 30.
- **Hidden reliquary:** at the back, a lectern holds *The Archivist's Key*. Turning its page toggles a copper bulb in
  the wall, whose comparator opens the iron door to the reliquary; turning back closes it.
- **Boss:** *The Blind Archivist* (Stray, 270 HP, knockback resistance 0.80, Protection II netherite and diamond
  armor, Power XX + Punch II + Flame bow, Slowness arrows). **Guards:** 5 *Silence-Bound Sentinels* (Strays with
  Power X bows and Slowness arrows, and Wither Skeletons with Sharpness IV diamond swords, 78 HP). **Waves:** *Ink-Bound Sentinels*
  (armored Strays) and *Ink-Bound Vexes*.

#### Dwarven Kingdom of the Deep Mountain (`td_expeditions:dwarven_kingdom`)
- **Gatehouse (35 wide, 28 tall):** a deepslate facade with blackstone borders, a 14-block arched gate trimmed in gold
  and copper with a raised portcullis, gilded runes, magma braziers, and two 24-block dwarf-king statues with braided
  beards, gold crowns and gold-headed war axes.
- **Great Pillared Hall (38×56×22):** twelve 3×3 pillars of deepslate and polished andesite with gold capitals, ceiling
  ribs, two lava channels under iron grates in the floor, chain lanterns, and a gold-and-blackstone throne dais at the
  far end.
- **Foundry:** a side hall with blast furnaces, lava cauldrons, anvils, grindstones, smithing tables and a great lava
  smelter, worked by a toolsmith, an armorer and a weaponsmith.
- **King's Treasury:** behind iron doors (with a button on each side), mounds of gold, emerald and raw-gold blocks,
  diamond-block veins in the walls, and the treasury chest.
- **Boss:** *Thrain, Iron-Bound Vault Warden* (Vindicator, 260 HP, knockback resistance 0.85, Protection II netherite
  armor, Sharpness V netherite axe). **Guards:** 4 *Royal Forge-Guards* (Vindicators, 78 HP, diamond
  armor, Sharpness IV diamond axes) and a *Rune-Keeper of the Deep* (Evoker). **Waves:** *Deep-Mine Thralls* (armored
  Vindicators with iron axes, Wither Skeletons with iron pickaxes).
  They guard the treasury from the hall: Thrain and the Rune-Keeper on the throne dais before its doors, two guards at
  the foot of the dais and two halfway down the hall. Nobody stands inside the treasury.

#### Bosses and waves
Bosses and guards are persistent, show their names, have boosted health, damage, armor, knockback resistance and
speed, and wear enchanted gear that never drops (drop chance 0). A boss is tagged `td_boss:<wonder>` and guards
`td_elite:<wonder>`; both carry `td_guardian`.

All four fights share one power level. For a player in full Protection IV netherite with a Sharpness V netherite sword, on
Hard: about **80 critical hits** for a boss and **15** for an armored guard. A boss takes about **2.5 hearts** per hit, a
guard about 1.7 in melee and 1.25 with a bow or thrown trident. Bosses other than Thrain are undead, so Smite works better.
Guardians and goons never attack villagers. Guardians saved by an older version get their new values when their chunk loads.

Every 20 ticks, each loaded boss is checked. It calls a wave when all of these hold:
- it targets a living, non-creative player within 32 blocks;
- its health has fallen past the next threshold: **75%, 50%, 25%** (so at most **3 waves**);
- fewer than 8 goons are nearby;
- at least 240 ticks (12 s) have passed since its last wave;
- `bossSummonWaves` is on.

A wave strikes harmless lightning on the boss, bursts soul-fire particles, plays the evoker's summoning sound, and
spawns **3–4 goons** (35–45 HP, iron or chain armor, iron or diamond weapons, drop chance 0, tagged `td_goon`) around
it. The number of waves called is stored on the boss, so it carries over a save and reload.

#### Title artifacts and vault loot
Each wonder's vault holds **exactly one** named title artifact (it sits alone in a one-roll pool). Every Mending on a
wonder reward is **Mending II**.

| Wonder | Vault loot table | Title artifact | Supporting loot |
|---|---|---|---|
| Isle of Berk | `chests/berk_chieftain_vault` | **Storm-Caller of the Deep**: trident, Loyalty III, Channeling, Impaling V, Unbreaking IV, Mending II | Heart of the Sea, 3–8 Nautilus Shells, Enchanted Golden Apple, Mending II book, emerald and gold blocks, prismarine, diamonds, fish |
| Atlas Holding the World | `chests/celestial_vault` | **Atlas's Sky-Strider Boots**: diamond boots, Feather Falling V, Protection IV, Unbreaking IV, Mending II, +15% movement speed (armor kept) | Elytra (Unbreaking III, Mending II), Nether Star, Lodestone, 1–2 Enchanted Golden Apples, gold blocks, diamonds, fireworks, ender pearls |
| Grand Mountain Archive | `chests/archive_reliquary` | **Codex of the High Archivist**: enchanted book, Mending II, Protection IV, Swift Sneak III | Beacon, Silence and Spire armor trims, 1–2 Mending II books, Enchanted Golden Apple, 1–2 rare music discs (Otherside, Pigstep, Relic, 5, Creator), emerald blocks, experience bottles, enchanted books |
| Dwarven Kingdom | `chests/dwarven_treasury` | **Arken-Pick of the Deep**: netherite pickaxe, Efficiency VI, Fortune IV, Unbreaking IV, Mending II | 2 Netherite Ingots, Netherite Upgrade template, Fortune III and Sharpness V books, Mending II book, Enchanted Golden Apple, gold, diamond, emerald and raw-gold blocks |

**Mending II is real, and exclusive to the wonders.**
- **Repair rate:** Mending I repairs 2 durability per experience point, as in vanilla. Mending II repairs **4**,
  twice as much. Expeditions scales Mending's repair factor with level by overriding `minecraft:mending`;
  level I is unchanged.
- **Where to get it:** Mending's maximum level stays 1, so enchanting tables, librarian trades, fishing and random
  loot only ever give Mending I. The wonder vaults are the only source of Mending II.
**Anvils keep above-maximum levels.** Vanilla anvils clamp every enchantment to its maximum level. That would
silently downgrade the wonder rewards: Mending II, Feather Falling V, Unbreaking IV, Efficiency VI, Fortune IV and
Impaling V. With Expeditions, each enchantment on an anvil result keeps the highest level it already had on either
input, and never goes higher:

| Combine | Vanilla | With Expeditions |
|---|---|---|
| Mending II book + any tool | Mending I | **Mending II** |
| Mending I + Mending I | Mending I | Mending I (you can't make II) |
| Mending II + Mending II | Mending I | Mending II (never III) |
| Unbreaking IV tool + material (repair) | Unbreaking III | **Unbreaking IV** |
| Unbreaking IV + Unbreaking IV | Unbreaking III | Unbreaking IV (never V) |
| Efficiency VI + Efficiency V book | Efficiency V | **Efficiency VI** |
| Sharpness III + Sharpness III | Sharpness IV | Sharpness IV (normal combining is unchanged) |

This applies to every enchantment, so other above-maximum items (for example, from commands) are kept too. Above
the vanilla maximum, anvils never raise a level, only preserve it.

#### Clue books
Clues are signed, written books (*by A Wandering Cartographer*) that name one wonder and hold **one** fragment of
its location. Each clue picks uniformly among all enabled wonders whose site is known, so you gather leads for all
four at once.

| Fragment | Reveals | Found in |
|---|---|---|
| I | Only the 8-point direction from (0, 0): *"Seek it far into the North-Western reaches"*. | Feature structures |
| II | A 1,200-block band on **one** axis. The axis (X or Z) and the band are fixed per world seed and wonder, so every copy agrees and feature structures alone never reveal both coordinates. | Feature structures |
| III | Which side of zero the **other** axis lies on, the elevation (to 10 blocks) and the terrain type. | Megastructures |
| IV | The distance from (0, 0), rounded to 500 blocks. | Megastructures |

Each of the six feature-structure chests gains a clue pool with chance `clueDropChanceFeature` (25%) for fragments
I–II, and each megastructure vault one with chance `clueDropChanceMegastructure` (85%) for fragments III–IV. The rest
of each existing loot table is unchanged. The loot function is `td_expeditions:inject_wonder_clue`:

```json
{ "type": "minecraft:item", "name": "minecraft:book",
  "modifier": { "type": "td_expeditions:inject_wonder_clue", "source": "feature", "fragments": [1, 2] } }
```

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
  },
  "minWonderDistanceFromOrigin": 4500,
  "clueDropChanceFeature": 0.25,
  "clueDropChanceMegastructure": 0.85,
  "bossSummonWaves": true,
  "wonders": {
    "isle_of_berk":           { "enabled": true },
    "atlas_monolith":         { "enabled": true },
    "grand_mountain_archive": { "enabled": true },
    "dwarven_kingdom":        { "enabled": true }
  }
}
```

| Option | Effect |
|---|---|
| `onlyInTerrainDiffusion` | `false` also generates in other worlds (needed to test with `/place` or `/locate` in a normal world). |
| `spawnMobs` | The barricade's illagers; the Great Hall's villagers, iron golems and livestock; the wonders' villagers, golems, bosses and guards. |
| `trapsEnabled` | The barricade's TNT trap. |
| `globalSpacingMultiplier`, `spacingMultiplier` | Feature structures only: scales the spacing grid. For example, 2.0 makes cells twice as wide, which gives about a quarter as many structures. |
| `rarityMultiplier` | Keeps each attempt with probability 1 ÷ multiplier. For example, 2.0 halves the count. |
| `enabled` | Turns a structure off completely. For a wonder, turning it off before its site is resolved stops it existing in that world; once resolved, its saved site is kept (it just stops generating in new chunks). |
| `minWonderDistanceFromOrigin` | Minimum distance of every wonder from (0, 0) (default 4,500). Read when a world's sites are first resolved. |
| `clueDropChanceFeature`, `clueDropChanceMegastructure` | Chance (0–1) that a feature-structure chest or a megastructure vault holds a clue book. |
| `bossSummonWaves` | Wonder bosses call waves of goons at 75%, 50% and 25% health. |

Megastructure spacing is set by vanilla structure sets in `data/td_expeditions/worldgen/structure_set/`, which a data
pack can override. That keeps `/locate structure` working for them. Biomes come from data-pack-editable tags:
`#td_expeditions:has_expedition/<id>`, `#td_expeditions:has_megastructure/<id>` and `#td_expeditions:has_wonder/<id>`.
Wonders use the one-per-world placement `td_core:unique` in their structure sets.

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
- **One-per-world structures (`unique/`):**
  - the structure placement `td_core:unique` (`{"type": "td_core:unique", "structure": "<id>"}`);
  - `SpiralSearch` and `AreaSearch`, the seeded outward site searches (samples, and every column);
  - `UniqueStructures`, which resolves sites on a background thread when the Overworld loads;
  - `UniqueWonderRegistry`, the world's saved sites (`data/td_core/unique_wonders.dat`);
  - a mixin, so `/locate` and exploration maps find the resolved site.
- **Guardians (`guardian/`):**
  - `GuardianSpec`, a mob's name, attributes and enchanted gear;
  - `StructurePlacer3D.spawnGuardianBoss` and `spawnEliteGuard`;
  - `GuardianBossController`, which runs the boss waves on `END_LEVEL_TICK`.

## Building from source

Requires JDK 25. One Gradle build covers all modules.

```bash
./gradlew build
```

| Output | Path |
|---|---|
| All-in-one (both mods) | `td-bundle/build/libs/terrain-diffusion-mods-<version>+26.3.jar` |
| Vast Structures | `td-vast-structures/build/libs/td-vast-structures-<version>+26.3.jar` |
| Expeditions | `td-expeditions/build/libs/td-expeditions-<version>+26.3.jar` |
| TD Core (library, already nested in both) | `td-core/build/libs/td-core-<version>+26.3.jar` |

For Minecraft 26.2, add `-Pmc=26.2` to any Gradle command. Its jars land in `<module>/build/mc26.2/libs/`; see
[`mc26.2/README.md`](mc26.2/README.md).

To build a release, run the script below. It builds both Minecraft versions, merges them into one jar each and fills
`releases/<bundle version>/26.2-26.3/` (the all-in-one jar plus `separate-mods/`). Any older version folder still at the
top of `releases/` is moved into `releases/archived releases/`, so only the current version stays visible; commit the
moves together with the new jars. The 1.21.11 jars have their own Gradle task, `collectReleases` in `mc1.21.11/`.

```bash
python3 tools/package-release.py
python3 tools/check-merged-jar.py <work dir> 26.3,26.2 "releases/<version>/26.2-26.3/<jar>"   # boots real servers
```

**How one jar runs on two Minecraft versions:** files that are the same for both are stored once. The few that differ
(about 15 classes, plus loot tables, biome tags and similar data) sit in small nested mods, one per Minecraft version, and
Fabric Loader only loads the one that matches the game.

`./gradlew build` also runs headless worldgen tests that boot Minecraft's registries with no game or server:
- Every feature structure is generated across several seeds, checking for runtime errors and that writes stay inside
  the feature area.
- Every megastructure and wonder is planned on synthetic terrain. The test checks that a single-pass build matches the union of
  per-chunk builds block for block, that all writes stay inside the measured bounds and the reference range, that the
  plan survives a save/load round trip, and that unsuitable terrain is rejected.
- Wonder placement: every wonder resolves deterministically from the seed beyond 4,500 blocks, the spiral never moves
  inward, and the saved registry refuses a second start.
- Clues: picks are uniform across wonders, and fragment II always uses one fixed axis per seed and wonder.
- Loot and guardians:
  - each vault holds exactly one title artifact;
  - every Mending reward is Mending II;
  - Mending II repairs twice as much as Mending I while Mending's maximum level stays 1;
  - anvils keep above-maximum levels (Mending II, Unbreaking IV, ...) but never raise a level past the vanilla
    maximum;
  - every other chest gains its clue pool;
  - every boss takes 80 critical hits and every armored guard 15, bosses have their specified knockback resistance, goons stay within 35–45 HP, and waves follow the
    75/50/25% thresholds.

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
  unique/             One-per-world placement, spiral site search, saved wonder registry
  guardian/           Guardian bosses, elite guards and the wave controller
  mixin/              /locate support for one-per-world placements
  world/              TerrainDiffusionDetector, TdBiomeTags
td-vast-structures/   Vanilla structure tuning (built-in datapack) and explorer camps
td-bundle/            The all-in-one jar: both mods nested, no code of its own
mc1.21.11/            The same three modules (plus td-bundle) built for Minecraft 1.21.11
td-expeditions/       Expeditions: feature structures (world/structure), megastructures (world/mega),
                      wonders (world/wonder), clue books (loot), config, tests
releases/             Ready-to-use jars: the current version's folder, plus archived releases/ with every older one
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
