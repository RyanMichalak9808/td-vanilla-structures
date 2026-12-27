package io.github.tdmods.core.mc;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.levelgen.feature.Feature;

/** A worldgen feature without settings, written the 26.3 way. The Minecraft 26.2 build has its own copy of this package. */
public interface McFeature extends Feature {
    @Override
    MapCodec<? extends McFeature> codec();

    static void register(Identifier id, McFeature feature) {
        Registry.register(BuiltInRegistries.FEATURE_TYPE, id, feature.codec());
    }
}
