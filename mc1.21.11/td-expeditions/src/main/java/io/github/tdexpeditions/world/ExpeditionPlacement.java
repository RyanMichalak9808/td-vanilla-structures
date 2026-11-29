package io.github.tdexpeditions.world;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.tdexpeditions.Expedition;
import io.github.tdexpeditions.config.ExpeditionsConfig;
import io.github.tdmods.core.world.TerrainDiffusionDetector;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.LegacyRandomSource;
import net.minecraft.world.level.levelgen.WorldgenRandom;
import net.minecraft.world.level.levelgen.placement.PlacementContext;
import net.minecraft.world.level.levelgen.placement.PlacementModifier;
import net.minecraft.world.level.levelgen.placement.PlacementModifierType;

import java.util.function.Consumer;

/**
 * {@code td_expeditions:expedition_placement}: the first modifier of every expedition placed feature.
 *
 * <ol>
 *   <li><b>Terrain Diffusion gate</b>: emits nothing unless the chunk generator is a Terrain Diffusion generator
 *       (when {@code onlyInTerrainDiffusion} is on), so other worlds skip every later step.</li>
 *   <li><b>Config gate</b>: emits nothing if the structure is disabled.</li>
 *   <li><b>Spacing grid</b>: like vanilla {@code random_spread} structure sets, the world is divided into cells of
 *       {@code spacing x spacing} chunks and exactly one chunk per cell (chosen from the world seed, at least
 *       {@code separation} chunks from the next cell's pick) gets an attempt. "1 per 48x48 chunks" means spacing 48.</li>
 *   <li><b>Rarity</b>: that attempt is kept with probability {@code 1 / rarityMultiplier}.</li>
 * </ol>
 * The chosen chunk emits its centre; the feature then searches nearby for a site that meets its terrain rules.
 */
public final class ExpeditionPlacement extends PlacementModifier {
    private final String expedition;
    private final int spacing, separation, salt;

    public ExpeditionPlacement(String expedition, int spacing, int separation, int salt) {
        this.expedition = expedition;
        this.spacing = spacing;
        this.separation = separation;
        this.salt = salt;
    }

    public String expedition() {
        return expedition;
    }

    public int spacing() {
        return spacing;
    }

    public int separation() {
        return separation;
    }

    public int salt() {
        return salt;
    }

    public static final MapCodec<ExpeditionPlacement> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            Codec.STRING.fieldOf("expedition").forGetter(ExpeditionPlacement::expedition),
            Codec.intRange(2, 4096).fieldOf("spacing").forGetter(ExpeditionPlacement::spacing),
            Codec.intRange(0, 4095).fieldOf("separation").forGetter(ExpeditionPlacement::separation),
            Codec.INT.fieldOf("salt").forGetter(ExpeditionPlacement::salt)
    ).apply(instance, ExpeditionPlacement::new));

    public static final PlacementModifierType<ExpeditionPlacement> TYPE = () -> CODEC;

    @Override
    public java.util.stream.Stream<BlockPos> getPositions(PlacementContext context, RandomSource random, BlockPos pos) {
        java.util.stream.Stream.Builder<BlockPos> out = java.util.stream.Stream.builder();
        modify(context, pos, out);
        return out.build();
    }

    private void modify(PlacementContext context, BlockPos pos, Consumer<BlockPos> output) {
        Expedition type = Expedition.byId(expedition);
        ExpeditionsConfig config = ExpeditionsConfig.get();
        if (type == null || !config.isEnabled(type)) {
            return;
        }
        if (config.onlyInTerrainDiffusion && !TerrainDiffusionDetector.isTerrainDiffusion(context.generator())) {
            return;
        }

        double multiplier = config.spacingMultiplier(type);
        int cell = Math.max(2, (int) Math.round(spacing * multiplier));
        int gap = Math.min(cell - 1, (int) Math.round(separation * multiplier));

        int chunkX = SectionPos.blockToSectionCoord(pos.getX());
        int chunkZ = SectionPos.blockToSectionCoord(pos.getZ());
        int cellX = Math.floorDiv(chunkX, cell);
        int cellZ = Math.floorDiv(chunkZ, cell);

        WorldgenRandom cellRandom = new WorldgenRandom(new LegacyRandomSource(0L));
        cellRandom.setLargeFeatureWithSalt(context.getLevel().getSeed(), cellX, cellZ, salt);
        int pickX = cellX * cell + cellRandom.nextInt(cell - gap);
        int pickZ = cellZ * cell + cellRandom.nextInt(cell - gap);
        if (chunkX != pickX || chunkZ != pickZ) {
            return;
        }
        double rarity = config.rarityMultiplier(type);
        if (rarity > 1.0 && cellRandom.nextDouble() * rarity >= 1.0) {
            return;
        }
        output.accept(new BlockPos(SectionPos.sectionToBlockCoord(chunkX, 8), pos.getY(), SectionPos.sectionToBlockCoord(chunkZ, 8)));
    }

    @Override
    public PlacementModifierType<?> type() {
        return TYPE;
    }
}
