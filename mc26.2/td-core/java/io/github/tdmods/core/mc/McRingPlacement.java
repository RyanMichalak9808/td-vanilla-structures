package io.github.tdmods.core.mc;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.HolderSet;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.levelgen.structure.placement.ConcentricRingsStructurePlacement;
import net.minecraft.world.level.levelgen.structure.placement.StructurePlacementType;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Minecraft 26.2: placements name a registered type instead of their codec. */
public abstract class McRingPlacement extends ConcentricRingsStructurePlacement {
    private static final Map<MapCodec<?>, StructurePlacementType<?>> TYPES = new ConcurrentHashMap<>();

    protected McRingPlacement() {
        super(0, 0, 0, HolderSet.empty());
    }

    protected abstract MapCodec<? extends McRingPlacement> ownCodec();

    @Override
    public final StructurePlacementType<?> type() {
        return TYPES.get(ownCodec());
    }

    public static <P extends McRingPlacement> void register(Identifier id, MapCodec<P> codec) {
        StructurePlacementType<P> type = () -> codec;
        TYPES.put(codec, type);
        Registry.register(BuiltInRegistries.STRUCTURE_PLACEMENT, id, type);
    }
}
