package io.github.tdexpeditions;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import io.github.tdexpeditions.loot.InjectWonderClueFunction;
import io.github.tdexpeditions.loot.WonderClueGenerator;
import io.github.tdexpeditions.world.wonder.WonderPlans;
import io.github.tdmods.core.build.StructurePlacer3D;
import io.github.tdmods.core.guardian.GuardianBossController;
import io.github.tdmods.core.structure.PlannedPiece;
import io.github.tdmods.core.structure.PlannedStructure;
import io.github.tdmods.core.structure.StructurePlan;
import io.github.tdmods.core.structure.StructurePlans;
import io.github.tdmods.core.structure.TerrainSampler;
import io.github.tdmods.core.unique.SpiralSearch;
import io.github.tdmods.core.unique.UniqueWonderRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.IntBinaryOperator;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The One-Per-World Wonders: placement, clue books, vault loot and the guardian wave rules.
 */
class WonderTest {
    private static final int CX = 8, CZ = 8;
    private static final int SEA = 63;

    @BeforeAll
    static void bootstrap() {
        TestWorld.bootstrap();
        WonderPlans.register();
    }

    // ------------------------------------------------------------------------------------------------
    // Synthetic terrains, each shaped for one wonder around column (CX, CZ)
    // ------------------------------------------------------------------------------------------------

    /** Deep ocean: floor at Y 30 under a sea surface at Y 63. */
    static int ocean(int x, int z) {
        return 30;
    }

    /** Blocky rolling hills, Y 64-95: no ocean, no cliff, and too rough for Atlas. */
    static int hills(int x, int z) {
        return 64 + (int) (SpiralSearch.mix(((long) (x >> 3) << 32) ^ (z >> 3)) & 31);
    }

    static int plateau(int x, int z) {
        return 80 + ((x + z) & 1);
    }

    /** A sheer cliff facing south: its foot at {@code base}, the mountain rising 6 blocks per block north of CZ. */
    static IntBinaryOperator cliff(int base) {
        return (x, z) -> z < CZ ? base + Math.min(110, (CZ - z) * 6) : base - Math.min(20, (z - CZ));
    }

    static TerrainSampler sampler(IntBinaryOperator terrain, int sea) {
        return new TerrainSampler() {
            @Override
            public int surfaceY(int x, int z) {
                return Math.max(terrain.applyAsInt(x, z), sea);
            }

            @Override
            public boolean isLiquid(int x, int z) {
                return terrain.applyAsInt(x, z) < sea;
            }

            @Override
            public int floorY(int x, int z) {
                return terrain.applyAsInt(x, z);
            }
        };
    }

    record Case(IntBinaryOperator terrain, int sea, int minBlocks) {
    }

    static final Map<Wonder, Case> CASES = new EnumMap<>(Map.of(
            Wonder.ISLE_OF_BERK, new Case(WonderTest::ocean, SEA, 200_000),
            Wonder.ATLAS_MONOLITH, new Case(WonderTest::plateau, Integer.MIN_VALUE, 80_000),
            Wonder.GRAND_MOUNTAIN_ARCHIVE, new Case(cliff(140), Integer.MIN_VALUE, 15_000),
            Wonder.DWARVEN_KINGDOM, new Case(cliff(100), Integer.MIN_VALUE, 15_000)));

    // ------------------------------------------------------------------------------------------------
    // 1. Placement: beyond 4,500 blocks, deterministic, once per world
    // ------------------------------------------------------------------------------------------------

    @Test
    void spiralStartsBeyondMinimumAndOnlyMovesOutward() {
        for (Wonder wonder : Wonder.values()) {
            for (long seed : new long[]{0L, 42L, -7_123_456_789L}) {
                SpiralSearch.Start start = SpiralSearch.start(seed, wonder.id(), 4500);
                assertTrue(start.radius() >= 4500, wonder + " starts inside the minimum distance");
                assertEquals(SpiralSearch.WORLD_LIMIT, SpiralSearch.maxRadius(start), wonder + " search has a distance cap");
                List<double[]> visited = new ArrayList<>();
                SpiralSearch.search(seed, wonder.id(), 4500, sampler(WonderTest::plateau, Integer.MIN_VALUE), (t, x, z) -> {
                    visited.add(new double[]{x, z});
                    return visited.size() >= 400 ? Optional.of(new BlockPos(x, 0, z)) : Optional.empty();
                });
                double last = 0;
                for (int i = 0; i < visited.size(); i++) {
                    double r = Math.hypot(visited.get(i)[0], visited.get(i)[1]);
                    assertTrue(r >= 4500 - 1, wonder + " sampled inside the minimum distance: " + r);
                    assertTrue(r >= last - 1.0, wonder + " spiral moved inward"); // rounding to whole blocks only
                    last = Math.max(last, r);
                }
            }
        }
    }

    @Test
    void eachWonderResolvesDeterministicallyBeyond4500() {
        for (Wonder wonder : Wonder.values()) {
            Case c = CASES.get(wonder);
            // Run the real site rule over a world made of the wonder's own terrain, then over rolling hills.
            TerrainSampler everywhere = sampler(c.terrain(), c.sea());
            long seed = 987_654_321L;
            Optional<BlockPos> a = SpiralSearch.search(seed, wonder.id(), 4500, everywhere, (t, x, z) -> WonderPlans.siteRule(wonder, t, x, z));
            Optional<BlockPos> b = SpiralSearch.search(seed, wonder.id(), 4500, everywhere, (t, x, z) -> WonderPlans.siteRule(wonder, t, x, z));
            assertTrue(a.isPresent(), wonder + " found no site on its own terrain");
            assertEquals(a, b, wonder + " site is not deterministic");
            assertTrue(Math.hypot(a.get().getX(), a.get().getZ()) >= 4500, wonder + " resolved inside 4,500 blocks: " + a.get());
            Optional<BlockPos> other = SpiralSearch.search(seed + 1, wonder.id(), 4500, everywhere, (t, x, z) -> WonderPlans.siteRule(wonder, t, x, z));
            assertNotEquals(a, other, wonder + " ignores the world seed");
            // Bounded here only so the test ends: real searches run to the world border.
            assertFalse(SpiralSearch.search(seed, wonder.id(), 4500, null, sampler(WonderTest::hills, Integer.MIN_VALUE),
                    (t, x, z) -> WonderPlans.siteRule(wonder, t, x, z), r -> {
                    }, 25_000).isPresent(), wonder + " accepted rolling hills");
        }
    }

    @Test
    void replanningAtTheSavedSiteGivesTheSamePlan() {
        for (Wonder wonder : Wonder.values()) {
            Case c = CASES.get(wonder);
            TerrainSampler terrain = sampler(c.terrain(), c.sea());
            // Search from a column offset from the ideal one, as the spiral would hit it.
            BlockPos site = WonderPlans.siteRule(wonder, terrain, CX + 20, CZ + 4)
                    .or(() -> WonderPlans.siteRule(wonder, terrain, CX, CZ)).orElseThrow();
            StructurePlan again = WonderPlans.planAt(wonder, terrain, site.getX(), site.getZ(), 0L).orElseThrow();
            assertEquals(site, again.origin(), wonder + " moves when re-planned at its saved site");
        }
    }

    @Test
    void atlasSavedBeforeTheHunchedPoseKeepsItsOriginalPose() {
        Case c = CASES.get(Wonder.ATLAS_MONOLITH);
        StructurePlan plan = WonderPlans.planAt(Wonder.ATLAS_MONOLITH, sampler(c.terrain(), c.sea()), CX, CZ, 12345L).orElseThrow();
        CompoundTag saved = StructurePlans.save(plan);
        assertEquals(io.github.tdexpeditions.world.wonder.AtlasPlan.class, StructurePlans.load(saved).getClass());
        // A plan saved by 1.3.0-1.3.2 has no pose key: it must keep building the upright pose.
        CompoundTag legacy = saved.copy();
        legacy.getCompound("data").orElseThrow().remove("pose");
        StructurePlan old = StructurePlans.load(legacy);
        assertEquals(io.github.tdexpeditions.world.wonder.AtlasPlanV1.class, old.getClass());
        assertEquals(plan.header(), old.header());
        // ... and re-saving it keeps it legacy.
        assertEquals(io.github.tdexpeditions.world.wonder.AtlasPlanV1.class, StructurePlans.load(StructurePlans.save(old)).getClass());
        TestWorld a = new TestWorld(c.terrain(), c.sea()), b = new TestWorld(c.terrain(), c.sea());
        BoundingBox all = new BoundingBox(-30_000_000, -64, -30_000_000, 30_000_000, 320, 30_000_000);
        old.build(StructurePlacer3D.clipped(a.level, old.origin(), old.facing(), old.header().seed(), all));
        plan.build(StructurePlacer3D.clipped(b.level, plan.origin(), plan.facing(), plan.header().seed(), all));
        assertNotEquals(a.writes, b.writes, "legacy and hunched poses should differ");

        // A plan saved by 1.3.3 (pose 2, the round hump) keeps that back; new plans get the broad back (pose 3).
        CompoundTag pose2 = saved.copy();
        pose2.getCompound("data").orElseThrow().putInt("pose", 2);
        StructurePlan hump = StructurePlans.load(pose2);
        assertEquals(2, ((io.github.tdexpeditions.world.wonder.AtlasPlan) hump).pose());
        assertEquals(2, ((io.github.tdexpeditions.world.wonder.AtlasPlan) StructurePlans.load(StructurePlans.save(hump))).pose(),
                "re-saving must keep pose 2");
        assertEquals(3, ((io.github.tdexpeditions.world.wonder.AtlasPlan) plan).pose(), "new plans use the broad back");
        TestWorld h = new TestWorld(c.terrain(), c.sea());
        hump.build(StructurePlacer3D.clipped(h.level, hump.origin(), hump.facing(), hump.header().seed(), all));
        assertNotEquals(h.writes, b.writes, "the 1.3.3 hump and the broad back should differ");
    }

    @Test
    void registryNeverAllowsASecondStart() {
        UniqueWonderRegistry registry = new UniqueWonderRegistry();
        BlockPos site = new BlockPos(5000, 70, -1200);
        registry.resolve("td_expeditions:isle_of_berk", Optional.of(site));
        registry.resolve("td_expeditions:isle_of_berk", Optional.of(new BlockPos(9000, 70, 0))); // ignored: final
        assertEquals(Optional.of(site), registry.get("td_expeditions:isle_of_berk").orElseThrow().site());
        assertTrue(registry.markGenerated("td_expeditions:isle_of_berk", site));
        assertTrue(registry.markGenerated("td_expeditions:isle_of_berk", site), "re-marking the same start must stay valid");
        assertFalse(registry.markGenerated("td_expeditions:isle_of_berk", new BlockPos(7000, 70, 7000)),
                "a second start elsewhere must be refused");
        // Saved and reloaded with the world.
        Tag saved = UniqueWonderRegistry.CODEC.encodeStart(NbtOps.INSTANCE, registry).getOrThrow();
        UniqueWonderRegistry loaded = UniqueWonderRegistry.CODEC.parse(NbtOps.INSTANCE, saved).getOrThrow();
        assertEquals(registry.entries(), loaded.entries());
        assertTrue(loaded.get("td_expeditions:isle_of_berk").orElseThrow().generated());
    }

    // ------------------------------------------------------------------------------------------------
    // Builds: deterministic chunk by chunk, inside the reference range, survive save/load
    // ------------------------------------------------------------------------------------------------

    @Test
    void isleOfBerk() {
        checkBuild(Wonder.ISLE_OF_BERK);
    }

    @Test
    void atlasMonolith() {
        checkBuild(Wonder.ATLAS_MONOLITH);
    }

    @Test
    void grandMountainArchive() {
        checkBuild(Wonder.GRAND_MOUNTAIN_ARCHIVE);
    }

    @Test
    void dwarvenKingdom() {
        checkBuild(Wonder.DWARVEN_KINGDOM);
    }

    @Test
    void wrongTerrainIsRejected() {
        TerrainSampler flat = sampler((x, z) -> 64, Integer.MIN_VALUE);
        TerrainSampler shallow = sampler((x, z) -> 55, SEA);
        for (Wonder wonder : Wonder.values()) {
            assertFalse(WonderPlans.planAt(wonder, flat, CX, CZ, 1L).isPresent() && wonder != Wonder.ATLAS_MONOLITH,
                    wonder + " planned on flat lowland");
        }
        assertFalse(WonderPlans.planAt(Wonder.ISLE_OF_BERK, shallow, CX, CZ, 1L).isPresent(), "Berk on shallow water");
        assertFalse(WonderPlans.planAt(Wonder.ATLAS_MONOLITH, sampler(cliff(80), Integer.MIN_VALUE), CX, CZ, 1L).isPresent(),
                "Atlas on a cliff");
        assertFalse(WonderPlans.planAt(Wonder.GRAND_MOUNTAIN_ARCHIVE, sampler(cliff(100), Integer.MIN_VALUE), CX, CZ, 1L).isPresent(),
                "Archive below Y 135");
    }

    private static void checkBuild(Wonder wonder) {
        Case c = CASES.get(wonder);
        TerrainSampler terrain = sampler(c.terrain(), c.sea());
        StructurePlan plan = WonderPlans.planAt(wonder, terrain, CX, CZ, 12345L)
                .orElseThrow(() -> new AssertionError(wonder + " found no site"));
        assertEquals(plan.header(), WonderPlans.planAt(wonder, terrain, CX, CZ, 12345L).orElseThrow().header());
        BoundingBox bounds = PlannedPiece.measure(plan);
        assertTrue(PlannedStructure.withinReferenceRange(bounds, new ChunkPos(0, 0)),
                wonder + " reaches beyond the 8-chunk reference range: " + bounds);

        TestWorld full = new TestWorld(c.terrain(), c.sea());
        BoundingBox everything = new BoundingBox(-30_000_000, -64, -30_000_000, 30_000_000, 320, 30_000_000);
        plan.build(StructurePlacer3D.clipped(full.level, plan.origin(), plan.facing(), plan.header().seed(), everything));
        long solid = full.writes.values().stream().filter(s -> !s.isAir()).count();
        assertTrue(solid >= c.minBlocks(), wonder + " placed only " + solid + " blocks");
        for (BlockPos pos : full.writes.keySet()) {
            assertTrue(bounds.isInside(pos), wonder + " wrote outside its measured bounds at " + pos);
        }

        TestWorld chunked = new TestWorld(c.terrain(), c.sea());
        for (int cx = bounds.minX() >> 4; cx <= bounds.maxX() >> 4; cx++) {
            for (int cz = bounds.minZ() >> 4; cz <= bounds.maxZ() >> 4; cz++) {
                BoundingBox chunk = new BoundingBox(cx << 4, -64, cz << 4, (cx << 4) + 15, 320, (cz << 4) + 15);
                plan.build(StructurePlacer3D.clipped(chunked.level, plan.origin(), plan.facing(), plan.header().seed(), chunk));
            }
        }
        assertSameBlocks(wonder, full.writes, chunked.writes);

        CompoundTag saved = StructurePlans.save(plan);
        StructurePlan reloaded = StructurePlans.load(saved);
        assertEquals(plan.type(), reloaded.type());
        TestWorld again = new TestWorld(c.terrain(), c.sea());
        reloaded.build(StructurePlacer3D.clipped(again.level, reloaded.origin(), reloaded.facing(), reloaded.header().seed(), everything));
        assertSameBlocks(wonder, full.writes, again.writes);

        // The vault chest is present.
        assertTrue(full.writes.values().stream().anyMatch(s -> s.is(Blocks.CHEST)), wonder + " has no vault chest");
        full.dump(wonder.id());
    }

    private static void assertSameBlocks(Wonder wonder, Map<BlockPos, BlockState> expected, Map<BlockPos, BlockState> actual) {
        for (Map.Entry<BlockPos, BlockState> e : expected.entrySet()) {
            BlockState got = actual.getOrDefault(e.getKey(), Blocks.VOID_AIR.defaultBlockState());
            if (!got.equals(e.getValue())) {
                throw new AssertionError(wonder + " differs at " + e.getKey() + ": expected " + e.getValue() + " but got " + got);
            }
        }
        assertEquals(expected.size(), actual.size(), wonder + " wrote a different number of blocks");
    }

    // ------------------------------------------------------------------------------------------------
    // 2. Clues
    // ------------------------------------------------------------------------------------------------

    @Test
    void cluePicksEveryEnabledWonderUniformly() {
        RandomSource random = RandomSource.create(7);
        int[] hits = new int[Wonder.values().length];
        for (int i = 0; i < 8000; i++) {
            hits[InjectWonderClueFunction.choose(hits.length, random)]++;
        }
        for (int h : hits) {
            assertTrue(h > 1700 && h < 2300, "clue picks are not uniform across wonders: " + java.util.Arrays.toString(hits));
        }
    }

    @Test
    void fragmentTwoAlwaysUsesOneFixedAxis() {
        for (Wonder wonder : Wonder.values()) {
            for (long seed = 0; seed < 50; seed++) {
                boolean onX = WonderClueGenerator.bandOnX(seed, wonder);
                Set<String> bands = new HashSet<>();
                BlockPos site = new BlockPos(6123, 90, -7345);
                for (int copy = 0; copy < 5; copy++) {
                    assertEquals(onX, WonderClueGenerator.bandOnX(seed, wonder), "axis changed between books");
                    WonderClueGenerator.Clue clue = WonderClueGenerator.clue(wonder, 2, site, seed);
                    String text = clue.pages().getFirst();
                    assertTrue(text.contains((onX ? "X" : "Z") + " lies between"), text);
                    assertFalse(text.contains((onX ? "Z" : "X") + " lies between"), text);
                    bands.add(text);
                }
                assertEquals(1, bands.size(), "fragment II varies between copies");
                int[] band = WonderClueGenerator.band(seed, wonder, site);
                int c = onX ? site.getX() : site.getZ();
                assertEquals(WonderClueGenerator.BAND_WIDTH - 1, band[1] - band[0]);
                assertTrue(c >= band[0] && c <= band[1], "band misses the site");
                // Fragment III names the other axis.
                String three = WonderClueGenerator.clue(wonder, 3, site, seed).pages().getFirst();
                assertTrue(three.contains((onX ? "Z" : "X") + " is "), three);
            }
        }
        // Both axes occur across worlds.
        Set<Boolean> axes = new HashSet<>();
        for (long seed = 0; seed < 50; seed++) {
            axes.add(WonderClueGenerator.bandOnX(seed, Wonder.ISLE_OF_BERK));
        }
        assertEquals(2, axes.size());
    }

    @Test
    void cluesNameTheWonderAndHoldOneConstraint() {
        BlockPos site = new BlockPos(-5200, 140, -5100);
        for (Wonder wonder : Wonder.values()) {
            for (int f = 1; f <= 4; f++) {
                WonderClueGenerator.Clue clue = WonderClueGenerator.clue(wonder, f, site, 1L);
                assertTrue(clue.title().length() <= 32, "title too long: " + clue.title());
                assertTrue(clue.pages().getFirst().contains(wonder.displayName()));
            }
        }
        assertTrue(WonderClueGenerator.clue(Wonder.DWARVEN_KINGDOM, 1, site, 1L).pages().getFirst().contains("North-Western"));
        assertEquals(7500, WonderClueGenerator.roundedDistance(site));
        String one = WonderClueGenerator.clue(Wonder.DWARVEN_KINGDOM, 1, site, 1L).pages().getFirst();
        assertFalse(one.matches("(?s).*\\d{3,}.*"), "fragment I must reveal only a direction: " + one);
    }

    // ------------------------------------------------------------------------------------------------
    // 3. Vault loot and guardians
    // ------------------------------------------------------------------------------------------------

    static JsonObject lootTable(String name) throws IOException {
        String path = "/data/td_expeditions/loot_table/chests/" + name + ".json";
        try (InputStream in = WonderTest.class.getResourceAsStream(path)) {
            assertNotNull(in, path);
            return JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
        }
    }

    static void collect(JsonElement e, String key, List<JsonElement> out) {
        if (e.isJsonObject()) {
            for (Map.Entry<String, JsonElement> kv : e.getAsJsonObject().entrySet()) {
                if (kv.getKey().equals(key)) {
                    out.add(kv.getValue());
                }
                collect(kv.getValue(), key, out);
            }
        } else if (e.isJsonArray()) {
            for (JsonElement c : e.getAsJsonArray()) {
                collect(c, key, out);
            }
        }
    }

    @Test
    void eachVaultHasOneTitleArtifactWithMendingTwo() throws IOException {
        Map<Wonder, String> titles = Map.of(
                Wonder.ISLE_OF_BERK, "Storm-Caller of the Deep",
                Wonder.ATLAS_MONOLITH, "Atlas's Sky-Strider Boots",
                Wonder.GRAND_MOUNTAIN_ARCHIVE, "Codex of the High Archivist",
                Wonder.DWARVEN_KINGDOM, "Arken-Pick of the Deep");
        for (Wonder wonder : Wonder.values()) {
            String table = wonder.lootTable().identifier().getPath().substring("chests/".length());
            JsonObject json = lootTable(table);
            List<JsonElement> names = new ArrayList<>();
            collect(json, "name", names);
            long titled = names.stream().filter(JsonElement::isJsonObject).count();
            assertEquals(1, titled, wonder + " must have exactly one named title artifact");
            JsonObject name = names.stream().filter(JsonElement::isJsonObject).findFirst().orElseThrow().getAsJsonObject();
            assertEquals(titles.get(wonder), name.get("text").getAsString());
            // The title artifact sits alone in a one-roll pool, so a chest holds it exactly once.
            JsonObject titlePool = null;
            for (JsonElement pool : json.getAsJsonArray("pools")) {
                if (pool.toString().contains(titles.get(wonder))) {
                    titlePool = pool.getAsJsonObject();
                }
            }
            assertNotNull(titlePool);
            assertEquals(1, titlePool.get("rolls").getAsInt());
            assertEquals(1, titlePool.getAsJsonArray("entries").size());
            assertTrue(titlePool.toString().contains("\"minecraft:mending\":2"), wonder + " title artifact lacks Mending II");
        }
    }

    @Test
    void everyMendingRewardIsMendingTwo() throws IOException {
        String[] tables = {"berk_chieftain_vault", "celestial_vault", "archive_reliquary", "dwarven_treasury",
                "observatory", "cliff_mine", "lumber_mill", "canyon_barricade", "traveler_bunker", "excavation",
                "great_hall_vault", "sky_citadel", "aqueduct_fortress", "colosseum_vault"};
        int mendings = 0;
        for (String t : tables) {
            List<JsonElement> enchantments = new ArrayList<>();
            collect(lootTable(t), "enchantments", enchantments);
            for (JsonElement e : enchantments) {
                JsonElement mending = e.getAsJsonObject().get("minecraft:mending");
                if (mending != null) {
                    mendings++;
                    assertTrue(mending.isJsonPrimitive() && mending.getAsInt() == 2, t + " has Mending other than II: " + mending);
                }
            }
        }
        assertTrue(mendings >= 8, "expected Mending II on the four artifacts, the elytra and the four-plus books: " + mendings);
    }

    @Test
    void clueBooksAreInjectedIntoEveryOtherChest() throws IOException {
        for (String t : new String[]{"observatory", "cliff_mine", "lumber_mill", "canyon_barricade", "traveler_bunker", "excavation"}) {
            assertTrue(lootTable(t).toString().contains("\"source\":\"feature\",\"fragments\":[1,2]"), t);
        }
        for (String t : new String[]{"great_hall_vault", "sky_citadel", "aqueduct_fortress", "colosseum_vault"}) {
            assertTrue(lootTable(t).toString().contains("\"source\":\"megastructure\",\"fragments\":[3,4]"), t);
        }
    }

    @Test
    void mendingTwoRepairsTwiceAsMuchButCannotBeObtainedNormally() throws IOException {
        JsonObject mending;
        try (InputStream in = WonderTest.class.getResourceAsStream("/data/minecraft/enchantment/mending.json")) {
            assertNotNull(in);
            mending = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
        }
        // Max level stays 1: tables, trades and random loot can only give Mending I.
        assertEquals(1, mending.get("max_level").getAsInt());
        JsonElement factor = mending.getAsJsonObject("effects").getAsJsonArray("minecraft:repair_with_xp").get(0)
                .getAsJsonObject().getAsJsonObject("effect").get("factor");
        net.minecraft.world.item.enchantment.LevelBasedValue value = net.minecraft.world.item.enchantment.LevelBasedValue.CODEC
                .parse(com.mojang.serialization.JsonOps.INSTANCE, factor).getOrThrow();
        assertEquals(2.0F, value.calculate(1), "Mending I must stay vanilla");
        assertEquals(4.0F, value.calculate(2), "Mending II repairs twice as much per experience point");
    }

    @Test
    void anvilKeepsAboveMaxLevelsButNeverForgesThem() {
        // Vanilla clamps every anvil result to the enchantment's max level (Mending 1, Unbreaking 3, Efficiency 5...).
        assertEquals(1, io.github.tdexpeditions.enchant.AnvilLevels.anvilLevel(1, 1, 1), "Mending I + I must not become II");
        assertEquals(2, io.github.tdexpeditions.enchant.AnvilLevels.anvilLevel(1, 0, 2), "a Mending II book applied to a tool");
        assertEquals(2, io.github.tdexpeditions.enchant.AnvilLevels.anvilLevel(1, 2, 1), "Mending II + I keeps II");
        assertEquals(2, io.github.tdexpeditions.enchant.AnvilLevels.anvilLevel(1, 2, 2), "Mending II + II stays II, never III");
        assertEquals(4, io.github.tdexpeditions.enchant.AnvilLevels.anvilLevel(3, 4, 0), "Unbreaking IV survives a repair");
        assertEquals(4, io.github.tdexpeditions.enchant.AnvilLevels.anvilLevel(3, 4, 4), "Unbreaking IV + IV stays IV, never V");
        assertEquals(3, io.github.tdexpeditions.enchant.AnvilLevels.anvilLevel(3, 3, 3), "Unbreaking III + III stays III");
        assertEquals(6, io.github.tdexpeditions.enchant.AnvilLevels.anvilLevel(5, 6, 5), "Efficiency VI + V keeps VI");
        assertEquals(4, io.github.tdexpeditions.enchant.AnvilLevels.anvilLevel(4, 3, 3), "normal combining is unchanged");
        assertEquals(0, io.github.tdexpeditions.enchant.AnvilLevels.anvilLevel(0, 2, 0), "dropped enchantments stay dropped");
    }

    @Test
    void guardianWavesFollowTheThresholds() {
        assertFalse(GuardianBossController.waveDue(0.80F, 0));
        assertTrue(GuardianBossController.waveDue(0.75F, 0));
        assertFalse(GuardianBossController.waveDue(0.60F, 1));
        assertTrue(GuardianBossController.waveDue(0.50F, 1));
        assertTrue(GuardianBossController.waveDue(0.10F, 2));
        assertFalse(GuardianBossController.waveDue(0.01F, 3), "a boss calls at most three waves");
    }

    @Test
    void guardianSpecsMatchTheirRoles() {
        var bosses = List.of(io.github.tdexpeditions.world.wonder.WonderGuardians.SKALLAGRIM,
                io.github.tdexpeditions.world.wonder.WonderGuardians.AETHELON,
                io.github.tdexpeditions.world.wonder.WonderGuardians.BLIND_ARCHIVIST,
                io.github.tdexpeditions.world.wonder.WonderGuardians.THRAIN);
        double[] knockback = {0.85, 0.90, 0.80, 0.85};
        for (int i = 0; i < bosses.size(); i++) {
            assertEquals(knockback[i], bosses.get(i).knockbackResistance());
            assertFalse(bosses.get(i).gear().isEmpty());
        }
        for (Wonder wonder : Wonder.values()) {
            var goons = io.github.tdexpeditions.world.wonder.WonderGuardians.GOONS.get(wonder);
            assertFalse(goons.isEmpty());
            for (var goon : goons) {
                assertTrue(goon.maxHealth() >= 35 && goon.maxHealth() <= 45, goon.name() + " health " + goon.maxHealth());
            }
        }
    }

    @Test
    void everyWonderFightHasTheSamePowerLevel() {
        var placed = io.github.tdexpeditions.world.wonder.WonderGuardians.PLACED;
        assertEquals(Wonder.values().length, placed.size());
        for (var specs : placed.values()) {
            for (int i = 0; i < specs.size(); i++) {
                var spec = specs.get(i);
                if (spec.gear().isEmpty()) {
                    continue; // the unarmored casters (breezes and the Rune-Keeper)
                }
                assertEquals(i == 0 ? 80 : 15, critsToKill(spec), spec.name());
                boolean ranged = spec.gear().get(EquipmentSlot.MAINHAND).item() == Items.BOW
                        || spec.gear().get(EquipmentSlot.MAINHAND).item() == Items.TRIDENT;
                assertEquals(i == 0 ? 2.5 : ranged ? 1.25 : 1.7, heartsPerHit(spec), i == 0 ? 0.2 : 0.1, spec.name());
            }
        }
    }

    /** Critical hits a Sharpness V netherite sword needs: 8 x 1.5, plus 3 for the enchantment. */
    static int critsToKill(io.github.tdmods.core.guardian.GuardianSpec spec) {
        double armor = spec.armor(), toughness = 0;
        int protection = 0;
        for (var e : spec.gear().entrySet()) {
            if (e.getKey() == EquipmentSlot.MAINHAND || e.getKey() == EquipmentSlot.OFFHAND) {
                continue;
            }
            armor += items().get(e.getValue().item())[0];
            toughness += items().get(e.getValue().item())[1];
            protection += level(e.getValue(), Enchantments.PROTECTION);
        }
        return (int) Math.ceil(spec.maxHealth() / afterArmor(8 * 1.5 + 3, armor, toughness, protection));
    }

    /** Hearts a player in full Protection IV netherite loses per hit on Hard, where mobs deal half as much again. */
    static double heartsPerHit(io.github.tdmods.core.guardian.GuardianSpec spec) {
        var weapon = spec.gear().get(EquipmentSlot.MAINHAND);
        int sharpness = level(weapon, Enchantments.SHARPNESS), power = level(weapon, Enchantments.POWER);
        double enchanted = sharpness + power > 0 ? 0.5 * (sharpness + power) + 0.5 : 0;
        double damage;
        if (weapon.item() == Items.BOW) {
            damage = Math.ceil((2 + 0.11 * 3 + enchanted) * 1.6); // an arrow's base damage on Hard, times its speed
        } else if (weapon.item() == Items.TRIDENT) {
            damage = 8 + enchanted;
        } else {
            damage = spec.attackDamage() + items().get(weapon.item())[0] + enchanted;
        }
        return afterArmor(damage * 1.5, 20, 12, 16) / 2;
    }

    private static double afterArmor(double damage, double armor, double toughness, int protection) {
        double effective = Math.clamp(armor - damage / (2 + toughness / 4), armor * 0.2, 20);
        return damage * (1 - effective / 25) * (1 - Math.min(20, protection) / 25.0);
    }

    private static int level(io.github.tdmods.core.guardian.GuardianSpec.Gear gear, Object enchantment) {
        return gear.enchantments().stream().filter(e -> e.enchantment() == enchantment).mapToInt(e -> e.level()).sum();
    }

    /** Vanilla armor points and toughness, or a weapon's added damage (item components are not bound in unit tests). */
    private static java.util.Map<Item, double[]> items() {
        return java.util.Map.ofEntries(
            java.util.Map.entry(Items.NETHERITE_HELMET, new double[]{3, 3}), java.util.Map.entry(Items.NETHERITE_CHESTPLATE, new double[]{8, 3}),
            java.util.Map.entry(Items.NETHERITE_LEGGINGS, new double[]{6, 3}), java.util.Map.entry(Items.NETHERITE_BOOTS, new double[]{3, 3}),
            java.util.Map.entry(Items.DIAMOND_HELMET, new double[]{3, 2}), java.util.Map.entry(Items.DIAMOND_CHESTPLATE, new double[]{8, 2}),
            java.util.Map.entry(Items.DIAMOND_LEGGINGS, new double[]{6, 2}), java.util.Map.entry(Items.DIAMOND_BOOTS, new double[]{3, 2}),
            java.util.Map.entry(Items.NETHERITE_AXE, new double[]{9}), java.util.Map.entry(Items.DIAMOND_AXE, new double[]{8}),
            java.util.Map.entry(Items.NETHERITE_SWORD, new double[]{7}), java.util.Map.entry(Items.DIAMOND_SWORD, new double[]{6}));
    }
}
