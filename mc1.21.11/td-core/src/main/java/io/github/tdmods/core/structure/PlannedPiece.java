package io.github.tdmods.core.structure;

import io.github.tdmods.core.TdCore;
import io.github.tdmods.core.build.StructurePlacer3D;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;

/**
 * The single structure piece behind every planned structure. Its bounding box is measured by running the plan in
 * measuring mode, and {@link #postProcess} rebuilds the plan clipped to whichever chunk is generating.
 */
public final class PlannedPiece extends StructurePiece {
    public static final Identifier ID = TdCore.id("planned");
    public static final StructurePieceType.ContextlessType TYPE = PlannedPiece::new;

    private final StructurePlan plan;

    public PlannedPiece(StructurePlan plan, BoundingBox bounds) {
        super(TYPE, 0, bounds);
        this.plan = plan;
    }

    public PlannedPiece(CompoundTag tag) {
        super(TYPE, tag);
        this.plan = StructurePlans.load(tag.getCompound("plan").orElseGet(CompoundTag::new));
    }

    public StructurePlan plan() {
        return plan;
    }

    /** The exact box the plan writes to (including foundations and entities' blocks). */
    public static BoundingBox measure(StructurePlan plan) {
        StructurePlacer3D measurer = StructurePlacer3D.measuring(plan.origin(), plan.facing(), plan.header().seed());
        plan.build(measurer);
        return measurer.measuredBounds().orElseGet(() -> new BoundingBox(plan.origin()));
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
        tag.put("plan", StructurePlans.save(plan));
    }

    @Override
    public void postProcess(WorldGenLevel level, StructureManager structureManager, ChunkGenerator generator,
                            RandomSource random, BoundingBox chunkBox, ChunkPos chunkPos, BlockPos pivot) {
        plan.build(StructurePlacer3D.clipped(level, plan.origin(), plan.facing(), plan.header().seed(), chunkBox));
    }
}
