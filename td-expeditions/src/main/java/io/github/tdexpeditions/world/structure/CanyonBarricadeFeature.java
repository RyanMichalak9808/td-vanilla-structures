package io.github.tdexpeditions.world.structure;

import com.mojang.serialization.MapCodec;
import io.github.tdexpeditions.Expedition;
import io.github.tdexpeditions.config.ExpeditionsConfig;
import io.github.tdexpeditions.world.ExpeditionFeature;
import io.github.tdmods.core.build.BlockPalette;
import io.github.tdmods.core.build.Palettes;
import io.github.tdmods.core.build.SiteSurvey;
import io.github.tdmods.core.build.StructurePlacer3D;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.TripWireBlock;
import net.minecraft.world.level.block.TripWireHookBlock;
import net.minecraft.world.level.block.state.BlockState;

import java.util.Optional;
import io.github.tdmods.core.world.TdAltitude;

/**
 * Canyon Ambush Barricade on a valley floor or mountain pass (slope <= 3, Y 62..115). Local {@code +z} faces the
 * approach; everything else is behind the wall.
 *
 * <ul>
 *   <li>z=0: 9-wide spiked palisade of dark-oak/spruce logs with sharpened fence tips and a 3-wide gate gap.</li>
 *   <li>z=1..2: gravel/coarse-dirt "sandbag" mounds in front.</li>
 *   <li>x=2..4, z=-3..-1: raised archer platform with a ladder.</li>
 *   <li>x=-4..0, z=-8..-5: tattered wool A-frame tent holding the loot chest.</li>
 *   <li>Gate gap: hidden tripwire between two hooks on the gate posts; TNT buried under each post.</li>
 *   <li>2-3 persistent pillagers / vindicators.</li>
 * </ul>
 */
public record CanyonBarricadeFeature() implements ExpeditionFeature {
    public static final MapCodec<CanyonBarricadeFeature> CODEC = MapCodec.unit(CanyonBarricadeFeature::new);

    private static final BlockPalette PALISADE = BlockPalette.builder()
            .add(Blocks.DARK_OAK_LOG, 50)
            .add(Blocks.SPRUCE_LOG, 50)
            .build();
    private static final BlockPalette FENCE_TIPS = BlockPalette.builder()
            .add(Blocks.DARK_OAK_FENCE, 50)
            .add(Blocks.SPRUCE_FENCE, 50)
            .build();
    private static final BlockPalette SANDBAGS = BlockPalette.builder()
            .add(Blocks.GRAVEL, 50)
            .add(Blocks.COARSE_DIRT, 50)
            .build();
    private static final BlockPalette CANVAS = BlockPalette.builder()
            .add(Blocks.WOOL.white(), 60)
            .add(Blocks.WOOL.brown(), 40)
            .build();

    @Override
    public Expedition expedition() {
        return Expedition.CANYON_BARRICADE;
    }

    @Override
    public MapCodec<CanyonBarricadeFeature> codec() {
        return CODEC;
    }

    @Override
    public boolean generate(WorldGenLevel level, RandomSource random, BlockPos origin, TdAltitude altitude) {
        Optional<StructurePlacer3D> site = SiteSurvey.findSite(level, random, origin, 6, 12, center -> {
            if (center.getY() < altitude.y(62) || center.getY() > altitude.y(115)) {
                return Optional.empty();
            }
            StructurePlacer3D placer = new StructurePlacer3D(level, random, center,
                    Direction.Plane.HORIZONTAL.getRandomDirection(random));
            SiteSurvey survey = placer.surveyCorners(-5, -9, 5, 3);
            return survey.isGentleAndDry(3) ? Optional.of(placer) : Optional.empty();
        });
        site.ifPresent(this::build);
        return site.isPresent();
    }

    private void build(StructurePlacer3D p) {
        ExpeditionsConfig config = ExpeditionsConfig.get();
        // Level the camp: clear bumps and fill dips so the whole footprint sits at local y = 0.
        p.carveInteriorAir(-5, 0, -9, 5, 5, 3);
        // Natural ground blocks (dirt, sand, terracotta...) have no orientation, so the world state can be reused as-is.
        BlockState surface = p.get(0, -1, 0);
        BlockPalette ground = BlockPalette.of(p.isSolidTerrain(0, -1, 0)
                ? surface : Blocks.COARSE_DIRT.defaultBlockState());
        for (int x = -5; x <= 5; x++) {
            for (int z = -9; z <= 3; z++) {
                p.fillFoundationDownward(x, -1, z, 5, ground);
            }
        }

        buildPalisade(p);
        buildSandbags(p);
        buildArcherPlatform(p);
        buildTent(p);
        if (config.trapsEnabled) {
            buildTrap(p);
        }
        if (config.spawnMobs) {
            spawnGuards(p);
        }
    }

    private static void buildPalisade(StructurePlacer3D p) {
        RandomSource random = p.random();
        for (int x = -4; x <= 4; x++) {
            if (Math.abs(x) <= 1) {
                continue; // gate gap
            }
            int top = 2 + random.nextInt(2);
            for (int y = 0; y <= top; y++) {
                p.place(x, y, 0, PALISADE);
            }
            p.place(x, top + 1, 0, FENCE_TIPS);
        }
    }

    private static void buildSandbags(StructurePlacer3D p) {
        RandomSource random = p.random();
        for (int x = -5; x <= 5; x++) {
            if (Math.abs(x) <= 1) {
                continue;
            }
            if (random.nextFloat() < 0.6F) {
                p.place(x, 0, 1, SANDBAGS);
                if (random.nextFloat() < 0.3F) {
                    p.place(x, 1, 1, SANDBAGS);
                }
            }
            if (random.nextFloat() < 0.4F) {
                p.place(x, 0, 2, SANDBAGS);
            }
        }
    }

    private static void buildArcherPlatform(StructurePlacer3D p) {
        for (int x = 2; x <= 4; x++) {
            for (int z = -3; z <= -1; z++) {
                p.place(x, 2, z, Blocks.SPRUCE_PLANKS);
            }
        }
        for (int[] post : new int[][]{{2, -3}, {3, -3}, {4, -3}, {2, -1}, {4, -1}}) {
            p.place(post[0], 0, post[1], Blocks.SPRUCE_LOG);
            p.place(post[0], 1, post[1], Blocks.SPRUCE_LOG);
        }
        BlockState ladder = Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, Direction.NORTH);
        for (int y = 0; y <= 2; y++) {
            p.place(3, y, -4, ladder);
        }
        p.place(2, 3, -3, Blocks.SPRUCE_FENCE);
        p.place(4, 3, -3, Blocks.SPRUCE_FENCE);
    }

    private static void buildTent(StructurePlacer3D p) {
        // A-frame cross-section (x, y): walls (-4,0) (-3,1) (-2,2) (-1,1) (0,0), ridge poles at the ends.
        int[][] canvas = {{-4, 0}, {-3, 1}, {-2, 2}, {-1, 1}, {0, 0}};
        for (int z = -8; z <= -5; z++) {
            for (int[] cell : canvas) {
                p.placeDecayed(cell[0], cell[1], z, CANVAS, 0.15F); // tattered
            }
        }
        for (int z : new int[]{-8, -5}) {
            p.place(-2, 0, z, Blocks.SPRUCE_FENCE);
            p.place(-2, 1, z, Blocks.SPRUCE_FENCE);
        }
        p.placeLootContainer(-2, 0, -7, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, Direction.SOUTH),
                Expedition.CANYON_BARRICADE.lootTable());
    }

    private static void buildTrap(StructurePlacer3D p) {
        // Hooks on the inner faces of the gate posts (x = -2 and x = 2), string across the middle of the gap.
        p.place(-1, 0, 0, Blocks.TRIPWIRE_HOOK.defaultBlockState()
                .setValue(TripWireHookBlock.FACING, Direction.EAST).setValue(TripWireHookBlock.ATTACHED, true));
        p.place(1, 0, 0, Blocks.TRIPWIRE_HOOK.defaultBlockState()
                .setValue(TripWireHookBlock.FACING, Direction.WEST).setValue(TripWireHookBlock.ATTACHED, true));
        p.place(0, 0, 0, Blocks.TRIPWIRE.defaultBlockState()
                .setValue(TripWireBlock.ATTACHED, true)
                .setValue(TripWireBlock.EAST, true)
                .setValue(TripWireBlock.WEST, true));
        // A tripped hook strongly powers the post it hangs on, which ignites the TNT buried right under it.
        p.place(-2, -1, 0, Blocks.TNT);
        p.place(2, -1, 0, Blocks.TNT);
    }

    private static void spawnGuards(StructurePlacer3D p) {
        RandomSource random = p.random();
        p.spawnPersistentMob(EntityTypes.PILLAGER, 3, 3, -2); // archer on the platform
        int[][] ground = {{-3, 0, -2}, {0, 0, -3}};
        int extra = 1 + random.nextInt(2);
        for (int i = 0; i < extra; i++) {
            int[] at = ground[i];
            if (random.nextFloat() < 0.6F) {
                p.spawnPersistentMob(EntityTypes.PILLAGER, at[0], at[1], at[2]);
            } else {
                p.spawnPersistentMob(EntityTypes.VINDICATOR, at[0], at[1], at[2]);
            }
        }
    }
}
