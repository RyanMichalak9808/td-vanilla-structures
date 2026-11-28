package io.github.tdexpeditions.enchant;

import it.unimi.dsi.fastutil.objects.Object2IntMap;
import net.minecraft.core.Holder;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.ItemEnchantments;

import java.util.HashMap;
import java.util.Map;

/**
 * Keeps above-maximum enchantment levels through the anvil.
 *
 * <p>The One-Per-World Wonders' rewards carry levels above vanilla's maximum: Mending II, Feather Falling V,
 * Unbreaking IV, Efficiency VI, Fortune IV, Impaling V. Vanilla anvils clamp every result to the maximum level, which
 * would quietly downgrade them. Here each enchantment on the result is raised back to the highest level it already
 * had on either input, so:
 * <ul>
 *   <li>applying a Mending II book, or repairing an Unbreaking IV tool, keeps the level;</li>
 *   <li>an anvil never <em>creates</em> an above-maximum level: two Unbreaking III items still give III, and two
 *       Unbreaking IV items give IV, never V.</li>
 * </ul>
 * Mending II itself repairs twice as much as Mending I: the mod's {@code data/minecraft/enchantment/mending.json}
 * scales Mending's repair factor with level while keeping its maximum level at 1, so only the wonders give it.
 */
public final class AnvilLevels {
    private AnvilLevels() {
    }

    /** The level a result should carry: vanilla's (clamped) result, raised to the highest level on either input. */
    public static int anvilLevel(int vanillaResult, int leftLevel, int rightLevel) {
        if (vanillaResult <= 0) {
            return vanillaResult;
        }
        return Math.max(vanillaResult, Math.max(leftLevel, rightLevel));
    }

    private static Map<Holder<Enchantment>, Integer> levels(ItemStack stack) {
        Map<Holder<Enchantment>, Integer> out = new HashMap<>();
        if (!stack.isEmpty()) {
            for (Object2IntMap.Entry<Holder<Enchantment>> e : EnchantmentHelper.getEnchantmentsForCrafting(stack).entrySet()) {
                out.put(e.getKey(), e.getIntValue());
            }
        }
        return out;
    }

    /** Applies {@link #anvilLevel} to every enchantment of an anvil's result, in place. */
    public static void fixAnvilResult(ItemStack left, ItemStack right, ItemStack result) {
        if (result.isEmpty()) {
            return;
        }
        Map<Holder<Enchantment>, Integer> leftLevels = levels(left), rightLevels = levels(right);
        if (leftLevels.isEmpty() && rightLevels.isEmpty()) {
            return;
        }
        ItemEnchantments current = EnchantmentHelper.getEnchantmentsForCrafting(result);
        Map<Holder<Enchantment>, Integer> raised = new HashMap<>();
        for (Object2IntMap.Entry<Holder<Enchantment>> e : current.entrySet()) {
            int level = anvilLevel(e.getIntValue(), leftLevels.getOrDefault(e.getKey(), 0), rightLevels.getOrDefault(e.getKey(), 0));
            if (level != e.getIntValue()) {
                raised.put(e.getKey(), level);
            }
        }
        if (!raised.isEmpty()) {
            EnchantmentHelper.updateEnchantments(result, mutable -> raised.forEach(mutable::set));
        }
    }
}
