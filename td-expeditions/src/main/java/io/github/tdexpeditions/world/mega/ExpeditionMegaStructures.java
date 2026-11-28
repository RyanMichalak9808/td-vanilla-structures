package io.github.tdexpeditions.world.mega;

import com.mojang.serialization.MapCodec;
import io.github.tdexpeditions.Megastructure;
import io.github.tdmods.core.structure.StructurePlans;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.levelgen.structure.StructureType;

/**
 * Registers the four megastructure types and their plan loaders. Placement (spacing, salt, biomes) is data-driven:
 * {@code data/td_expeditions/worldgen/structure/*.json} and {@code worldgen/structure_set/*.json}.
 */
public final class ExpeditionMegaStructures {
    private ExpeditionMegaStructures() {
    }

    public static void register() {
        for (Megastructure kind : Megastructure.values()) {
            MapCodec<ExpeditionMegaStructure> codec = ExpeditionMegaStructure.codec(kind);
            StructureType<ExpeditionMegaStructure> type = Registry.register(BuiltInRegistries.STRUCTURE_TYPE,
                    kind.identifier(), () -> codec);
            ExpeditionMegaStructure.bindType(kind, type);
        }
        StructurePlans.register(GreatHallPlan.TYPE, GreatHallPlan::load);
        StructurePlans.register(TitansStairwayPlan.TYPE, TitansStairwayPlan::load);
        StructurePlans.register(ValleyAqueductPlan.TYPE, ValleyAqueductPlan::load);
        StructurePlans.register(CalderaColosseumPlan.TYPE, CalderaColosseumPlan::load);
    }
}
