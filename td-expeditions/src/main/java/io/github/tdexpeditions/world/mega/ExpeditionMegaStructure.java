package io.github.tdexpeditions.world.mega;

import com.mojang.serialization.MapCodec;
import io.github.tdexpeditions.Megastructure;
import io.github.tdexpeditions.config.ExpeditionsConfig;
import io.github.tdexpeditions.world.TtdStructures;
import io.github.tdmods.core.structure.NearbyStructureSets;
import io.github.tdmods.core.structure.PlannedStructure;
import io.github.tdmods.core.structure.StructurePlan;
import io.github.tdmods.core.structure.TerrainSampler;
import io.github.tdmods.core.world.TerrainDiffusionDetector;
import net.minecraft.world.level.levelgen.structure.StructureType;

import java.util.EnumMap;
import java.util.Map;
import java.util.Optional;

/**
 * One structure class for all four megastructures. Planning runs only when the structure is enabled, the world is a
 * Terrain Diffusion world (unless {@code onlyInTerrainDiffusion} is off) and the rarity roll passes, so other worlds
 * never even sample terrain for them.
 */
public final class ExpeditionMegaStructure extends PlannedStructure {
    private static final Map<Megastructure, StructureType<ExpeditionMegaStructure>> TYPES = new EnumMap<>(Megastructure.class);

    private final Megastructure kind;

    public ExpeditionMegaStructure(StructureSettings settings, Megastructure kind) {
        super(settings);
        this.kind = kind;
    }

    public static MapCodec<ExpeditionMegaStructure> codec(Megastructure kind) {
        return simpleCodec(settings -> new ExpeditionMegaStructure(settings, kind));
    }

    /** Called once per kind during registration. */
    public static void bindType(Megastructure kind, StructureType<ExpeditionMegaStructure> type) {
        TYPES.put(kind, type);
    }

    public Megastructure kind() {
        return kind;
    }

    @Override
    protected Optional<StructurePlan> plan(GenerationContext context, TerrainSampler terrain) {
        ExpeditionsConfig config = ExpeditionsConfig.get();
        if (!config.isEnabled(kind)) {
            return Optional.empty();
        }
        if (config.onlyInTerrainDiffusion && !TerrainDiffusionDetector.isTerrainDiffusion(context.chunkGenerator())) {
            return Optional.empty();
        }
        double rarity = config.rarityMultiplier(kind);
        if (rarity > 1.0 && context.random().nextDouble() * rarity >= 1.0) {
            return Optional.empty();
        }
        int centerX = (context.chunkPos().x() << 4) + 8;
        int centerZ = (context.chunkPos().z() << 4) + 8;
        if (NearbyStructureSets.nearPotentialStart(context.registryAccess(), context.seed(), TtdStructures.KEEP_CLEAR_OF,
                centerX, centerZ, TtdStructures.KEEP_CLEAR_CHUNKS)) {
            return Optional.empty(); // one of Turbocharged Terrain Diffusion's own mega-structures may stand here
        }
        long seed = context.random().nextLong();
        return planFor(kind, terrain, centerX, centerZ, seed);
    }

    /** Pure planning entry point (also used by the tests with a synthetic terrain). */
    public static Optional<StructurePlan> planFor(Megastructure kind, TerrainSampler terrain, int centerX, int centerZ, long seed) {
        return switch (kind) {
            case GREAT_HALL -> GreatHallPlan.plan(terrain, centerX, centerZ, seed).map(p -> p);
            case TITANS_STAIRWAY -> TitansStairwayPlan.plan(terrain, centerX, centerZ, seed).map(p -> p);
            case VALLEY_AQUEDUCT -> ValleyAqueductPlan.plan(terrain, centerX, centerZ, seed).map(p -> p);
            case CALDERA_COLOSSEUM -> CalderaColosseumPlan.plan(terrain, centerX, centerZ, seed).map(p -> p);
        };
    }

    @Override
    public StructureType<?> type() {
        return TYPES.get(kind);
    }
}
