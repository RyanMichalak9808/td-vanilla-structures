package io.github.tdmods.core.mc;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/** Minecraft 26.2: features are classes with a configuration, so each one is registered behind a small adapter. */
public interface McFeature {
    MapCodec<? extends McFeature> codec();

    boolean place(WorldGenLevel level, ChunkGenerator generator, RandomSource random, BlockPos origin);

    static void register(Identifier id, McFeature feature) {
        Registry.register(BuiltInRegistries.FEATURE, id, new Feature<NoneFeatureConfiguration>(NoneFeatureConfiguration.CODEC) {
            @Override
            public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
                return feature.place(context.level(), context.chunkGenerator(), context.random(), context.origin());
            }
        });
    }
}
