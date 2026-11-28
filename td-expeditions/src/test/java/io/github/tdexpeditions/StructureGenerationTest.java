package io.github.tdexpeditions;

import io.github.tdexpeditions.world.ExpeditionFeature;
import io.github.tdexpeditions.world.structure.AbandonedLumberMillFeature;
import io.github.tdexpeditions.world.structure.CanyonBarricadeFeature;
import io.github.tdexpeditions.world.structure.CliffMineEntranceFeature;
import io.github.tdexpeditions.world.structure.HighlandCairnFeature;
import io.github.tdexpeditions.world.structure.LeviathanRibcageFeature;
import io.github.tdexpeditions.world.structure.SkyWatcherObservatoryFeature;
import io.github.tdmods.core.world.TerrainDiffusionDetector;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Blocks;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.function.IntBinaryOperator;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Runs every expedition structure against an in-memory fake world (no server, no game) to catch runtime-only bugs:
 * invalid block-state properties, out-of-range writes beyond the 3x3-chunk feature area, or sites never accepted.
 */
class StructureGenerationTest {
    /** Features may write into the centre chunk and its 8 neighbours: x/z in [centre - 24, centre + 23]. */
    private static final int CHUNK_CENTRE = 8;
    private static final int MIN_OFFSET = -24, MAX_OFFSET = 23;

    @BeforeAll
    static void bootstrap() {
        TestWorld.bootstrap();
    }

    @Test
    void observatoryOnAPeak() {
        // A rounded summit around y = 140.
        run(new SkyWatcherObservatoryFeature(), (x, z) -> 140 - (Math.abs(x - 8) + Math.abs(z - 8)) / 4, false);
    }

    @Test
    void cliffMineOnASteepSlope() {
        // 1.5 blocks of rise per block along +z: about 9 blocks across a 7x7 footprint.
        run(new CliffMineEntranceFeature(), (x, z) -> 110 + (z - 8) * 3 / 2, true);
    }

    @Test
    void lumberMillOnFlatGround() {
        run(new AbandonedLumberMillFeature(), (x, z) -> 70, false);
    }

    @Test
    void barricadeOnAValleyFloor() {
        run(new CanyonBarricadeFeature(), (x, z) -> 80 + ((x + z) & 1), false);
    }

    @Test
    void cairnOnRollingHills() {
        run(new HighlandCairnFeature(), (x, z) -> 100 + (x / 6) % 2, false);
    }

    @Test
    void ribcageOnADesertFlat() {
        run(new LeviathanRibcageFeature(), (x, z) -> 75, false);
    }

    @Test
    void detectsTerrainDiffusionIds() {
        assertTrue(TerrainDiffusionDetector.isTerrainDiffusionId(Identifier.fromNamespaceAndPath("terrain-diffusion-mc", "terrain_diffusion")));
        assertFalse(TerrainDiffusionDetector.isTerrainDiffusionId(Identifier.withDefaultNamespace("overworld")));
        assertFalse(TerrainDiffusionDetector.isTerrainDiffusionId(Identifier.withDefaultNamespace("large_biomes")));
        assertFalse(TerrainDiffusionDetector.isTerrainDiffusionId(Identifier.withDefaultNamespace("amplified")));
    }

    private static void run(ExpeditionFeature feature, IntBinaryOperator terrain, boolean entitiesExpected) {
        for (long seed = 1; seed <= 8; seed++) {
            TestWorld world = new TestWorld(terrain);
            BlockPos origin = new BlockPos(CHUNK_CENTRE, 0, CHUNK_CENTRE);
            boolean placed;
            try {
                placed = feature.generate(world.level, RandomSource.create(seed), origin);
            } catch (TestWorld.EntitiesUnsupported e) {
                assertTrue(entitiesExpected, "unexpected entity spawn in " + feature);
                placed = true; // all blocks were placed before the minecarts
            }
            assertTrue(placed, feature + " found no site with seed " + seed);
            if (seed == 1) {
                world.dump(feature.expedition().id());
            }
            assertTrue(world.writes.size() > 50, feature + " placed only " + world.writes.size() + " blocks");
            for (BlockPos pos : world.writes.keySet()) {
                int dx = pos.getX() - CHUNK_CENTRE, dz = pos.getZ() - CHUNK_CENTRE;
                assertTrue(dx >= MIN_OFFSET && dx <= MAX_OFFSET && dz >= MIN_OFFSET && dz <= MAX_OFFSET,
                        feature + " wrote outside the 3x3-chunk feature area at " + pos);
            }
        }
    }

    @Test
    void lootContainersAreRotatedAndPlaced() {
        TestWorld world = new TestWorld((x, z) -> 75);
        assertTrue(new LeviathanRibcageFeature().generate(world.level, RandomSource.create(3), new BlockPos(8, 0, 8)));
        assertEquals(1, world.writes.values().stream().filter(s -> s.is(Blocks.CHEST)).count());
    }
}
