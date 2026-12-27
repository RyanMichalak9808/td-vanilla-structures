package io.github.tdmods.core.mc;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.placement.PlacementContext;
import net.minecraft.world.level.levelgen.placement.PlacementModifier;

import java.util.function.Consumer;

/** A placement modifier, written the 26.3 way. The Minecraft 26.2 build has its own copy of this package. */
public abstract class McPlacementModifier implements PlacementModifier {
    @Override
    public abstract void modify(PlacementContext context, RandomSource random, BlockPos pos, Consumer<BlockPos> output);

    @Override
    public abstract MapCodec<? extends McPlacementModifier> codec();

    public static void register(Identifier id, MapCodec<? extends McPlacementModifier> codec) {
        Registry.register(BuiltInRegistries.PLACEMENT_MODIFIER_TYPE, id, codec);
    }
}
