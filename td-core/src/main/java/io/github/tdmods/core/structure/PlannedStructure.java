package io.github.tdmods.core.structure;

import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;

import java.util.Optional;

/**
 * Base class for large structures built from a {@link StructurePlan}: plan once from terrain noise, then build chunk
 * by chunk. Rejects plans that would reach beyond the 8-chunk radius around the start chunk, where Minecraft no longer
 * records structure references (parts there would silently never generate).
 */
public abstract class PlannedStructure extends Structure {
    /** Minecraft only links structure starts to chunks within this many chunks of the start chunk. */
    public static final int REFERENCE_RANGE_CHUNKS = 8;

    protected PlannedStructure(StructureSettings settings) {
        super(settings);
    }

    /** Plans the structure for the start chunk, or returns empty if the terrain does not suit it. */
    protected abstract Optional<StructurePlan> plan(GenerationContext context, TerrainSampler terrain);

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
        return plan(context, TerrainSampler.of(context)).flatMap(plan -> {
            BoundingBox bounds = PlannedPiece.measure(plan);
            if (!withinReferenceRange(bounds, context.chunkPos())) {
                return Optional.empty();
            }
            return Optional.of(new GenerationStub(plan.origin(), builder -> builder.addPiece(new PlannedPiece(plan, bounds))));
        });
    }

    public static boolean withinReferenceRange(BoundingBox bounds, ChunkPos start) {
        int r = REFERENCE_RANGE_CHUNKS;
        return (bounds.minX() >> 4) >= start.x() - r && (bounds.maxX() >> 4) <= start.x() + r
                && (bounds.minZ() >> 4) >= start.z() - r && (bounds.maxZ() >> 4) <= start.z() + r;
    }
}
