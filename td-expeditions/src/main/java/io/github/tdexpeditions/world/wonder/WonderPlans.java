package io.github.tdexpeditions.world.wonder;

import com.mojang.serialization.MapCodec;
import io.github.tdexpeditions.Wonder;
import io.github.tdexpeditions.config.ExpeditionsConfig;
import io.github.tdmods.core.structure.StructurePlan;
import io.github.tdmods.core.structure.StructurePlans;
import io.github.tdmods.core.structure.TerrainSampler;
import io.github.tdmods.core.unique.AreaSearch;
import io.github.tdmods.core.unique.SpiralSearch;
import io.github.tdmods.core.unique.UniqueStructures;
import io.github.tdmods.core.world.TdAltitude;
import io.github.tdexpeditions.world.TtdStructures;
import io.github.tdmods.core.world.TerrainDiffusionDetector;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.levelgen.structure.StructureType;

import java.util.List;
import java.util.Optional;

/** Registers the wonders and dispatches planning; also the site rules the one-per-world search uses. */
public final class WonderPlans {
    private WonderPlans() {
    }

    /**
     * Plans {@code wonder} at candidate column {@code (x, z)}. Whether a site is accepted never depends on
     * {@code seed} (only decoration does), so the site search and the later structure start always agree.
     */
    public static Optional<StructurePlan> planAt(Wonder wonder, TerrainSampler terrain, int x, int z, long seed) {
        return switch (wonder) {
            case ISLE_OF_BERK -> BerkPlan.plan(terrain, x, z, seed).map(p -> p);
            case ATLAS_MONOLITH -> AtlasPlan.plan(terrain, x, z, seed).map(p -> p);
            case GRAND_MOUNTAIN_ARCHIVE -> ArchivePlan.plan(terrain, x, z, seed).map(p -> p);
            case DWARVEN_KINGDOM -> DwarvenPlan.plan(terrain, x, z, seed).map(p -> p);
        };
    }

    /**
     * The site rule for the spiral search: the origin of the plan that fits at or near the candidate column (a cliff
     * wonder may settle on a cliff a few dozen blocks away). Planning again at that origin gives the same plan, which
     * is how the structure start later rebuilds it.
     */
    public static Optional<BlockPos> siteRule(Wonder wonder, TerrainSampler terrain, int x, int z) {
        return planAt(wonder, terrain, x, z, 0L).map(StructurePlan::origin);
    }

    /**
     * Coarse pre-test for the spiral search in Terrain Diffusion worlds: can the candidate's broad terrain (its
     * elevation, or open sea) possibly hold the wonder? The coarse map is smooth, so the elevation bands are wider than
     * the exact rules on purpose; anything that passes is then planned on the exact terrain.
     */
    public static boolean screen(Wonder wonder, TerrainSampler coarse, int x, int z) {
        TdAltitude a = coarse.altitude();
        int y = coarse.surfaceY(x, z);
        return switch (wonder) {
            case ISLE_OF_BERK -> coarse.isLiquid(x, z) && y - coarse.floorY(x, z) >= BerkPlan.MIN_DEPTH / 2;
            case ATLAS_MONOLITH -> y >= a.y(AtlasPlan.MIN_Y) - 8 && y <= a.y(AtlasPlan.MAX_Y) + a.span(40);
            case GRAND_MOUNTAIN_ARCHIVE -> y >= a.y(ArchivePlan.MIN_Y) - a.span(40) && y <= a.y(ArchivePlan.MAX_Y) + a.span(250);
            case DWARVEN_KINGDOM -> y >= a.y(DwarvenPlan.MIN_Y) - a.span(40) && y <= a.y(DwarvenPlan.MAX_Y) + a.span(250);
        };
    }

    /**
     * The two wonders carved into cliffs are searched column by column: spots that fit are too rare and too narrow for
     * samples 200 blocks apart. The other two fit almost anywhere in their kind of terrain.
     */
    static Optional<AreaSearch.AreaRule> areaRule(Wonder wonder) {
        if (wonder != Wonder.GRAND_MOUNTAIN_ARCHIVE && wonder != Wonder.DWARVEN_KINGDOM) {
            return Optional.empty();
        }
        return Optional.of(new AreaSearch.AreaRule() {
            @Override
            public int version() {
                return wonder == Wonder.DWARVEN_KINGDOM ? 2 : 1; // 2: any steep mountainside, not only sheer cliffs
            }

            @Override
            public boolean screen(TerrainSampler coarse, int minX, int minZ) {
                int mid = AreaSearch.SIZE / 2, end = AreaSearch.SIZE - 1;
                return WonderPlans.screen(wonder, coarse, minX + mid, minZ + mid)
                        || WonderPlans.screen(wonder, coarse, minX, minZ) || WonderPlans.screen(wonder, coarse, minX + end, minZ)
                        || WonderPlans.screen(wonder, coarse, minX, minZ + end) || WonderPlans.screen(wonder, coarse, minX + end, minZ + end);
            }

            @Override
            public List<int[]> candidates(TerrainSampler surface, int minX, int minZ) {
                return wonder == Wonder.DWARVEN_KINGDOM ? DwarvenPlan.scan(surface, minX, minZ) : ArchivePlan.scan(surface, minX, minZ);
            }
        });
    }

    public static void register() {
        for (Wonder wonder : Wonder.values()) {
            MapCodec<WonderStructure> codec = WonderStructure.codec(wonder);
            StructureType<WonderStructure> type = Registry.register(BuiltInRegistries.STRUCTURE_TYPE,
                    wonder.identifier(), () -> codec);
            WonderStructure.bindType(wonder, type);
            UniqueStructures.register(new UniqueStructures.Definition(wonder.identifier(),
                    level -> {
                        ExpeditionsConfig config = ExpeditionsConfig.get();
                        return config.isEnabled(wonder) && (!config.onlyInTerrainDiffusion
                                || TerrainDiffusionDetector.isTerrainDiffusion(level.getChunkSource().getGenerator()));
                    },
                    () -> ExpeditionsConfig.get().minWonderDistance(),
                    new SpiralSearch.SiteRule() {
                        @Override
                        public Optional<BlockPos> test(TerrainSampler terrain, int x, int z) {
                            return siteRule(wonder, terrain, x, z);
                        }

                        @Override
                        public boolean screen(TerrainSampler coarse, int x, int z) {
                            return WonderPlans.screen(wonder, coarse, x, z);
                        }
                    },
                    TtdStructures.KEEP_CLEAR_OF, areaRule(wonder)));
        }
        StructurePlans.register(BerkPlan.TYPE, BerkPlan::load);
        StructurePlans.register(AtlasPlan.TYPE, AtlasPlan::load);
        StructurePlans.register(ArchivePlan.TYPE, ArchivePlan::load);
        StructurePlans.register(DwarvenPlan.TYPE, DwarvenPlan::load);
        WonderGuardians.register();
    }
}
