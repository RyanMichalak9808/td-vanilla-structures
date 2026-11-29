package io.github.tdmods.core.structure;

import io.github.tdmods.core.build.StructurePlacer3D;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;

/**
 * Everything needed to build a large structure, decided once at structure-start time and saved with the world.
 *
 * <p>{@link #build} is called once per chunk the structure overlaps, with a placer clipped to that chunk, and once in
 * measuring mode to compute the bounding box. It must therefore be <b>deterministic</b>: all variation lives in the
 * plan's data (or comes from {@link StructurePlacer3D}'s position-seeded palettes and decay), and it must only read
 * blocks in the column it is writing.
 */
public interface StructurePlan {
    /** Id under which this plan's loader is registered in {@link StructurePlans}. */
    Identifier type();

    Header header();

    /** Writes plan-specific data (the header is saved separately). */
    void save(CompoundTag data);

    void build(StructurePlacer3D placer);

    default BlockPos origin() {
        return header().origin();
    }

    default Direction facing() {
        return header().facing();
    }

    /** Origin, facing and seed shared by every plan. */
    record Header(BlockPos origin, Direction facing, long seed) {
    }
}
