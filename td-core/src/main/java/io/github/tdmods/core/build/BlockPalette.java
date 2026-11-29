package io.github.tdmods.core.build;

import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;

/**
 * A weighted random set of block states, e.g. 50% stone bricks / 25% mossy / 15% cracked / 10% andesite, used to give
 * walls and foundations a weathered, hand-built look instead of a flat single-block surface.
 */
public final class BlockPalette {
    private final List<BlockState> states;
    private final int[] cumulativeWeights;
    private final int totalWeight;

    private BlockPalette(List<BlockState> states, int[] cumulativeWeights, int totalWeight) {
        this.states = states;
        this.cumulativeWeights = cumulativeWeights;
        this.totalWeight = totalWeight;
    }

    public static BlockPalette of(BlockState state) {
        return builder().add(state, 1).build();
    }

    public static BlockPalette of(Block block) {
        return of(block.defaultBlockState());
    }

    public static Builder builder() {
        return new Builder();
    }

    public BlockState pick(RandomSource random) {
        if (states.size() == 1) {
            return states.getFirst();
        }
        int roll = random.nextInt(totalWeight);
        for (int i = 0; i < cumulativeWeights.length; i++) {
            if (roll < cumulativeWeights[i]) {
                return states.get(i);
            }
        }
        return states.getLast();
    }

    /**
     * Deterministic pick from a hash (e.g. of a block position), so the same position always gets the same block no
     * matter in which order, or in how many chunk-sized passes, a structure is built.
     */
    public BlockState pick(long hash) {
        if (states.size() == 1) {
            return states.getFirst();
        }
        int roll = (int) Long.remainderUnsigned(hash, totalWeight);
        for (int i = 0; i < cumulativeWeights.length; i++) {
            if (roll < cumulativeWeights[i]) {
                return states.get(i);
            }
        }
        return states.getLast();
    }

    public static final class Builder {
        private final List<BlockState> states = new ArrayList<>();
        private final List<Integer> weights = new ArrayList<>();

        public Builder add(BlockState state, int weight) {
            if (weight <= 0) {
                throw new IllegalArgumentException("Palette weight must be positive: " + weight);
            }
            states.add(state);
            weights.add(weight);
            return this;
        }

        public Builder add(Block block, int weight) {
            return add(block.defaultBlockState(), weight);
        }

        public BlockPalette build() {
            if (states.isEmpty()) {
                throw new IllegalStateException("Palette must contain at least one block");
            }
            int[] cumulative = new int[weights.size()];
            int total = 0;
            for (int i = 0; i < weights.size(); i++) {
                total += weights.get(i);
                cumulative[i] = total;
            }
            return new BlockPalette(List.copyOf(states), cumulative, total);
        }
    }
}
