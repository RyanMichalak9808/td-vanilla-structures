package io.github.tdmods.core.mc;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.HolderSet;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.levelgen.structure.placement.ConcentricRingsStructurePlacement;

/** A ring placement without rings, for a custom type. The Minecraft 26.2 build has its own copy of this package. */
public abstract class McRingPlacement extends ConcentricRingsStructurePlacement {
    protected McRingPlacement() {
        super(0, 0, 0, HolderSet.empty());
    }

    protected abstract MapCodec<? extends McRingPlacement> ownCodec();

    @Override
    @SuppressWarnings({"unchecked", "rawtypes"})
    public final MapCodec<ConcentricRingsStructurePlacement> codec() {
        return (MapCodec) ownCodec();
    }

    public static void register(Identifier id, MapCodec<? extends McRingPlacement> codec) {
        Registry.register(BuiltInRegistries.STRUCTURE_PLACEMENT, id, codec);
    }
}
