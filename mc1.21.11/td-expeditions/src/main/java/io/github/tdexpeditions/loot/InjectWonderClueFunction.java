package io.github.tdexpeditions.loot;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.tdexpeditions.TdExpeditions;
import io.github.tdexpeditions.Wonder;
import io.github.tdexpeditions.config.ExpeditionsConfig;
import io.github.tdmods.core.unique.UniqueStructures;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.functions.LootItemConditionalFunction;
import net.minecraft.world.level.storage.loot.functions.LootItemFunctionType;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Loot function {@code td_expeditions:inject_wonder_clue}. Rolls the configured clue chance for its {@code source}
 * and, if it passes, turns the stack into a clue book for a random enabled wonder whose site this world has resolved,
 * with a random fragment from {@code fragments}. Otherwise the stack becomes empty (no item).
 * <pre>{"function": "td_expeditions:inject_wonder_clue", "source": "feature", "fragments": [1, 2]}</pre>
 */
public final class InjectWonderClueFunction extends LootItemConditionalFunction {
    public enum Source implements StringRepresentable {
        FEATURE("feature"), MEGASTRUCTURE("megastructure");

        public static final Codec<Source> CODEC = StringRepresentable.fromEnum(Source::values);
        private final String name;

        Source(String name) {
            this.name = name;
        }

        @Override
        public String getSerializedName() {
            return name;
        }
    }

    public static final MapCodec<InjectWonderClueFunction> CODEC = RecordCodecBuilder.mapCodec(i -> commonFields(i).and(i.group(
            Source.CODEC.fieldOf("source").forGetter(f -> f.source),
            Codec.intRange(1, 4).listOf(1, 4).fieldOf("fragments").forGetter(f -> f.fragments)
    )).apply(i, InjectWonderClueFunction::new));

    private final Source source;
    private final List<Integer> fragments;

    private InjectWonderClueFunction(List<LootItemCondition> condition, Source source, List<Integer> fragments) {
        super(condition);
        this.source = source;
        this.fragments = List.copyOf(fragments);
    }

    public static final LootItemFunctionType<InjectWonderClueFunction> TYPE = new LootItemFunctionType<>(CODEC);

    @Override
    public LootItemFunctionType<InjectWonderClueFunction> getType() {
        return TYPE;
    }

    @Override
    protected ItemStack run(ItemStack stack, LootContext context) {
        ExpeditionsConfig config = ExpeditionsConfig.get();
        RandomSource random = context.getRandom();
        double chance = source == Source.FEATURE ? config.clueChanceFeature() : config.clueChanceMegastructure();
        if (random.nextDouble() >= chance) {
            return ItemStack.EMPTY;
        }
        ServerLevel overworld = context.getLevel().getServer().overworld();
        List<Wonder> candidates = new ArrayList<>();
        List<BlockPos> sites = new ArrayList<>();
        for (Wonder wonder : Wonder.values()) {
            if (!config.isEnabled(wonder)) {
                continue;
            }
            UniqueStructures.siteIfReady(overworld.getChunkSource().randomState(), wonder.identifier()).ifPresent(site -> {
                candidates.add(wonder);
                sites.add(site);
            });
        }
        if (candidates.isEmpty()) {
            return ItemStack.EMPTY;
        }
        int pick = choose(candidates.size(), random);
        int fragment = fragments.get(choose(fragments.size(), random));
        return WonderClueGenerator.book(WonderClueGenerator.clue(candidates.get(pick), fragment, sites.get(pick), overworld.getSeed()));
    }

    /** Uniform pick among {@code n} options: every enabled wonder is equally likely on every roll. */
    public static int choose(int n, RandomSource random) {
        return random.nextInt(n);
    }

    public static void register() {
        net.minecraft.core.Registry.register(net.minecraft.core.registries.BuiltInRegistries.LOOT_FUNCTION_TYPE,
                TdExpeditions.id("inject_wonder_clue"), TYPE);
    }
}
