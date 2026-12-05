package io.github.tdexpeditions.world.structure;

import com.mojang.serialization.MapCodec;
import io.github.tdexpeditions.Expedition;
import io.github.tdexpeditions.world.ExpeditionFeature;
import io.github.tdmods.core.build.BlockPalette;
import io.github.tdmods.core.build.Palettes;
import io.github.tdmods.core.build.SiteSurvey;
import io.github.tdmods.core.build.StructurePlacer3D;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.ScaffoldingBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.SlabType;

import java.util.HashSet;
import java.util.Optional;
import io.github.tdmods.core.world.TdAltitude;
import java.util.Set;

/**
 * Leviathan Ribcage Excavation on open deserts, badlands, plains and stony shores (slope <= 4).
 *
 * <ul>
 *   <li>A bone-block spine along local z, half-buried, with 5-6 massive curved ribs (6-9 tall) of bone block, calcite
 *       and smooth quartz arcing up from either side; their bases are piled over with the local ground material.</li>
 *   <li>Fossilised coal and diamond ore buried two blocks beneath the skeleton.</li>
 *   <li>Old oak scaffolding (log frame, slab walkway, ladder) against the tallest rib, a column of vanilla scaffolding on
 *       the other side, and a small white canvas archaeologist's tent holding the loot chest.</li>
 * </ul>
 */
public record LeviathanRibcageFeature() implements ExpeditionFeature {
    public static final MapCodec<LeviathanRibcageFeature> CODEC = MapCodec.unit(LeviathanRibcageFeature::new);

    private static final int RIB_SPACING = 3;
    private static final BlockPalette BONE = BlockPalette.builder()
            .add(Blocks.BONE_BLOCK, 75)
            .add(Blocks.CALCITE, 15)
            .add(Blocks.SMOOTH_QUARTZ, 10)
            .build();
    private static final BlockPalette FOSSIL_ORE = BlockPalette.builder()
            .add(Blocks.COAL_ORE, 85)
            .add(Blocks.DIAMOND_ORE, 15)
            .build();

    @Override
    public Expedition expedition() {
        return Expedition.LEVIATHAN_RIBCAGE;
    }

    @Override
    public MapCodec<LeviathanRibcageFeature> codec() {
        return CODEC;
    }

    @Override
    public boolean generate(WorldGenLevel level, RandomSource random, BlockPos origin, TdAltitude altitude) {
        Optional<StructurePlacer3D> site = SiteSurvey.findSite(level, random, origin, 5, 12, center -> {
            StructurePlacer3D placer = new StructurePlacer3D(level, random, center,
                    Direction.Plane.HORIZONTAL.getRandomDirection(random));
            SiteSurvey survey = placer.surveyCorners(-8, -10, 8, 10);
            return survey.isGentleAndDry(4) ? Optional.of(placer) : Optional.empty();
        });
        site.ifPresent(this::build);
        return site.isPresent();
    }

    private void build(StructurePlacer3D p) {
        RandomSource random = p.random();
        int ribs = 5 + random.nextInt(2);
        int firstZ = -((ribs - 1) * RIB_SPACING) / 2;
        int lastZ = firstZ + (ribs - 1) * RIB_SPACING;

        BlockState surface = p.get(0, -1, 0);
        BlockPalette ground = BlockPalette.of(p.isSolidTerrain(0, -1, 0)
                ? surface : Blocks.COARSE_DIRT.defaultBlockState());

        buildSpine(p, firstZ - 2, lastZ + 2);
        int tallestZ = firstZ;
        int tallest = 0;
        int widest = 4;
        for (int i = 0; i < ribs; i++) {
            int z = firstZ + i * RIB_SPACING;
            // Taller ribs in the middle of the chest, tapering toward both ends.
            double centrality = 1.0 - Math.abs(i - (ribs - 1) / 2.0) / ((ribs - 1) / 2.0);
            int height = Math.min(9, 6 + (int) Math.round(3 * centrality) - random.nextInt(2) + random.nextInt(2));
            height = Math.max(6, height);
            int halfWidth = height >= 8 ? 5 : 4;
            buildRib(p, z, height, halfWidth, ground);
            if (height > tallest) {
                tallest = height;
                tallestZ = z;
                widest = halfWidth;
            }
        }
        buildFossils(p, firstZ - 2, lastZ + 2);
        buildScaffold(p, tallestZ, widest);
        buildTent(p, widest);
    }

    private static void buildSpine(StructurePlacer3D p, int fromZ, int toZ) {
        RandomSource random = p.random();
        BlockState vertebra = Blocks.BONE_BLOCK.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Z);
        for (int z = fromZ; z <= toZ; z++) {
            int y = p.surfaceY(0, z) - 1; // embedded in the ground surface
            p.place(0, y, z, vertebra);
            if (random.nextFloat() < 0.35F) {
                p.place(0, y + 1, z, Blocks.BONE_BLOCK); // exposed vertebra
            }
        }
    }

    private static void buildRib(StructurePlacer3D p, int z, int height, int halfWidth, BlockPalette ground) {
        RandomSource random = p.random();
        int baseY = p.surfaceY(0, z) - 1;
        for (int side : new int[]{-1, 1}) {
            Set<Long> placed = new HashSet<>();
            for (int deg = 0; deg <= 84; deg += 2) {
                double t = Math.toRadians(deg);
                int x = side * (int) Math.round(1 + (halfWidth - 1) * Math.cos(t));
                int y = baseY + (int) Math.round((height + 1) * Math.sin(t));
                if (!placed.add(((long) x << 32) | (y & 0xffffffffL))) {
                    continue;
                }
                Direction.Axis axis = deg < 55 ? Direction.Axis.Y : Direction.Axis.X;
                p.place(x, y, z, withAxis(BONE.pick(random), axis));
                if (y <= baseY + 1) {
                    p.place(x + side, y, z, withAxis(BONE.pick(random), Direction.Axis.Y)); // thick rib base
                }
            }
            // Half-bury the base under mounded ground.
            int bx = side * halfWidth;
            for (int dz = -1; dz <= 1; dz++) {
                if (dz == 0 || random.nextFloat() < 0.7F) {
                    p.placeIfReplaceable(bx + side, baseY + 1, z + dz, ground);
                    p.placeIfReplaceable(bx, baseY + 1, z + dz, ground);
                }
            }
            p.fillFoundationDownward(bx, baseY, z, 6, ground);
            p.fillFoundationDownward(bx + side, baseY, z, 6, ground);
        }
    }

    private static void buildFossils(StructurePlacer3D p, int fromZ, int toZ) {
        RandomSource random = p.random();
        for (int z = fromZ; z <= toZ; z++) {
            int floorY = p.surfaceY(0, z) - 1;
            for (int x = -2; x <= 2; x++) {
                if (random.nextFloat() < 0.22F) {
                    p.replaceSolidTerrain(x, floorY - 2, z, FOSSIL_ORE.pick(random));
                }
            }
        }
    }

    private static void buildScaffold(StructurePlacer3D p, int z, int halfWidth) {
        int x0 = halfWidth + 2, x1 = halfWidth + 3;
        int y0 = p.surfaceY(x0, z);
        BlockState post = Blocks.OAK_LOG.defaultBlockState();
        for (int x : new int[]{x0, x1}) {
            for (int dz : new int[]{-1, 1}) {
                for (int y = 0; y <= 3; y++) {
                    p.place(x, y0 + y, z + dz, post);
                }
                p.fillFoundationDownward(x, y0 - 1, z + dz, 6, Palettes.FOUNDATION);
            }
        }
        BlockState walkway = Blocks.OAK_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.BOTTOM);
        for (int x = halfWidth + 1; x <= x1; x++) {
            for (int dz = -1; dz <= 1; dz++) {
                p.placeIfReplaceable(x, y0 + 4, z + dz, walkway);
            }
        }
        // Ladder up the outer post (ladder faces away from the post it hangs on).
        BlockState ladder = Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, Direction.EAST);
        for (int y = 0; y <= 3; y++) {
            p.placeIfReplaceable(x1 + 1, y0 + y, z - 1, ladder);
        }

        // A free-standing column of vanilla scaffolding on the far side of the skeleton.
        int sx = -(halfWidth + 2);
        int sy = p.surfaceY(sx, z);
        BlockState scaffolding = Blocks.SCAFFOLDING.defaultBlockState()
                .setValue(ScaffoldingBlock.DISTANCE, 0).setValue(ScaffoldingBlock.BOTTOM, false);
        for (int y = 0; y <= 2; y++) {
            p.placeIfReplaceable(sx, sy + y, z, scaffolding);
        }
    }

    private static void buildTent(StructurePlacer3D p, int halfWidth) {
        // White canvas A-frame running along z beyond the ribs on the -x side.
        int x0 = -(halfWidth + 6);
        int y0 = p.surfaceY(x0 + 1, 0);
        int[][] canvas = {{0, 0}, {1, 1}, {2, 0}};
        for (int z = -1; z <= 1; z++) {
            for (int[] cell : canvas) {
                p.placeIfReplaceable(x0 + cell[0], y0 + cell[1], z, Blocks.WOOL.white().defaultBlockState());
            }
            p.fillFoundationDownward(x0, y0 - 1, z, 4, Palettes.FOUNDATION);
            p.fillFoundationDownward(x0 + 2, y0 - 1, z, 4, Palettes.FOUNDATION);
        }
        p.placeLootContainer(x0 + 1, y0, 0, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, Direction.SOUTH),
                Expedition.LEVIATHAN_RIBCAGE.lootTable());
        p.placeIfReplaceable(x0 + 1, y0, 1, Blocks.LANTERN.defaultBlockState());
    }

    private static BlockState withAxis(BlockState state, Direction.Axis axis) {
        return state.hasProperty(RotatedPillarBlock.AXIS) ? state.setValue(RotatedPillarBlock.AXIS, axis) : state;
    }
}
