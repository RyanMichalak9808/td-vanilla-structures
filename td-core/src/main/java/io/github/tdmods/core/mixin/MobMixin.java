package io.github.tdmods.core.mixin;

import io.github.tdmods.core.guardian.GuardianBossController;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.npc.villager.AbstractVillager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Guardians and their goons leave a wonder's villagers alone: they guard the place these live in. */
@Mixin(Mob.class)
public abstract class MobMixin {
    @Inject(method = "canAttack", at = @At("HEAD"), cancellable = true)
    private void td_core$spareVillagers(LivingEntity target, CallbackInfoReturnable<Boolean> cir) {
        if (target instanceof AbstractVillager && GuardianBossController.isGuardianOrGoon((Mob) (Object) this)) {
            cir.setReturnValue(false);
        }
    }
}
