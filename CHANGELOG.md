# Changelog

All notable changes to this project are documented here.
The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/), and each mod uses
[Semantic Versioning](https://semver.org/). Releases target Minecraft 26.3 (Fabric Loader 0.20.1, Fabric API
0.167.0+26.3, Java 25), and from bundle 1.4.7 on also 26.2 (Fabric API 0.161.2+26.2).

## Which version is which

The all-in-one jar (the bundle) and the mods inside it each have their own version number, so a number that seems to be
missing for one of them usually belongs to another. No bundle version was skipped.

| Bundle | Expeditions | Vast Structures | TD Core | Update |
|---|---|---|---|---|
| 1.4.16 | 1.4.15 | 1.1.12 | 1.4.15 | Safe Smiths |
| 1.4.15 | 1.4.14 | 1.1.11 | 1.4.14 | Outside the Vault |
| 1.4.14 | 1.4.13 | 1.1.10 | 1.4.13 | Raise the Mountain |
| 1.4.13 | 1.4.12 | 1.1.9 | 1.4.12 | Light Reading |
| 1.4.12 | 1.4.11 | 1.1.8 | 1.4.11 | Every Cliff |
| 1.4.11 | 1.4.10 | 1.1.7 | 1.4.10 | One Jar |
| 1.4.10 | 1.4.9 | 1.1.6 | 1.4.9 | Clean Stop |
| 1.4.9 | 1.4.8 | 1.1.5 | 1.4.8 | Chunks First |
| 1.4.8 | 1.4.7 | 1.1.4 | 1.4.7 | Strongholds First |
| 1.4.7 | 1.4.6 | 1.1.3 | 1.4.6 | Second Home |
| 1.4.6 | 1.4.5 | 1.1.2 | 1.4.5 | Spawn First |
| 1.4.5 | 1.4.4 | 1.1.1 | 1.4.4 | Quiet Spawn |
| 1.4.4 | 1.4.3 | 1.1.0 | 1.4.3 | Trailhead Camps |
| 1.4.3 | 1.4.3 | 1.0.10 | 1.4.3 | Quiet Search |
| 1.4.2 | 1.4.2 | 1.0.9 | 1.4.2 | Wonder map for Turbocharged Terrain Diffusion |
| 1.4.1 | 1.4.1 | 1.0.8 | 1.4.1 | No distance cap on the wonders |
| 1.4.0 | 1.4.0 | 1.0.7 | 1.4.0 | Turbocharged Terrain Diffusion 3.9.0 support |
| 1.3.5 | 1.3.4 | 1.0.6 | 1.3.0 | Vanilla structure spacing, rarer explorer camps |
| 1.3.4 | 1.3.4 | 1.0.4, later 1.0.5 | 1.3.0 | First all-in-one jar |

Before bundle 1.3.4 the mods were only released as separate jars.

## 2026-12-29: Bundle 1.4.16 – Safe Smiths (TD Core 1.4.15, Expeditions 1.4.15, Vast Structures 1.1.12)

### Fixed
- **Wonder guardians and their goons no longer attack villagers.** With 1.4.15 the Forge-Guards stood close enough to the
  Dwarven Kingdom's foundry to go after its smiths. The same goes for the villagers of the other wonders.

### Notes
- Everything from 1.4.15 is in here, for existing worlds too.
- Jars: `releases/1.4.16/26.2-26.3/`. 1.4.15 moved to `releases/archived releases/1.4.15/`.

## 2026-12-29: Bundle 1.4.15 – Outside the Vault (TD Core 1.4.14, Expeditions 1.4.14, Vast Structures 1.1.11)

### Changed
- **The Dwarven Kingdom's treasury is guarded from the outside.** Thrain and the Rune-Keeper stand on the throne dais
  before its doors, two Royal Forge-Guards at the foot of the dais and two halfway down the hall. The pairs stand far
  enough apart to be fought one after the other, and all of them are now slower than a sprinting player.
- **All four wonder fights can be won, at one power level.** For a player in full Protection IV netherite with a
  Sharpness V netherite sword, on Hard: 80 critical hits for each boss (Thrain took about 230) and 15 for each armored
  guard (a Forge-Guard took 38). A boss takes about 2.5 hearts per hit, a guard about 1.7 in melee and 1.25 from range.
- The Blind Archivist and Jarl Skallagrim's thrown trident now hit harder: both did under 1 heart per hit.
- A boss calls 3-4 goons per wave instead of 4-6, still three times.

### Fixed
- Draugr could spawn as babies, or as vanilla "leader" zombies with up to four times their health.

### Notes
- **Works in existing worlds.** Guardians that are already there get the new values when their chunk loads, and the
  Dwarven Kingdom's move out of the treasury. Goons that were already called stay as they are.
- The Breezes and the Rune-Keeper wear no armor and are unchanged.
- Jars: `releases/archived releases/1.4.15/26.2-26.3/`. 1.4.14 moved to `releases/archived releases/1.4.14/`.
- Replace the old jar. Do not keep it next to the new one.

## 2026-12-29: Bundle 1.4.14 – Raise the Mountain (TD Core 1.4.13, Expeditions 1.4.13, Vast Structures 1.1.10)

### Changed
- **The Dwarven Kingdom fits in many more places.** It needed a nearly sheer cliff with its foot at Y 85-140. Now a
  mountainside of about 35 degrees is enough, and its foot may be anywhere from Y 85 to 260 (both at world scale 2).
- **The mod builds the cliff itself.** It levels the forecourt, and raises the slope with natural-looking rock into a
  cliff around the gate and over the halls. Ground that is already high enough stays as it is. The gatehouse and
  the halls are the same.
- The path from the gate now follows the ground: it runs on until it meets it, instead of always going 12 blocks down.

### Notes
- Works in existing worlds. If the Dwarven Kingdom has no site yet, its search starts over once from the search's start
  with the new rules. The other wonders keep their sites and their search progress, and their rules are the same.
- It still never lands on land that an earlier session generated.
- Vast Structures itself is unchanged; it only holds the new TD Core.
- Compiled for both Minecraft versions, but not tested: neither the automated tests nor a world were run.
- Jars: `releases/archived releases/1.4.14/26.2-26.3/`. 1.4.13 moved to `releases/archived releases/1.4.13/`.
- Replace the old jar. Do not keep it next to the new one.

## 2026-12-29: Bundle 1.4.13 – Light Reading (TD Core 1.4.12, Expeditions 1.4.12, Vast Structures 1.1.9)

### Fixed
- **The wonder search no longer fills the memory in worlds with a lot of generated land** (new in 1.4.12: "Java heap
  space" in `Could not read chunk`). To see which chunks exist, it read one chunk in every 256 x 256 blocks, and with
  Intercooler each read loaded a whole region into memory. It now goes by the names of the region files and opens none.
  A region (512 x 512 blocks) that is only partly generated therefore counts as generated.
- **No more crash when the server stops during a search** (`EXCEPTION_ACCESS_VIOLATION` in `onnxruntime.dll`). Java could
  exit while the search's last terrain tile was still on the graphics card. The server now waits for that tile first.

### Notes
- The search progress saved by 1.4.12 is kept, and so are all found sites.
- Compiled for both Minecraft versions, but not tested.
- Jars: `releases/archived releases/1.4.13/26.2-26.3/`. 1.4.12 moved to `releases/archived releases/1.4.12/`; do not use it with a large world.

## 2026-12-29: Bundle 1.4.12 – Every Cliff (TD Core 1.4.11, Expeditions 1.4.11, Vast Structures 1.1.8)

### Changed
- **The Grand Mountain Archive and the Dwarven Kingdom look at every column.** Their search built a 256 x 256 terrain tile
  and then tried 5 to 10 of its 65,536 columns, so it walked past cliffs that fit. It now searches the whole tile, and the
  tiles cover all land from the search's start outward without gaps. The terrain rules of both wonders are the same.
  Needs Turbocharged Terrain Diffusion; elsewhere the old search is used.
- **A search carries on after a restart** instead of starting over, for all four wonders. The progress is in
  `data/td_core/search_progress.dat`. The log says every 5 minutes how far a search has looked.

### Fixed
- **No wonder lands on land that an earlier session generated.** Restarting an unfinished search could pick such a site,
  and the wonder would then never appear, or only partly.

### Notes
- Works in existing worlds. Wonders that already have a site keep it. Those still being searched for start over once, with
  the new search.
- Vast Structures itself is unchanged; it only holds the new TD Core.
- Compiled for both Minecraft versions, but not tested: neither the automated tests nor a world were run.
- Jars: `releases/1.4.12/26.2-26.3/`. 1.4.11 moved to `releases/archived releases/1.4.11/`.
- Replace the old jar. Do not keep it next to the new one.

## 2026-12-27: Bundle 1.4.11 – One Jar (TD Core 1.4.10, Expeditions 1.4.10, Vast Structures 1.1.7)

### Changed
- **One jar for Minecraft 26.2 and 26.3.** The same file works on both, so there is no wrong one to pick. The separate
  Vast Structures and Expeditions jars work the same way. Structures, loot and settings are the same as in 1.4.10.

### Notes
- Jars: `releases/1.4.11/26.2-26.3/`. 1.4.10 moved to `releases/archived releases/1.4.10/`.
- Replace the old jar. Do not keep it next to the new one.
- Building: `tools/package-release.py` replaces the `collectReleases` task.

## 2026-12-27: Bundle 1.4.10 – Clean Stop (TD Core 1.4.9, Expeditions 1.4.9, Vast Structures 1.1.6)

### Fixed
- **The server (or a single-player world) stops right away even if a chunk is waiting for a One-Per-World Wonder search.**
  Chunks more than about 4,500 blocks from (0, 0) can wait for a search to pass them, and Minecraft does not stop before
  its unfinished chunks are done. Without a GPU that could take many minutes. While the server stops, those chunks are
  now answered at once and remembered, and the search does not put a wonder's start in one of them.

### Notes
- Jars: `releases/1.4.10/26.3/` and `releases/1.4.10/26.2/`. 1.4.9 moved to `releases/archived releases/1.4.9/`.

## 2026-12-27: Bundle 1.4.9 – Chunks First (TD Core 1.4.8, Expeditions 1.4.8, Vast Structures 1.1.5)

### Changed
- **The One-Per-World Wonder searches pause while chunks are being generated**, and go on once no chunk has been started
  or finished for a minute. Before, a search's terrain tile could run between two chunks' tiles; without a GPU one can
  take over half a minute.
- Which chunk holds a wonder does not change. A chunk that needs a search's answer still waits for it, and that search
  runs for as long as the chunk waits. If generation never stops, each search still runs for one minute in every eleven.

### Notes
- Jars: `releases/1.4.9/26.3/` and `releases/1.4.9/26.2/`. 1.4.8 moved to `releases/archived releases/1.4.8/`.

## 2026-12-27: Bundle 1.4.8 – Strongholds First (TD Core 1.4.7, Expeditions 1.4.7, Vast Structures 1.1.4)

### Fixed
- **A new world on a server without a GPU no longer sits without generating chunks for many minutes.** The One-Per-World
  Wonder searches started as soon as the server was up, while Minecraft was still choosing its stronghold positions.
  Every chunk needs those positions, and each terrain lookup for them had to wait behind a search tile. The searches now
  begin once the stronghold positions are chosen.

### Notes
- Jars: `releases/1.4.8/26.3/` and `releases/1.4.8/26.2/`. 1.4.7 moved to `releases/archived releases/1.4.7/`.

## 2026-12-27: Bundle 1.4.7 – Second Home (TD Core 1.4.6, Expeditions 1.4.6, Vast Structures 1.1.3)

### Added
- **Jars for Minecraft 26.2.** Same structures, loot and settings as on 26.3. Use the jar whose name ends in your
  Minecraft version.
- `./gradlew build -Pmc=26.2` builds them from the same sources. The few classes that differ are in `mc26.2/`; loot tables,
  features, mob spawns and biome tags are converted while building.

### Notes
- Nothing changes on 26.3.
- Jars: `releases/1.4.7/26.3/` and `releases/1.4.7/26.2/`. 1.4.6 moved to `releases/archived releases/1.4.6/`.

## 2026-12-27: TD Core 1.4.5 – Spawn First (Expeditions 1.4.5, Vast Structures 1.1.2, bundle 1.4.6)

### Fixed
- **One-Per-World Wonder searches now really wait until the spawn area is loaded.** 1.4.4 had two gaps:
  - In single player the searches began when the server counted as started, but Minecraft loads the player's spawn
    chunks after that. They now begin when the first player is in the world. (A dedicated server still begins them
    once it has started, while nobody is waiting.)
  - If the spawn point was about 4,500 blocks or more from (0, 0), the first spawn chunk started the searches early
    and then waited for them. Spawn chunks never wait now. They are remembered (`data/td_core/spawn_chunks.dat`), and
    the searches do not put a wonder's start in one of them.
- The 5-minute limit after which searches began anyway, even with spawn still loading, is gone.

### Notes
- Jars: `releases/1.4.6/` (bundle 1.4.6, Expeditions 1.4.5, Vast Structures 1.1.2; Vast Structures only has the new
  TD Core inside). 1.4.5 moved to `releases/archived releases/1.4.5/`.

## 2026-12-25: TD Core 1.4.4 – Quiet Spawn (Expeditions 1.4.4, Vast Structures 1.1.1, bundle 1.4.5)

### Fixed
- **One-Per-World Wonder site searches no longer compete with spawn preparation.** The searches started as soon as the
  world loaded and sent about 450 terrain requests to Turbocharged Terrain Diffusion while it was still preparing the
  spawn area. They now wait until the server has finished starting (at most 5 minutes). If a chunk being generated
  needs a site answer before then, the searches start at once, so no chunk waits on the gate.

### Changed
- **Large structures place faster when they span several chunks.** A structure that overlaps several chunks is planned
  again for each of them, with every block outside the current chunk thrown away. Boxes, discs, ellipsoids, capsules
  and air carving now skip at once when their whole bounding box lies outside the chunk, and rotated positions are
  worked out with integers instead of a new `BlockPos` per block. All 14 wonder and megastructure builds produce the
  same blocks as before (checked block for block).

### Notes
- Jars: `releases/1.4.5/` (bundle 1.4.5, Expeditions 1.4.4, Vast Structures 1.1.1). 1.4.4 moved to
  `releases/archived releases/1.4.4/`.

## 2026-12-25: Releases folder tidy-up

### Changed
- `releases/` now shows only the current version (`releases/1.4.4/`) and a folder named `archived releases` that
  holds every older version: `1.4.0` to `1.4.3`, `1.3.5`, `1.3.4` (separate 26.3 jars), `pre-wonders` and `1.21.11`
  (the last 1.21.11 build). No jar was changed or removed, only moved. Paths in older changelog entries below refer to
  where the jars were at the time; they are now under `releases/archived releases/`.
- `./gradlew collectReleases` moves the previous version folder into `releases/archived releases/` before writing the
  new one. The 1.21.11 build's `collectReleases` writes to `releases/archived releases/1.21.11/`.

## 2026-12-07: Vast Structures 1.1.0 – Trailhead Camps

### Added
- **An explorer camp at the start of every cliffside-fortress trail** (Turbocharged Terrain Diffusion Overboost). The
  existing explorer camp (campfire, ruin wall, lantern post, log bench, loot barrel) is placed 7-10 blocks past the
  trailhead, where the switchback trail meets the valley, so travellers find a fire and a barrel before the climb.
  No new camp design. The camp still needs flat, dry ground and is skipped if no spot nearby qualifies.
- `ExplorerCampFeature.placeAtTrailhead` is the hook. TTD finds it by reflection, so Vast Structures does not depend
  on TTD and TTD does not depend on Vast Structures. Needs a TTD build that has the hook (setting
  `twinscroll.overboost.trailhead_camps`, on by default); with older TTD builds nothing changes.

### Notes
- The camp spot is worked out from the trail alone, in the chunk that holds the trail's end, using the trail TTD has
  already planned for that chunk. No searches and no extra terrain requests, so world loading is not slowed.
- The normal random explorer camps (1 in 2000) are unchanged. Camps are not `/locate`-able (they never were).
- Jars: `releases/1.4.4/` (bundle 1.4.4; Expeditions unchanged at 1.4.3).

## 2026-12-06: Expeditions 1.4.3 – Quiet Search

### Fixed
- **Very slow world loading with Expeditions installed (TTD 3.9.x and 3.10.x).** Since 1.4.1 the One-Per-World Wonder
  site searches have no distance cap, and two things made that hurt world loading:
  - The searches asked Turbocharged Terrain Diffusion for terrain at normal priority, so every candidate they checked
    (a full AI terrain tile far from spawn) sat in the same single inference queue as the tiles the spawn area and
    the player's surroundings need. Searches now run in TTD's low-priority queue (the one Distant Horizons LODs use),
    behind every real chunk.
  - A chunk farther from (0, 0) than a search had got waited for the **whole** search to finish, which can take many
    minutes and, with no cap, has no upper bound. When TTD picks a spawn far from the origin (ocean seeds, large world
    scales) the spawn chunks hit this and the world sat on "Loading terrain". A chunk now waits only until the search
    has moved past it, and chunks inside a search's starting radius never wait at all. Wonder sites are unchanged: the
    same seed still gives the same sites.
- Each wonder search has its own thread, so a chunk waiting on one search never also waits behind another.

### Notes
- No distance cap was added back: wonders can still be anywhere beyond `minWonderDistanceFromOrigin` (4,500 blocks).
- TD Core 1.4.3 holds the fix; Vast Structures 1.0.10 only nests it. Jars in `releases/1.4.3/`.

## 2026-12-05: Expeditions 1.4.2

### Added
- **Wonder map for Turbocharged Terrain Diffusion 3.9.2+.** `io.github.tdexpeditions.api.WonderSitesApi` reports where
  each One-Per-World Wonder is (or how far its search has got), whether it has been built, and every chunk it covers
  (its planned footprint, worked out once in the background). TTD's operator command `/td-explore-bonus` reads it by
  reflection and outlines those chunks on the `/td-explore` map. Read-only: nothing about the sites or the world changes.
- TD Core 1.4.2: `UniqueStructures.status` (search state without waiting).

### Notes
- Vast Structures 1.0.9 only nests the new TD Core. The all-in-one jar is now named
  `Vast Structures + Expeditions-1.4.2+26.3.jar` in `releases/1.4.2/`; separate jars in `releases/1.4.2/separate-mods/`.

## 2026-12-05: Expeditions 1.4.1

### Changed
- **No distance cap on the One-Per-World Wonders.** The site search used to give up past about 25,000 blocks
  (`minimum + 12,000`, at least 25,000); now the only distance rule is `minWonderDistanceFromOrigin` (4,500 blocks by
  default) and the search keeps going out to the world border. The 1,500 exact-check cap added in 1.4.0 is gone too.
  Clue books and their four fragments are unchanged.
- A search cut short by a server stop is no longer saved as "no site"; it runs again on the next start.
- Jars: `releases/1.4.1/terrain-diffusion-mods-1.4.1+26.3.jar` (Expeditions 1.4.1, TD Core 1.4.1, Vast Structures
  1.0.8, which only nests the new TD Core), separate jars in `releases/1.4.1/separate-mods/`.

## 2026-12-05: Expeditions 1.4.0 for Turbocharged Terrain Diffusion 3.9.0

### Changed
- **Built for TTD 3.9.0** (Fabric 26.3, Java 25). TTD stays optional; its hooks are found by reflection.
- **Heights follow TTD's world scale.** All of Expeditions' height rules were written for scale 2 and are now
  stretched above sea level like TTD's terrain, so wonders, megastructures and feature structures keep finding the
  same kind of terrain at scales 1 to 6 (for example the Grand Mountain Archive's cliff band is Y 279-564 at scale 6).
  Scale 2 worlds are unchanged.
- **Wonder site searches screen candidates on TTD's coarse map** and only build real terrain for candidates that
  could fit, instead of an AI tile build for every probe out to 25,000+ blocks.
- **Wonder searches start after TTD has bound the world** (a later phase of the world-load event), so they never
  sample terrain with a stale seed or scale.
- **Megastructures and wonders keep 8 chunks clear of TTD's Overboost mega-structures.**

### Added (TD Core 1.4.0)
- `TerrainDiffusionCompat` (TTD far-lookup scope and world scale), `TdAltitude` (scale-2 heights to world heights),
  `TerrainSampler.coarse` and `altitude()`, `SpiralSearch.SiteRule.screen`, `NearbyStructureSets`.

### Notes
- Vast Structures is unchanged; it is 1.0.7 only because it now nests TD Core 1.4.0.
- Jars: `releases/1.4.0/terrain-diffusion-mods-1.4.0+26.3.jar` (Expeditions 1.4.0 + Vast Structures 1.0.7), separate
  jars in `releases/1.4.0/separate-mods/`. The 1.21.11 port is unchanged.

## 2026-12-03: Vast Structures 1.0.6

### Changed
- **Vanilla structures spawn at vanilla rates again.** The structure-set overrides that made villages, outposts,
  ruined portals, trail ruins, temples, igloos, swamp huts and shipwrecks about 30% denser are removed, so Minecraft's
  own spacing applies (for example villages 34/8 chunks instead of 24/6). The extra biomes, foundations on steep
  terrain and the ancient city depth fix stay.
- **Explorer camps are about 25 times rarer:** 1 per 2,000 chunks instead of 1 per 80. Before, the nearest camp was
  usually only about 70 blocks away; now it is usually 350 or more.
- All-in-one jar: `releases/terrain-diffusion-mods-1.3.5+26.3.jar` (Expeditions 1.3.4 + Vast Structures 1.0.6).
  The 1.21.11 port is unchanged.

## 2026-12-01: Vast Structures 1.0.5

### Changed
- **Ancient cities follow Terrain Diffusion's deeper worlds.** Their start height is now 37 blocks above the
  world floor instead of a fixed Y -27, which is the same spot in a vanilla world (floor -64) and keeps them on the
  underlands cavern floor at every Terrain Diffusion scale (for example Y -107 at scale 2, Y -427 at scale 6).
  Tested at scale 2: located 960 blocks from spawn, built at Y -115 to -108 inside a deep dark grotto.

## 2026-11-29: One jar per Minecraft version

### Added
- **An all-in-one jar for each Minecraft version**, holding Expeditions, Vast Structures and TD Core:
  - `releases/terrain-diffusion-mods-1.3.4+26.3.jar`
  - `releases/terrain-diffusion-mods-1.3.4+1.21.11.jar`

  It is a small `td_mods_bundle` mod with both mods nested inside. Both jars were tested on a plain Fabric server
  with only Fabric API installed: the 26.3 jar on Java 25, the 1.21.11 jar on Java 21.

### Changed
- The separate mod jars moved to `releases/separate-mods/26.3/` and `releases/separate-mods/1.21.11/`. Use either the
  all-in-one jar or the separate jars, never both.

### Fixed
- **The 1.21.11 version crashed at startup on Java 21:** its mixin configs still declared Java 25 compatibility. They
  now declare Java 21.

## 2026-11-29: Minecraft 1.21.11 port

### Added
- **Both mods ported to Minecraft 1.21.11** (Fabric Loader 0.20.1+, Fabric API 0.141.6+1.21.11, Java 21+):
  `td-expeditions-1.3.4+1.21.11.jar` and `td-vast-structures-1.0.4+1.21.11.jar` (now in `releases/separate-mods/1.21.11/`).
  - They have the same content as the 26.3 releases: the One-Per-World Wonders, bosses, clue books, Mending II,
    anvil levels and the hunched Atlas.
  - The source is a separate build in `mc1.21.11/`; see its README for the API and data-format differences.
  - The headless tests check that every structure and wonder builds block-for-block the same as on 26.3.

### Fixed
- **The repository was missing TD Core's `io.github.tdmods.core.build` package** (`StructurePlacer3D`,
  `BlockPalette`, `Palettes`, `SiteSurvey`, `Builders`). The `.gitignore` rule for Gradle's `build/` folders also
  matched this source package, so it was never committed, and a fresh clone could not build. The released jars were
  unaffected. The package is now in the repository, and `.gitignore` exempts source packages named `build`.

## 2026-11-29: Terrain Diffusion Expeditions 1.3.4

### Fixed
- **Atlas no longer has a giant round bulb in the middle of his back.** The 28-block sphere that formed his hunched
  upper back is replaced by:
  - a spine that curves up in one continuous line to meet the world;
  - broad, flat shoulders across his back, with the shoulder blades standing out beneath.

  The world still rests on his shoulders and the internal climb is unchanged.
- Atlases begun with 1.3.3 (pose 2) keep their original back when their remaining chunks generate, so they never tear
  at chunk borders. Upright Atlases from 1.3.0–1.3.2 are likewise unchanged.

## 2026-11-29: Terrain Diffusion Expeditions 1.3.3

### Changed
- **Atlas Holding the World now kneels hunched under the world** instead of standing upright:
  - his torso bends about 30° forward;
  - his head hangs low before his chest;
  - the sphere rests across his upper back, steadied by both raised hands.
- The internal climb follows the new pose: the torso staircase is now a spiral that leans forward with the spine, and
  the arm ramp, forearm ladder and palm tunnel follow the raised arm.
- The height (185 blocks), footprint, vault and guardians are unchanged.
- Atlases in existing worlds keep the upright pose, including one that was only partly generated, so it never tears
  at chunk borders. Plans now save a `pose` version; plans saved by 1.3.0–1.3.2 have none and keep building upright.
  Only newly planned Atlases are hunched.

## 2026-11-28: Pre-wonders release added to `releases/`

### Added
- `releases/pre-wonders/` holds the last release before the One-Per-World Wonders: Expeditions 1.2.0 and Vast
  Structures 1.0.3, for anyone who prefers them. `./gradlew collectReleases` keeps that folder.

## 2026-11-28: Terrain Diffusion Expeditions 1.3.2

### Changed
- **Anvils keep every above-maximum enchantment level, not just Mending II.** Each enchantment on an anvil result
  keeps the highest level it already had on either input, so the wonder rewards are no longer downgraded:
  - Feather Falling V, Unbreaking IV, Efficiency VI, Fortune IV and Impaling V now survive anvil repairs and
    combinations;
  - an anvil still never raises a level past the vanilla maximum: two Unbreaking IV items give IV, never V;
  - combining at or below the maximum is unchanged.

## 2026-11-28: Terrain Diffusion Expeditions 1.3.1

### Changed
- **Mending II is now stronger than Mending I:** it repairs 4 durability per experience point instead of 2.
  Expeditions overrides `minecraft:mending` so its repair factor scales with level; Mending I is unchanged.
- **Mending II stays exclusive to the One-Per-World Wonders.** Mending's maximum level is still 1, so enchanting
  tables, villager trades and random loot only give Mending I.

### Fixed
- Anvils no longer reduce Mending II to Mending I. A result keeps the highest Mending level of its inputs, so two
  Mending I items still give I, and two Mending II items give II, never III.

## 2026-11-28: Terrain Diffusion Expeditions 1.3.0, TD Core 1.3.0, Vast Structures 1.0.4

Version note: this release was requested as 1.2.0, but 1.2.0 jars were already published in `releases/`, so it ships
as **1.3.0** to keep versions unique. TD Core moves to 1.3.0 with it.

### Added
- **Four One-Per-World Wonders** in Expeditions. Each generates at most once per world, at least 4,500 blocks from
  spawn, only in Terrain Diffusion worlds by default:
  - **Isle of Berk:** a 110-block basalt and deepslate island raised from the deep ocean floor to twin crags at
    Y 135, with a harbor pier, longhouses on stilts, villagers and golems, and a Great Hall with dragon and ram totems.
  - **Atlas Holding the World:** a 185-block kneeling titan bracing a 48-block world-sphere with gold meridian bands,
    glass-sealed waterfalls and a crown island. An internal climb runs through the leg, torso and arm to the
    Celestial Core Vault.
  - **Grand Mountain Archive:** a cliffside colonnade with three rose windows and a three-storey vaulted library with
    galleries, catwalks, spiral stairs and an enchanting atrium. A lectern opens the hidden reliquary.
  - **Dwarven Kingdom:** a gatehouse with two dwarf-king statues, a pillared hall with gold capitals and lava grates,
    a foundry with smiths, a throne, and the King's Treasury behind iron doors.
- **Guardian bosses:** each wonder has a named boss and elite guards with boosted attributes and enchanted gear that
  never drops. Bosses call up to three waves of 4–6 goons, at 75%, 50% and 25% health.
- **Title artifacts:** each wonder vault holds exactly one, with Mending II:
  - Storm-Caller of the Deep;
  - Atlas's Sky-Strider Boots;
  - Codex of the High Archivist;
  - Arken-Pick of the Deep.

  New loot tables: `chests/berk_chieftain_vault`, `celestial_vault`, `archive_reliquary` and `dwarven_treasury`.
- **Clue books:** loot function `td_expeditions:inject_wonder_clue`. Each existing Expeditions chest gains one extra
  pool:
  - feature structures: 25% for fragment I (direction) or II (single-axis band);
  - megastructures: 85% for fragment III (half-plane, elevation, terrain) or IV (distance).
- **Config:**
  - `minWonderDistanceFromOrigin`;
  - `clueDropChanceFeature` and `clueDropChanceMegastructure`;
  - `bossSummonWaves`;
  - a `wonders` section with an `enabled` toggle per wonder.
- **TD Core 1.3.0:**
  - one-per-world structure placement `td_core:unique`, with `SpiralSearch`, `UniqueStructures`, the saved
    `UniqueWonderRegistry` and `/locate` support;
  - `GuardianSpec`, `GuardianBossController`, and `StructurePlacer3D.spawnGuardianBoss`, `spawnEliteGuard` and
    `isColumnWritable`;
  - `TerrainSampler.floorY`, and `TerrainSampler.of(ChunkGenerator, RandomState, LevelHeightAccessor)`.
- Tests for wonder placement, wonder builds, clue fragments, vault loot and guardian rules.

### Changed
- Existing Expeditions loot tables gain the clue pool described above. Their other pools are untouched.
- **Vast Structures 1.0.4:** ships TD Core 1.3.0. No gameplay changes.

### Notes
- All ten existing Expeditions structures generate block-for-block as before (checked against pre-change dumps).
- Mending II is stored at level 2 as requested. In 1.3.0 it still repaired like Mending I, and anvils capped it back
  to I; 1.3.1 fixes both.

## 2026-11-28: Terrain Diffusion Expeditions 1.2.0, TD Core 1.2.0, Vast Structures 1.0.3

### Changed
- **Great Hall redesigned** after the film's mountain hall: much higher, carved into the cliff, flanked by colossal
  statues, with the village separate at the mountain's foot.
  - **Hall:** the interior is now 25 wide × 44 deep × **26 high** (was 21 × 32 × 14). Inside:
    - a dirt floor, eight copper-banded dark-oak pillars, and a round table around the fire pit;
    - a golden dragon impaled on a sword, hanging on chains above the fire;
    - ancestor statues, battle tapestries, a row of chiefs' banners and wall torches;
    - a raised back floor with a speaker's dais in front of a carved wall.
  - **Facade:** the cliff itself is now the facade. A recessed archway with copper-banded columns frames **15-tall**
    banded double doors, with walk-through wicket doors.
  - **Statues:** two colossal dragon-rider statues (about 31 blocks) holding burning fire bowls replace the totems.
  - **Village:** it now sits around its own square, with a well and a bell, 40–70 blocks down the slope. A
    lantern-lit stone staircase connects it to the hall.
  - **Stricter site rules:** a cliff at least 22 blocks tall behind the doors, mountain depth checked against the
    taller vault, and the village drop checked.
- **Caldera Colosseum:** the champion's vault door now has a stone frame, so its button stays attached.
- **Vast Structures 1.0.3:** ships TD Core 1.2.0. No gameplay changes.

### Added
- **TD Core 1.2.0:**
  - `StructurePlacer3D.ellipsoid` and `capsule` sculpting primitives;
  - lamp-lined `walkway`s;
  - `encaseAndCarve` now shapes exposed shell to follow the interior, instead of filling its whole box above ground.

## 2026-11-28: Terrain Diffusion Expeditions 1.1.0, TD Core 1.1.0, Vast Structures 1.0.2

### Added
- **Four megastructures** in Expeditions. They are real multi-chunk structures, generated only in Terrain Diffusion
  worlds by default:
  - **Mountain Great Hall & Cliffside Clan Village:**
    - a 21×32×14 vaulted hall dug into a mountain, with a hearth and a chimney to the surface, banquet tables, a
      throne dais and a treasure vault;
    - villagers in five professions, plus iron golems;
    - a stone facade with a 9-tall timber portal, horned deepslate totems and a plaza on stilts;
    - 6–10 village buildings on stilts, linked by auto-graded walkways and bridges.
  - **Titan's Stairway & Sky-Citadel:** a 9-wide staircase climbing 60–80 blocks with switchback landings, statues
    and gatehouses, leading to a ruined 28×28 citadel above Y 150.
  - **Great Valley Aqueduct & Sunken Reservoir Fortress:** two-tier Roman arches spanning a 60–120 block valley to a
    30×25 bastion with a reservoir, barracks, an armory and a waterwheel room.
  - **Hollow Caldera Colosseum:**
    - a 50×50 amphitheatre with eight seating tiers, an arched colonnade and an ambulatory;
    - gladiator cells, an armory and a champion's vault underground.
- **Cave-proofing** for interiors dug into terrain:
  - a 3-block structural shell seals caves, aquifers and ravines;
  - a 3-layer floor pad;
  - a minimum mountain-depth check;
  - per-building stilts in the village.
- Loot tables `td_expeditions:chests/great_hall_vault`, `sky_citadel`, `aqueduct_fortress` and `colosseum_vault`.
- A `megastructures` section in `config/td_expeditions.json` (`enabled`, `rarityMultiplier`).
- Biome tags `#td_expeditions:has_megastructure/<structure>`, and structure sets that data packs can override.
- **TD Core 1.1.0:**
  - `PlannedStructure`, `PlannedPiece`, `StructurePlan`, `StructurePlans`, `TerrainSampler` and `LocalTerrain`, for
    multi-chunk structures that are planned once and built chunk by chunk;
  - `StructurePlacer3D` clipped and measuring modes, `encaseAndCarve`, `walkway`, `decay`, `child` frames and
    `spawnEntity`;
  - `Builders.waterwheel`.
- Megastructure tests: a single-pass build must equal the union of per-chunk builds, writes must stay inside the
  measured bounds and the reference range, plans must survive a save/load round trip, and flat terrain must be
  rejected.

### Changed
- `StructurePlacer3D` picks palette blocks, ruin decay and loot seeds from each block's position. Structures look the
  same as before, but individual block choices in newly generated chunks differ from 1.0.0.
- The lumber mill's waterwheel now comes from the shared `Builders.waterwheel`.
- The Sky-Watcher Observatory accepts summits whose footprint varies by up to 18 blocks (was 10). Live server testing
  showed the old limit rejected nearly every vanilla Jagged Peaks summit; the foundation skirt supports the low side.
- **Vast Structures 1.0.2:** ships TD Core 1.1.0. No gameplay changes.

## 2026-11-27: Terrain Diffusion Expeditions 1.0.0, Vast Structures 1.0.1, TD Core 1.0.0

### Added
- **Terrain Diffusion Expeditions 1.0.0** (`td_expeditions`), a new mod with six procedural 3D structures that
  generate only in Terrain Diffusion worlds by default:
  - Sky-Watcher Observatory, on peaks at Y ≥ 125, about 1 per 48×48 chunks.
  - Dwarven Cliffside Mine Entrance, on steep slopes at Y 70–160, about 1 per 28×28 chunks.
  - Abandoned River Lumber Mill, on flat forest, taiga and river land at Y 60–95, about 1 per 32×32 chunks.
  - Canyon Ambush Barricade, in valleys and passes at Y 62–115, about 1 per 30×30 chunks. It has a tripwire TNT trap
    and persistent illager guards.
  - Highland Cairn & Traveler's Bunker, on plains, meadows and hills at Y 85–140, about 1 per 16×16 chunks.
  - Leviathan Ribcage Excavation, in deserts, badlands, plains and stony shores, about 1 per 52×52 chunks.
  - A loot table for each structure: `td_expeditions:chests/observatory`, `cliff_mine`, `lumber_mill`,
    `canyon_barricade`, `traveler_bunker` and `excavation`.
  - `config/td_expeditions.json` with `onlyInTerrainDiffusion`, `spawnMobs`, `trapsEnabled`, a global spacing
    multiplier, and per-structure `enabled`, `spacingMultiplier` and `rarityMultiplier`.
  - Biome tags `#td_expeditions:has_expedition/<structure>`, which data packs can customize.
  - Headless worldgen tests that run as part of `./gradlew build`.
- **TD Core 1.0.0** (`td_core`), a shared library nested inside both mods:
  - `StructurePlacer3D`: 4-way rotation of positions and block states, a downward foundation skirt, an air-carving
    envelope, framed walls with recessed infill, stair trim, ruin decay, and loot container and mob helpers.
  - `BlockPalette`, shared weathered `Palettes`, and `SiteSurvey` (footprint heights, slope, liquid detection, downhill
    direction, site search).
  - `TerrainDiffusionDetector`, and shared biome tags `#td_core:overworld_land`, `#td_core:overworld_inland` and
    `#td_core:terrain_diffusion`.
- `releases/` now contains the Expeditions jar.

### Changed
- **Vast Structures 1.0.1**: the explorer camp now uses TD Core's shared structure engine. The camp design and its
  placement rules are unchanged; random layout details in newly generated chunks may differ from 1.0.0.
- Vast Structures' all-land biome tags for pillager outposts and ruined portals now reference the shared
  `#td_core:overworld_inland` and `#td_core:overworld_land` tags. They cover the same biomes as before.
- The repository is now a multi-project Gradle build (`td-core`, `td-vast-structures`, `td-expeditions`) with one
  shared toolchain and version file.
- `releases/td-vast-structures-1.0.0+26.3.jar` has been replaced by 1.0.1, so the folder never holds two versions of
  the same mod.

## [1.0.0] - 2026-11-27: Terrain Diffusion Vast Structures

First release, for Minecraft 26.3 (Fabric Loader 0.20.1, Fabric API 0.167.0+26.3, Java 25).

### Added
- Built-in datapack `td_vast_structures:vast_structures`, always enabled on every world, with no manual
  datapack install.
- Broader vanilla structure biome tags (`has_structure/*`) for all five villages, pillager outposts, standard
  and mountain ruined portals, trail ruins, igloos, swamp huts, desert pyramids, and jungle temples.
- Terrain Diffusion's `forest_sparse`, `taiga_sparse`, and `snowy_taiga_sparse` biomes added to
  `#minecraft:is_overworld`, `#minecraft:is_forest`, and `#minecraft:is_taiga` (optional, so worlds without
  Terrain Diffusion still load).
- Terrain adaptation for steep terrain: `beard_thin` for villages and the standard ruined portal, and
  `beard_box` for the pillager outpost, desert pyramid, and jungle temple.
- About 30% denser spacing for villages, pillager outposts, ruined portals, trail ruins, desert pyramids,
  jungle temples, igloos, swamp huts, and shipwrecks.
- Explorer camp surface feature (`td_vast_structures:explorer_camp`): a campfire, ruin wall, lantern post,
  log bench, and supply barrel. Placed in about 1 in 80 chunks of Overworld land, only on dry and fairly
  flat ground.
- Explorer camp loot table (`td_vast_structures:chests/explorer_camp`) with food, torches, coal, copper and
  iron ingots, compasses, empty maps, worn boots, and rare emeralds and golden apples.

[1.0.0]: https://github.com/RyanMichalak9808/td-vanilla-structures/releases/tag/v1.0.0
