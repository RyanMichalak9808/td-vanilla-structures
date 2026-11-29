package io.github.tdmods.core.unique;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.tdmods.core.TdCore;
import net.minecraft.core.HolderSet;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.levelgen.structure.placement.ConcentricRingsStructurePlacement;
import net.minecraft.world.level.levelgen.structure.placement.StructurePlacementType;

import java.util.List;

/**
 * Structure placement {@code td_core:unique}: the structure starts in exactly one chunk per world, the one
 * {@link UniqueStructures} resolved for its id. Usage in a structure set:
 * <pre>{"type": "td_core:unique", "structure": "td_expeditions:isle_of_berk"}</pre>
 *
 * <p>It extends {@link ConcentricRingsStructurePlacement} (with a ring count of 0, so vanilla's ring generator does
 * nothing) because {@code /locate} and exploration maps look concentric-ring placements up by asking the structure
 * state for their ring positions; a mixin answers that question with the resolved chunk.
 */
public final class UniquePlacement extends ConcentricRingsStructurePlacement {
    public static final Identifier TYPE_ID = TdCore.id("unique");
    public static final MapCodec<UniquePlacement> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Identifier.CODEC.fieldOf("structure").forGetter(UniquePlacement::structureId)
    ).apply(i, UniquePlacement::new));

    private final Identifier structureId;

    public UniquePlacement(Identifier structureId) {
        super(0, 0, 0, HolderSet.empty());
        this.structureId = structureId;
    }

    public Identifier structureId() {
        return structureId;
    }

    /**
     * The resolved chunk, as a one-element list, or empty if this world has none or its search is still running.
     * Never waits: {@code /locate} runs on the server thread, and a long search must not stall the server.
     */
    public List<ChunkPos> positions(ChunkGeneratorStructureState state) {
        return UniqueStructures.siteIfReady(state.randomState(), structureId).map(ChunkPos::new).map(List::of)
                .orElse(List.of());
    }

    @Override
    protected boolean isPlacementChunk(ChunkGeneratorStructureState state, int chunkX, int chunkZ) {
        if (!UniqueStructures.couldBeAt(state.randomState(), structureId, chunkX, chunkZ)) {
            return false;
        }
        return UniqueStructures.resolvedChunk(state.randomState(), structureId)
                .map(c -> c.x == chunkX && c.z == chunkZ).orElse(false);
    }

    /** Registered in {@link io.github.tdmods.core.TdCore} under {@link #TYPE_ID}. */
    public static final StructurePlacementType<UniquePlacement> TYPE = () -> CODEC;

    @Override
    public StructurePlacementType<?> type() {
        return TYPE;
    }
}
