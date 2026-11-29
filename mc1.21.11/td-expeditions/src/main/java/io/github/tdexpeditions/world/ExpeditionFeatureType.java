package io.github.tdexpeditions.world;

import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * 1.21.11 adapter: features are classes with a configuration type here, so each expedition structure is registered as
 * this {@code Feature<NoneFeatureConfiguration>} wrapping it. Its data file is a {@code configured_feature} with an
 * empty config.
 */
public final class ExpeditionFeatureType extends Feature<NoneFeatureConfiguration> {
    private final ExpeditionFeature feature;

    public ExpeditionFeatureType(ExpeditionFeature feature) {
        super(NoneFeatureConfiguration.CODEC);
        this.feature = feature;
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        return feature.place(context.level(), context.chunkGenerator(), context.random(), context.origin());
    }
}
