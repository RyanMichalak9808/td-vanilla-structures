package io.github.tdexpeditions;

import io.github.tdexpeditions.config.ExpeditionsConfig;
import io.github.tdexpeditions.world.ExpeditionFeature;
import io.github.tdexpeditions.world.structure.AbandonedLumberMillFeature;
import io.github.tdexpeditions.world.structure.CanyonBarricadeFeature;
import io.github.tdexpeditions.world.structure.CliffMineEntranceFeature;
import io.github.tdexpeditions.world.structure.HighlandCairnFeature;
import io.github.tdexpeditions.world.structure.LeviathanRibcageFeature;
import io.github.tdexpeditions.world.structure.SkyWatcherObservatoryFeature;
import io.github.tdmods.core.world.TerrainDiffusionDetector;
import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.MappedRegistry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.resources.Identifier;
import net.minecraft.server.Bootstrap;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Proxy;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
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
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        bindBlockTags();
        ExpeditionsConfig.get().spawnMobs = false; // the fake world has no ServerLevel to spawn entities into
    }

    /** Block tags are data-driven and not loaded by a bare bootstrap; bind the ones worldgen code reads. */
    private static void bindBlockTags() {
        Map<TagKey<Block>, List<Holder<Block>>> tags = new HashMap<>();
        tags.put(BlockTags.LOGS, holders(Blocks.OAK_LOG, Blocks.SPRUCE_LOG, Blocks.DARK_OAK_LOG, Blocks.STRIPPED_OAK_LOG,
                Blocks.STRIPPED_SPRUCE_LOG));
        tags.put(BlockTags.LEAVES, holders(Blocks.OAK_LEAVES, Blocks.SPRUCE_LEAVES));
        tags.put(BlockTags.DIRT, holders(Blocks.DIRT, Blocks.GRASS_BLOCK, Blocks.COARSE_DIRT));
        tags.put(BlockTags.ICE, holders(Blocks.ICE, Blocks.PACKED_ICE));
        // Bootstrap leaves the registry unfrozen here; binding then freezing pushes the tags into every block holder,
        // as server startup does.
        MappedRegistry<Block> registry = (MappedRegistry<Block>) BuiltInRegistries.BLOCK;
        registry.bindAllTagsToEmpty();
        registry.bindTags(tags);
        registry.freeze();
    }

    private static List<Holder<Block>> holders(Block... blocks) {
        return Arrays.stream(blocks).map(BuiltInRegistries.BLOCK::wrapAsHolder).toList();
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
            FakeWorld world = new FakeWorld(terrain);
            BlockPos origin = new BlockPos(CHUNK_CENTRE, 0, CHUNK_CENTRE);
            boolean placed;
            try {
                placed = feature.generate(world.level, RandomSource.create(seed), origin);
            } catch (EntitiesUnsupported e) {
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
        FakeWorld world = new FakeWorld((x, z) -> 75);
        assertTrue(new LeviathanRibcageFeature().generate(world.level, RandomSource.create(3), new BlockPos(8, 0, 8)));
        assertEquals(1, world.writes.values().stream().filter(s -> s.is(Blocks.CHEST)).count());
    }

    private static final class EntitiesUnsupported extends RuntimeException {
    }

    /** A WorldGenLevel backed by a height function plus a map of written blocks. */
    private static final class FakeWorld {
        final Map<BlockPos, BlockState> writes = new HashMap<>();
        final IntBinaryOperator terrain;
        final WorldGenLevel level;

        FakeWorld(IntBinaryOperator terrain) {
            this.terrain = terrain;
            InvocationHandler handler = (proxy, method, args) -> switch (method.getName()) {
                case "getBlockState" -> state((BlockPos) args[0]);
                case "setBlock" -> {
                    writes.put(((BlockPos) args[0]).immutable(), (BlockState) args[1]);
                    yield true;
                }
                case "getHeight" -> args == null ? 384 : height((Integer) args[1], (Integer) args[2]);
                case "getMinY" -> -64;
                case "getSeed" -> 42L;
                case "getBlockEntity" -> null;
                case "getLevel", "getCurrentDifficultyAt", "addFreshEntity" -> throw new EntitiesUnsupported();
                case "hashCode" -> System.identityHashCode(proxy);
                case "equals" -> proxy == args[0];
                case "toString" -> "FakeWorld";
                default -> {
                    if (method.isDefault()) {
                        yield InvocationHandler.invokeDefault(proxy, method, args);
                    }
                    throw new UnsupportedOperationException("FakeWorld does not implement " + method);
                }
            };
            this.level = (WorldGenLevel) Proxy.newProxyInstance(WorldGenLevel.class.getClassLoader(),
                    new Class<?>[]{WorldGenLevel.class}, handler);
        }

        /** With -Dtd.dumpDir=..., writes "x y z block" lines so structures can be rendered for visual review. */
        void dump(String name) {
            String dir = System.getProperty("td.dumpDir");
            if (dir == null) {
                return;
            }
            try {
                java.nio.file.Files.createDirectories(java.nio.file.Path.of(dir));
                StringBuilder out = new StringBuilder();
                writes.forEach((pos, state) -> {
                    if (!state.isAir()) {
                        out.append(pos.getX()).append(' ').append(pos.getY()).append(' ').append(pos.getZ()).append(' ')
                                .append(BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath()).append('\n');
                    }
                });
                java.nio.file.Files.writeString(java.nio.file.Path.of(dir, name + ".txt"), out);
            } catch (java.io.IOException e) {
                throw new java.io.UncheckedIOException(e);
            }
        }

        BlockState state(BlockPos pos) {
            BlockState written = writes.get(pos);
            if (written != null) {
                return written;
            }
            return pos.getY() < terrain.applyAsInt(pos.getX(), pos.getZ())
                    ? Blocks.STONE.defaultBlockState() : Blocks.AIR.defaultBlockState();
        }

        /** MOTION_BLOCKING_NO_LEAVES-style height: first air above the highest non-air block. */
        int height(int x, int z) {
            int top = terrain.applyAsInt(x, z);
            for (int y = top + 40; y >= top - 40; y--) {
                if (!state(new BlockPos(x, y, z)).isAir()) {
                    return y + 1;
                }
            }
            return top;
        }
    }
}
