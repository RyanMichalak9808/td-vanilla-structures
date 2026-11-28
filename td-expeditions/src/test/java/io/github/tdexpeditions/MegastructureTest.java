package io.github.tdexpeditions;

import io.github.tdexpeditions.world.mega.ExpeditionMegaStructure;
import io.github.tdmods.core.build.StructurePlacer3D;
import io.github.tdmods.core.structure.PlannedPiece;
import io.github.tdmods.core.structure.PlannedStructure;
import io.github.tdmods.core.structure.StructurePlan;
import io.github.tdmods.core.structure.StructurePlans;
import io.github.tdmods.core.structure.TerrainSampler;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.Optional;
import java.util.function.IntBinaryOperator;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Plans every megastructure on a synthetic terrain shaped for it, then checks the properties chunk-by-chunk
 * generation depends on:
 * <ul>
 *   <li><b>determinism</b>: building once unclipped equals the union of one clipped build per chunk, block for block
 *       (otherwise the structure would tear along chunk borders);</li>
 *   <li><b>bounds</b>: every write lies inside the measured bounding box, and the box lies within the 8-chunk
 *       reference range of the start chunk;</li>
 *   <li><b>persistence</b>: the plan survives an NBT round trip and builds identically afterwards;</li>
 *   <li><b>terrain rules</b>: flat lowland is rejected.</li>
 * </ul>
 */
class MegastructureTest {
    private static final int CX = 8, CZ = 8; // centre of start chunk (0, 0)

    @BeforeAll
    static void bootstrap() {
        TestWorld.bootstrap();
        io.github.tdexpeditions.world.mega.ExpeditionMegaStructures.register();
    }

    /** A steep mountain rising north of the start chunk; a long slope falls away south to the village site. */
    static int mountainside(int x, int z) {
        return z < CZ ? 80 + Math.min(100, (CZ - z) * 4) : 80 - (z - CZ) / 2;
    }

    /** A cone-shaped peak 48 blocks north of the start chunk, summit at y 200. */
    static int peak(int x, int z) {
        double d = Math.hypot(x - CX, z - (CZ - 48));
        return 200 - (int) Math.round(d * 0.8);
    }

    /** A valley along z, 72 blocks wide between its rims, plateaus at y 90 on both sides. */
    static int valley(int x, int z) {
        return 64 + Math.min(26, Math.max(0, (Math.abs(x - CX) - 25) * 2));
    }

    static int plateau(int x, int z) {
        return 100 + ((x + z) & 1);
    }

    @Test
    void greatHall() {
        check(Megastructure.GREAT_HALL, MegastructureTest::mountainside, 8_000);
    }

    @Test
    void titansStairway() {
        check(Megastructure.TITANS_STAIRWAY, MegastructureTest::peak, 5_000);
    }

    @Test
    void valleyAqueduct() {
        check(Megastructure.VALLEY_AQUEDUCT, MegastructureTest::valley, 8_000);
    }

    @Test
    void calderaColosseum() {
        check(Megastructure.CALDERA_COLOSSEUM, MegastructureTest::plateau, 8_000);
    }

    @Test
    void flatLowlandIsRejected() {
        for (Megastructure kind : Megastructure.values()) {
            assertFalse(plan(kind, (x, z) -> 64).isPresent(), kind + " planned on flat lowland");
        }
    }

    private static Optional<StructurePlan> plan(Megastructure kind, IntBinaryOperator terrain) {
        TerrainSampler sampler = new TerrainSampler() {
            @Override
            public int surfaceY(int x, int z) {
                return terrain.applyAsInt(x, z);
            }

            @Override
            public boolean isLiquid(int x, int z) {
                return false;
            }
        };
        return ExpeditionMegaStructure.planFor(kind, sampler, CX, CZ, 12345L);
    }

    private static void check(Megastructure kind, IntBinaryOperator terrain, int minBlocks) {
        StructurePlan plan = plan(kind, terrain).orElseThrow(() -> new AssertionError(kind + " found no site"));
        BoundingBox bounds = PlannedPiece.measure(plan);
        assertTrue(PlannedStructure.withinReferenceRange(bounds, new ChunkPos(0, 0)),
                kind + " reaches beyond the 8-chunk reference range: " + bounds);

        // Full build in one pass.
        TestWorld full = new TestWorld(terrain);
        BoundingBox everything = new BoundingBox(-30_000_000, -64, -30_000_000, 30_000_000, 320, 30_000_000);
        plan.build(StructurePlacer3D.clipped(full.level, plan.origin(), plan.facing(), plan.header().seed(), everything));
        long solid = full.writes.values().stream().filter(s -> !s.isAir()).count();
        assertTrue(solid >= minBlocks, kind + " placed only " + solid + " blocks");
        for (BlockPos pos : full.writes.keySet()) {
            assertTrue(bounds.isInside(pos), kind + " wrote outside its measured bounds at " + pos);
        }

        // Chunk-by-chunk, exactly as world generation calls PlannedPiece.postProcess.
        TestWorld chunked = new TestWorld(terrain);
        for (int cx = bounds.minX() >> 4; cx <= bounds.maxX() >> 4; cx++) {
            for (int cz = bounds.minZ() >> 4; cz <= bounds.maxZ() >> 4; cz++) {
                BoundingBox chunk = new BoundingBox(cx << 4, -64, cz << 4, (cx << 4) + 15, 320, (cz << 4) + 15);
                plan.build(StructurePlacer3D.clipped(chunked.level, plan.origin(), plan.facing(), plan.header().seed(), chunk));
            }
        }
        assertSameBlocks(kind, full.writes, chunked.writes);

        // Save, reload and rebuild.
        CompoundTag saved = StructurePlans.save(plan);
        StructurePlan reloaded = StructurePlans.load(saved);
        assertEquals(plan.type(), reloaded.type());
        TestWorld again = new TestWorld(terrain);
        reloaded.build(StructurePlacer3D.clipped(again.level, reloaded.origin(), reloaded.facing(), reloaded.header().seed(), everything));
        assertSameBlocks(kind, full.writes, again.writes);

        full.dump(kind.id());
    }

    private static void assertSameBlocks(Megastructure kind, Map<BlockPos, BlockState> expected, Map<BlockPos, BlockState> actual) {
        for (Map.Entry<BlockPos, BlockState> e : expected.entrySet()) {
            BlockState got = actual.getOrDefault(e.getKey(), Blocks.VOID_AIR.defaultBlockState());
            if (!got.equals(e.getValue())) {
                throw new AssertionError(kind + " differs at " + e.getKey() + ": expected " + e.getValue() + " but got " + got);
            }
        }
        assertEquals(expected.size(), actual.size(), kind + " wrote a different number of blocks");
    }
}
