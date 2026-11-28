package io.github.tdmods.core.mixin;

import io.github.tdmods.core.unique.UniquePlacement;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.levelgen.structure.placement.ConcentricRingsStructurePlacement;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

/** Answers ring-position queries ({@code /locate}, exploration maps) for one-per-world placements. */
@Mixin(ChunkGeneratorStructureState.class)
public abstract class ChunkGeneratorStructureStateMixin {
    @Inject(method = "getRingPositionsFor", at = @At("HEAD"), cancellable = true)
    private void td_core$uniquePositions(ConcentricRingsStructurePlacement placement, CallbackInfoReturnable<List<ChunkPos>> cir) {
        if (placement instanceof UniquePlacement unique) {
            cir.setReturnValue(unique.positions((ChunkGeneratorStructureState) (Object) this));
        }
    }
}
