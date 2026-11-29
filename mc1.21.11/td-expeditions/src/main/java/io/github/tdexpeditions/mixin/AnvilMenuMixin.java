package io.github.tdexpeditions.mixin;

import io.github.tdexpeditions.enchant.AnvilLevels;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.ItemCombinerMenu;
import net.minecraft.world.inventory.ItemCombinerMenuSlotDefinition;
import net.minecraft.world.inventory.MenuType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Keeps above-maximum enchantment levels (Mending II, Unbreaking IV, ...) through the anvil; see {@link AnvilLevels}. */
@Mixin(AnvilMenu.class)
public abstract class AnvilMenuMixin extends ItemCombinerMenu {
    private AnvilMenuMixin(MenuType<?> type, int id, Inventory inventory, ContainerLevelAccess access,
                           ItemCombinerMenuSlotDefinition slots) {
        super(type, id, inventory, access, slots);
    }

    @Inject(method = "createResult", at = @At("RETURN"))
    private void td_expeditions$keepAboveMaxLevels(CallbackInfo ci) {
        AnvilLevels.fixAnvilResult(this.inputSlots.getItem(0), this.inputSlots.getItem(1), this.resultSlots.getItem(0));
    }
}
