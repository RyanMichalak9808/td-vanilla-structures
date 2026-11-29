package io.github.tdmods.core.structure;

import io.github.tdmods.core.build.StructurePlacer3D;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BiFunction;

/** Registry of plan loaders, so one shared piece type can save and reload any mod's plans. */
public final class StructurePlans {
    private static final Logger LOGGER = LoggerFactory.getLogger("td_core");
    private static final Map<Identifier, BiFunction<StructurePlan.Header, CompoundTag, StructurePlan>> LOADERS =
            new ConcurrentHashMap<>();

    private StructurePlans() {
    }

    public static void register(Identifier type, BiFunction<StructurePlan.Header, CompoundTag, StructurePlan> loader) {
        if (LOADERS.putIfAbsent(type, loader) != null) {
            throw new IllegalStateException("Duplicate structure plan type " + type);
        }
    }

    public static CompoundTag save(StructurePlan plan) {
        CompoundTag tag = new CompoundTag();
        StructurePlan.Header header = plan.header();
        tag.putString("type", plan.type().toString());
        tag.putIntArray("origin", new int[]{header.origin().getX(), header.origin().getY(), header.origin().getZ()});
        tag.putInt("facing", header.facing().get2DDataValue());
        tag.putLong("seed", header.seed());
        CompoundTag data = new CompoundTag();
        plan.save(data);
        tag.put("data", data);
        return tag;
    }

    public static StructurePlan load(CompoundTag tag) {
        String type = tag.getStringOr("type", "");
        int[] o = tag.getIntArray("origin").orElse(new int[3]);
        StructurePlan.Header header = new StructurePlan.Header(new BlockPos(o[0], o[1], o[2]),
                Direction.from2DDataValue(tag.getIntOr("facing", 0)), tag.getLongOr("seed", 0L));
        BiFunction<StructurePlan.Header, CompoundTag, StructurePlan> loader = LOADERS.get(Identifier.tryParse(type));
        if (loader == null) {
            LOGGER.warn("Unknown structure plan type '{}' (was its mod removed?); the structure will not be built", type);
            return new Empty(header);
        }
        return loader.apply(header, tag.getCompound("data").orElseGet(CompoundTag::new));
    }

    /** Placeholder for plans whose mod is missing: builds nothing. */
    private record Empty(StructurePlan.Header header) implements StructurePlan {
        @Override
        public Identifier type() {
            return Identifier.fromNamespaceAndPath("td_core", "empty");
        }

        @Override
        public void save(CompoundTag data) {
        }

        @Override
        public void build(StructurePlacer3D placer) {
        }
    }
}
