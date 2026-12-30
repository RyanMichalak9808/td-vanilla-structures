package io.github.tdexpeditions;

import io.github.tdexpeditions.config.ExpeditionsConfig;
import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.MappedRegistry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.Bootstrap;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Proxy;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.IntBinaryOperator;

/**
 * An in-memory {@link WorldGenLevel} for headless worldgen tests: terrain is stone below a height function and air
 * above it; every block written is recorded in {@link #writes}.
 */
final class TestWorld {
    private static boolean bootstrapped;

    final Map<BlockPos, BlockState> writes = new HashMap<>();
    final IntBinaryOperator terrain;
    final WorldGenLevel level;
    /** Columns whose terrain lies below this height are flooded with water up to it (exclusive). */
    int seaLevel = Integer.MIN_VALUE;

    /** Boots Minecraft's registries once and binds the block tags worldgen code reads. */
    static synchronized void bootstrap() {
        if (bootstrapped) {
            return;
        }
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        Map<TagKey<Block>, List<Holder<Block>>> tags = new HashMap<>();
        tags.put(BlockTags.LOGS, holders(Blocks.OAK_LOG, Blocks.SPRUCE_LOG, Blocks.DARK_OAK_LOG, Blocks.STRIPPED_OAK_LOG,
                Blocks.STRIPPED_SPRUCE_LOG));
        tags.put(BlockTags.LEAVES, holders(Blocks.OAK_LEAVES, Blocks.SPRUCE_LEAVES));
        tags.put(BlockTags.DIRT, holders(Blocks.DIRT, Blocks.GRASS_BLOCK, Blocks.COARSE_DIRT));
        tags.put(BlockTags.ICE, holders(Blocks.ICE, Blocks.PACKED_ICE));
        // Bootstrap leaves the registry unfrozen here; binding then freezing pushes the tags into every block
        // holder, as server startup does.
        MappedRegistry<Block> registry = (MappedRegistry<Block>) BuiltInRegistries.BLOCK;
        registry.bindAllTagsToEmpty();
        registry.bindTags(tags);
        registry.freeze();
        ExpeditionsConfig.get().spawnMobs = false; // the fake world has no ServerLevel to spawn entities into
        bootstrapped = true;
    }

    private static boolean plans;

    /** Registers the loaders of all planned structures, once for all test classes. */
    static synchronized void registerPlans() {
        bootstrap();
        if (plans) {
            return;
        }
        io.github.tdexpeditions.world.wonder.WonderPlans.register();
        io.github.tdexpeditions.world.mega.ExpeditionMegaStructures.register();
        plans = true;
    }

    private static List<Holder<Block>> holders(Block... blocks) {
        return Arrays.stream(blocks).map(BuiltInRegistries.BLOCK::wrapAsHolder).toList();
    }

    static final class EntitiesUnsupported extends RuntimeException {
    }

    TestWorld(IntBinaryOperator terrain, int seaLevel) {
        this(terrain);
        this.seaLevel = seaLevel;
    }

    TestWorld(IntBinaryOperator terrain) {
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
            case "toString" -> "TestWorld";
            default -> {
                if (method.isDefault()) {
                    yield InvocationHandler.invokeDefault(proxy, method, args);
                }
                throw new UnsupportedOperationException("TestWorld does not implement " + method);
            }
        };
        this.level = (WorldGenLevel) Proxy.newProxyInstance(WorldGenLevel.class.getClassLoader(),
                new Class<?>[]{WorldGenLevel.class}, handler);
    }

    BlockState state(BlockPos pos) {
        BlockState written = writes.get(pos);
        if (written != null) {
            return written;
        }
        int ground = terrain.applyAsInt(pos.getX(), pos.getZ());
        if (pos.getY() < ground) {
            return Blocks.STONE.defaultBlockState();
        }
        return pos.getY() < seaLevel ? Blocks.WATER.defaultBlockState() : Blocks.AIR.defaultBlockState();
    }

    /** MOTION_BLOCKING_NO_LEAVES-style height: first air above the highest non-air block. */
    int height(int x, int z) {
        int top = Math.max(terrain.applyAsInt(x, z), seaLevel);
        for (int y = top + 160; y >= top - 64; y--) {
            if (!state(new BlockPos(x, y, z)).isAir()) {
                return y + 1;
            }
        }
        return top;
    }

    /** With -Dtd.dumpDir=..., writes "x y z block" lines so structures can be rendered for visual review. */
    void dump(String name) {
        String dir = System.getProperty("td.dumpDir");
        if (dir == null) {
            return;
        }
        try {
            Files.createDirectories(Path.of(dir));
            StringBuilder out = new StringBuilder();
            writes.forEach((pos, state) -> {
                if (!state.isAir()) {
                    out.append(pos.getX()).append(' ').append(pos.getY()).append(' ').append(pos.getZ()).append(' ')
                            .append(BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath()).append('\n');
                }
            });
            Files.writeString(Path.of(dir, name + ".txt"), out);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
