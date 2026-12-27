package io.github.tdmods.core.mc;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.placement.PlacementContext;
import net.minecraft.world.level.levelgen.placement.PlacementModifier;
import net.minecraft.world.level.levelgen.placement.PlacementModifierType;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;
import java.util.stream.Stream;

/** Minecraft 26.2: modifiers return a stream and name a registered type instead of their codec. */
public abstract class McPlacementModifier extends PlacementModifier {
    private static final Map<MapCodec<?>, PlacementModifierType<?>> TYPES = new ConcurrentHashMap<>();

    public abstract void modify(PlacementContext context, RandomSource random, BlockPos pos, Consumer<BlockPos> output);

    public abstract MapCodec<? extends McPlacementModifier> codec();

    @Override
    public final Stream<BlockPos> getPositions(PlacementContext context, RandomSource random, BlockPos origin) {
        Stream.Builder<BlockPos> positions = Stream.builder();
        modify(context, random, origin, positions);
        return positions.build();
    }

    @Override
    public final PlacementModifierType<?> type() {
        return TYPES.get(codec());
    }

    public static <P extends McPlacementModifier> void register(Identifier id, MapCodec<P> codec) {
        PlacementModifierType<P> type = () -> codec;
        TYPES.put(codec, type);
        Registry.register(BuiltInRegistries.PLACEMENT_MODIFIER_TYPE, id, type);
    }
}
