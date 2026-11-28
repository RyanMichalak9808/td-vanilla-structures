package io.github.tdexpeditions.enchant;

import net.minecraft.core.Holder;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.enchantment.ItemEnchantments;

import java.util.Map;
import java.util.Optional;

/**
 * Mending II: repairs 4 durability per experience point instead of Mending I's 2 (the mod's
 * {@code data/minecraft/enchantment/mending.json} scales the repair factor with level; level I is unchanged).
 *
 * <p>Mending's maximum level stays 1, so enchanting tables, librarian trades and random loot can only ever give
 * Mending I: Mending II exists only in the One-Per-World Wonders' vaults. Vanilla anvils clamp every result to the
 * maximum level, which would turn a Mending II book back into Mending I; {@link #anvilLevel} restores the level an
 * input already had, without ever forging Mending II from two Mending I items.
 */
public final class MendingTwo {
    private MendingTwo() {
    }

    /**
     * The Mending level an anvil result should carry: vanilla's (clamped) result, raised to the highest Mending level
     * already present on either input. Two Mending I inputs therefore stay Mending I, and two Mending II inputs stay
     * Mending II (never III).
     */
    public static int anvilLevel(int vanillaResult, int leftLevel, int rightLevel) {
        if (vanillaResult <= 0) {
            return vanillaResult;
        }
        return Math.max(vanillaResult, Math.max(leftLevel, rightLevel));
    }

    /** The stack's Mending level (enchantments, or stored enchantments for a book), and its holder if present. */
    public static Optional<Map.Entry<Holder<Enchantment>, Integer>> mending(ItemStack stack) {
        ItemEnchantments enchantments = EnchantmentHelper.getEnchantmentsForCrafting(stack);
        for (var entry : enchantments.entrySet()) {
            if (entry.getKey().is(Enchantments.MENDING)) {
                return Optional.of(Map.entry(entry.getKey(), entry.getIntValue()));
            }
        }
        return Optional.empty();
    }

    /** Applies {@link #anvilLevel} to an anvil's result in place. */
    public static void fixAnvilResult(ItemStack left, ItemStack right, ItemStack result) {
        if (result.isEmpty()) {
            return;
        }
        mending(result).ifPresent(current -> {
            int leftLevel = mending(left).map(Map.Entry::getValue).orElse(0);
            int rightLevel = mending(right).map(Map.Entry::getValue).orElse(0);
            int level = anvilLevel(current.getValue(), leftLevel, rightLevel);
            if (level != current.getValue()) {
                EnchantmentHelper.updateEnchantments(result, mutable -> mutable.set(current.getKey(), level));
            }
        });
    }
}
