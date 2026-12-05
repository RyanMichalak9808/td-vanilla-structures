package io.github.tdexpeditions;

import io.github.tdexpeditions.world.wonder.WonderPlans;
import io.github.tdmods.core.structure.NearbyStructureSets;
import io.github.tdmods.core.structure.TerrainSampler;
import io.github.tdmods.core.unique.SpiralSearch;
import io.github.tdmods.core.world.TdAltitude;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadType;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.IntBinaryOperator;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Turbocharged Terrain Diffusion support: world-scale heights, coarse site screening and Overboost clearance. */
class TtdCompatTest {
    private static final int SEA = 63;

    @BeforeAll
    static void bootstrap() {
        TestWorld.bootstrap();
    }

    /** {@code base} (a scale-2 terrain) as Terrain Diffusion would build it at {@code scale}. */
    static TerrainSampler atScale(IntBinaryOperator base, int sea, int scale, boolean scaleAware, AtomicInteger probes) {
        TdAltitude altitude = new TdAltitude(scale);
        return new TerrainSampler() {
            int floor(int x, int z) {
                probes.incrementAndGet();
                return altitude.y(base.applyAsInt(x, z));
            }

            @Override
            public int surfaceY(int x, int z) {
                return Math.max(floor(x, z), sea);
            }

            @Override
            public boolean isLiquid(int x, int z) {
                return floor(x, z) < sea;
            }

            @Override
            public int floorY(int x, int z) {
                return floor(x, z);
            }

            @Override
            public TdAltitude altitude() {
                return scaleAware ? altitude : TdAltitude.AS_WRITTEN;
            }
        };
    }

    @Test
    void altitudeStretchesOnlyAboveSeaLevel() {
        assertEquals(135, TdAltitude.AS_WRITTEN.y(135));
        assertEquals(63 + 72 * 3, new TdAltitude(6).y(135));
        assertEquals(99, new TdAltitude(1).y(135));
        assertEquals(40, new TdAltitude(6).y(40), "below sea level nothing moves");
        assertEquals(63, new TdAltitude(4).y(63));
        assertEquals(120, new TdAltitude(6).span(40));
    }

    @Test
    void cliffWondersStillFindTheirCliffAtEveryLargerScale() {
        for (Wonder wonder : new Wonder[]{Wonder.GRAND_MOUNTAIN_ARCHIVE, Wonder.DWARVEN_KINGDOM, Wonder.ATLAS_MONOLITH,
                Wonder.ISLE_OF_BERK}) {
            WonderTest.Case c = WonderTest.CASES.get(wonder);
            for (int scale = 2; scale <= 6; scale++) {
                TerrainSampler terrain = atScale(c.terrain(), c.sea(), scale, true, new AtomicInteger());
                Optional<BlockPos> site = WonderPlans.siteRule(wonder, terrain, 28, 12)
                        .or(() -> WonderPlans.siteRule(wonder, terrain, 8, 8));
                assertTrue(site.isPresent(), wonder + " found no site at scale " + scale);
            }
        }
        // Without the scale correction the same Archive cliff at scale 6 sits far above its Y window and is refused:
        // this is what made the wonders vanish in tall worlds.
        TerrainSampler unaware = atScale(WonderTest.cliff(140), Integer.MIN_VALUE, 6, false, new AtomicInteger());
        assertFalse(WonderPlans.siteRule(Wonder.GRAND_MOUNTAIN_ARCHIVE, unaware, 8, 8).isPresent());
    }

    @Test
    void coarseScreenSkipsExactTerrainWhereAWonderCannotBe() {
        long seed = 987_654_321L;
        Wonder wonder = Wonder.GRAND_MOUNTAIN_ARCHIVE;
        SpiralSearch.SiteRule rule = new SpiralSearch.SiteRule() {
            @Override
            public Optional<BlockPos> test(TerrainSampler terrain, int x, int z) {
                return WonderPlans.siteRule(wonder, terrain, x, z);
            }

            @Override
            public boolean screen(TerrainSampler coarse, int x, int z) {
                return WonderPlans.screen(wonder, coarse, x, z);
            }
        };
        // Lowlands everywhere: every exact probe would be an AI tile build in a real world, and none is needed.
        AtomicInteger exact = new AtomicInteger();
        TerrainSampler lowlandCoarse = atScale((x, z) -> 75, Integer.MIN_VALUE, 4, true, new AtomicInteger());
        TerrainSampler lowlandExact = atScale((x, z) -> 75, Integer.MIN_VALUE, 4, true, exact);
        assertFalse(SpiralSearch.search(seed, wonder.id(), 4500, lowlandCoarse, lowlandExact, rule, r -> {
        }, 25_000).isPresent());
        assertEquals(0, exact.get(), "exact terrain was sampled for candidates the coarse map ruled out");

        // On the wonder's own terrain the screened search finds the same site as the plain one.
        IntBinaryOperator cliffs = WonderTest.cliff(140);
        TerrainSampler cliffCoarse = atScale(cliffs, Integer.MIN_VALUE, 4, true, new AtomicInteger());
        TerrainSampler cliffExact = atScale(cliffs, Integer.MIN_VALUE, 4, true, new AtomicInteger());
        Optional<BlockPos> screened = SpiralSearch.search(seed, wonder.id(), 4500, cliffCoarse, cliffExact, rule, r -> {
        });
        Optional<BlockPos> plain = SpiralSearch.search(seed, wonder.id(), 4500, cliffExact, rule);
        assertTrue(screened.isPresent());
        assertEquals(plain, screened);
    }

    @Test
    void searchHasNoDistanceCapBeyondTheMinimum() {
        // A site that only exists 60,000 blocks out (past the old 25,000-block cap) is still found.
        TerrainSampler flat = atScale((x, z) -> 70, Integer.MIN_VALUE, 2, true, new AtomicInteger());
        Optional<BlockPos> far = SpiralSearch.search(1L, "far_test", 4500, flat,
                (t, x, z) -> Math.hypot(x, z) >= 60_000 ? Optional.of(new BlockPos(x, 70, z)) : Optional.empty());
        assertTrue(far.isPresent());
        assertTrue(Math.hypot(far.get().getX(), far.get().getZ()) >= 60_000);
    }

    @Test
    void overboostClearanceFollowsItsPlacementGrid() {
        // The same grid as terrain-diffusion-mc:overboost (spacing 40, separation 14).
        RandomSpreadStructurePlacement overboost = new RandomSpreadStructurePlacement(40, 14, RandomSpreadType.LINEAR, 1749203411);
        long seed = 42L;
        ChunkPos start = overboost.getPotentialStructureChunk(seed, 80, 120);
        int bx = start.getMiddleBlockX(), bz = start.getMiddleBlockZ();
        assertTrue(NearbyStructureSets.nearPotentialStart(overboost, seed, bx, bz, 8));
        assertTrue(NearbyStructureSets.nearPotentialStart(overboost, seed, bx + 7 * 16, bz, 8));
        // Count the columns of a large area that are kept clear: roughly pi * 8^2 / 40^2, about 13%.
        int near = 0, total = 0;
        for (int x = 0; x < 400 * 16; x += 64) {
            for (int z = 0; z < 400 * 16; z += 64) {
                total++;
                if (NearbyStructureSets.nearPotentialStart(overboost, seed, x, z, 8)) {
                    near++;
                }
            }
        }
        double share = near / (double) total;
        assertTrue(share > 0.08 && share < 0.20, "kept-clear share " + share);
    }
}
