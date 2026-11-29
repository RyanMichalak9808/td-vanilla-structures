package io.github.tdmods.core.build;

import net.minecraft.world.level.block.Blocks;

/** Weighted palettes shared by every TD structure, so the whole mod family has one consistent weathered look. */
public final class Palettes {
    /** Weathered stone bricks: 50% stone bricks, 25% mossy, 15% cracked, 10% andesite. */
    public static final BlockPalette WEATHERED_STONE_BRICKS = BlockPalette.builder()
            .add(Blocks.STONE_BRICKS, 50)
            .add(Blocks.MOSSY_STONE_BRICKS, 25)
            .add(Blocks.CRACKED_STONE_BRICKS, 15)
            .add(Blocks.ANDESITE, 10)
            .build();

    /** Mostly-mossy stone for old, overgrown masonry. */
    public static final BlockPalette MOSSY_STONE = BlockPalette.builder()
            .add(Blocks.MOSSY_STONE_BRICKS, 45)
            .add(Blocks.MOSSY_COBBLESTONE, 30)
            .add(Blocks.STONE_BRICKS, 15)
            .add(Blocks.CRACKED_STONE_BRICKS, 10)
            .build();

    /** Ruin rubble: mossy cobblestone and cobblestone. */
    public static final BlockPalette RUBBLE = BlockPalette.builder()
            .add(Blocks.MOSSY_COBBLESTONE, 50)
            .add(Blocks.COBBLESTONE, 35)
            .add(Blocks.MOSSY_COBBLESTONE_SLAB, 15)
            .build();

    /** Rough foundation skirt fill: cobblestone, stone and andesite. */
    public static final BlockPalette FOUNDATION = BlockPalette.builder()
            .add(Blocks.COBBLESTONE, 45)
            .add(Blocks.STONE, 25)
            .add(Blocks.ANDESITE, 15)
            .add(Blocks.MOSSY_COBBLESTONE, 15)
            .build();

    /** Boulders for cairns: andesite, cobblestone, mossy cobblestone, tuff. */
    public static final BlockPalette BOULDERS = BlockPalette.builder()
            .add(Blocks.ANDESITE, 35)
            .add(Blocks.COBBLESTONE, 25)
            .add(Blocks.MOSSY_COBBLESTONE, 25)
            .add(Blocks.TUFF, 15)
            .build();

    private Palettes() {
    }
}
