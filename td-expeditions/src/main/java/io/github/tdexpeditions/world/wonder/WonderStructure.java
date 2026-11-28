package io.github.tdexpeditions.world.wonder;

import com.mojang.serialization.MapCodec;
import io.github.tdexpeditions.Wonder;
import io.github.tdexpeditions.config.ExpeditionsConfig;
import io.github.tdmods.core.structure.PlannedStructure;
import io.github.tdmods.core.structure.StructurePlan;
import io.github.tdmods.core.structure.TerrainSampler;
import io.github.tdmods.core.unique.SpiralSearch;
import io.github.tdmods.core.unique.UniqueStructures;
import io.github.tdmods.core.world.TerrainDiffusionDetector;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.structure.StructureType;

import java.util.EnumMap;
import java.util.Map;
import java.util.Optional;

/**
 * One structure class for the four One-Per-World Wonders. The structure set's {@code td_core:unique} placement only
 * offers the single chunk {@link UniqueStructures} resolved for the wonder; planning then rebuilds the plan at that
 * exact site and records the start in the world's {@code UniqueWonderRegistry}.
 */
public final class WonderStructure extends PlannedStructure {
    private static final Map<Wonder, StructureType<WonderStructure>> TYPES = new EnumMap<>(Wonder.class);

    private final Wonder wonder;

    public WonderStructure(StructureSettings settings, Wonder wonder) {
        super(settings);
        this.wonder = wonder;
    }

    public static MapCodec<WonderStructure> codec(Wonder wonder) {
        return simpleCodec(settings -> new WonderStructure(settings, wonder));
    }

    static void bindType(Wonder wonder, StructureType<WonderStructure> type) {
        TYPES.put(wonder, type);
    }

    @Override
    protected Optional<StructurePlan> plan(GenerationContext context, TerrainSampler terrain) {
        ExpeditionsConfig config = ExpeditionsConfig.get();
        if (!config.isEnabled(wonder)) {
            return Optional.empty();
        }
        if (config.onlyInTerrainDiffusion && !TerrainDiffusionDetector.isTerrainDiffusion(context.chunkGenerator())) {
            return Optional.empty();
        }
        Optional<BlockPos> site = UniqueStructures.resolvedSite(context.randomState(), wonder.identifier());
        if (site.isEmpty() || !ChunkPos.containing(site.get()).equals(context.chunkPos())) {
            return Optional.empty();
        }
        long seed = SpiralSearch.salt(context.seed(), wonder.id());
        Optional<StructurePlan> plan = WonderPlans.planAt(wonder, terrain, site.get().getX(), site.get().getZ(), seed);
        if (plan.isPresent() && !UniqueStructures.markGenerated(context.randomState(), wonder.identifier(), site.get())) {
            return Optional.empty();
        }
        return plan;
    }

    @Override
    public StructureType<?> type() {
        return TYPES.get(wonder);
    }
}
