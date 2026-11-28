package io.github.tdexpeditions.world.mega;

import io.github.tdmods.core.build.BlockPalette;
import io.github.tdmods.core.build.StructurePlacer3D;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/** Small decorative pieces and palettes shared by the megastructures. */
final class Decor {
    /** Natural rock for cave-proof shells: stone, andesite, tuff, deepslate. */
    static final BlockPalette SHELL_ROCK = BlockPalette.builder()
            .add(Blocks.STONE, 40)
            .add(Blocks.ANDESITE, 25)
            .add(Blocks.TUFF, 20)
            .add(Blocks.DEEPSLATE, 15)
            .build();
    static final BlockPalette DEEPSLATE_MASONRY = BlockPalette.builder()
            .add(Blocks.DEEPSLATE_BRICKS, 40)
            .add(Blocks.POLISHED_DEEPSLATE, 25)
            .add(Blocks.COBBLED_DEEPSLATE, 20)
            .add(Blocks.CRACKED_DEEPSLATE_BRICKS, 15)
            .build();
    static final BlockPalette SPRUCE_STILTS = BlockPalette.of(Blocks.SPRUCE_LOG);

    private Decor() {
    }

    /** A spear rack: a fence post with a copper "spearhead" (lightning rod) on top. */
    static void weaponRack(StructurePlacer3D p, int x, int y, int z) {
        p.place(x, y, z, Blocks.DARK_OAK_FENCE);
        p.place(x, y + 1, z, Blocks.LIGHTNING_ROD.weathering().unaffected().defaultBlockState()
                .setValue(BlockStateProperties.FACING, Direction.UP));
    }

    /** A brazier: a lit (soul) campfire. */
    static BlockState brazier(boolean soul) {
        return (soul ? Blocks.SOUL_CAMPFIRE : Blocks.CAMPFIRE).defaultBlockState().setValue(CampfireBlock.LIT, true);
    }

    static BlockState hangingLantern() {
        return Blocks.LANTERN.defaultBlockState().setValue(BlockStateProperties.HANGING, true);
    }
}
