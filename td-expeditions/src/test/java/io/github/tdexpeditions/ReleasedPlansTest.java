package io.github.tdexpeditions;

import io.github.tdexpeditions.world.wonder.WonderPlans;
import io.github.tdmods.core.build.StructurePlacer3D;
import io.github.tdmods.core.structure.StructurePlan;
import io.github.tdmods.core.structure.StructurePlans;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.TagParser;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;
import java.util.function.IntBinaryOperator;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Existing worlds must survive every update. A big structure is saved as a few numbers and built chunk by chunk by
 * today's code, so one that is half generated when the mod is updated must still come out block for block as before.
 * {@code released-plans.txt} holds plans as released versions saved them, and a hash of the blocks they made.
 *
 * <p><b>If this fails, the change would tear structures apart in existing worlds.</b> Keep the released class next to
 * the new one, as {@code AtlasPlanV1} does: save a version number with new plans, and let {@code load} hand plans without
 * it to the old class. Then add a line for the new version here (run with {@code -Ptd.recordPlans=true}, which prints
 * them). Never change or remove a line.
 */
class ReleasedPlansTest {
    private static final BoundingBox ALL = new BoundingBox(-30_000_000, -64, -30_000_000, 30_000_000, 320, 30_000_000);
    private static final Map<String, IntBinaryOperator> TERRAIN = new HashMap<>();
    private static final Map<String, Integer> SEA = new HashMap<>();

    @BeforeAll
    static void bootstrap() {
        TestWorld.registerPlans();
        for (Wonder w : Wonder.values()) {
            TERRAIN.put(w.id(), WonderTest.CASES.get(w).terrain());
            SEA.put(w.id(), WonderTest.CASES.get(w).sea());
        }
        TERRAIN.put(Megastructure.GREAT_HALL.id(), MegastructureTest::mountainside);
        TERRAIN.put(Megastructure.TITANS_STAIRWAY.id(), MegastructureTest::peak);
        TERRAIN.put(Megastructure.VALLEY_AQUEDUCT.id(), MegastructureTest::valley);
        TERRAIN.put(Megastructure.CALDERA_COLOSSEUM.id(), MegastructureTest::plateau);
    }

    private static String blocks(String id, CompoundTag saved) throws Exception {
        TestWorld world = new TestWorld(TERRAIN.get(id), SEA.getOrDefault(id, Integer.MIN_VALUE));
        StructurePlan plan = StructurePlans.load(saved);
        plan.build(StructurePlacer3D.clipped(world.level, plan.origin(), plan.facing(), plan.header().seed(), ALL));
        TreeSet<String> lines = new TreeSet<>();
        for (Map.Entry<BlockPos, BlockState> e : world.writes.entrySet()) lines.add(e.getKey().toShortString() + " " + e.getValue());
        return lines.size() + ":" + HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                .digest(String.join("\n", lines).getBytes(StandardCharsets.UTF_8)), 0, 12);
    }

    @Test
    void plansFromReleasedVersionsBuildTheSameBlocks() throws Exception {
        if (Boolean.getBoolean("td.recordPlans")) {
            record();
            return;
        }
        List<String> changed = new ArrayList<>();
        int seen = 0;
        for (String line : lines()) {
            String[] part = line.split(" ", 4); // name, first version, blocks, saved plan
            seen++;
            if (!blocks(part[0], TagParser.parseCompoundFully(part[3])).equals(part[2])) changed.add(part[0] + " as saved by " + part[1]);
        }
        assertTrue(seen >= 10, "released plans are missing from the list");
        assertEquals(List.of(), changed, "These structures would be torn apart in existing worlds; see the note on this class");
    }

    @Test
    void whatNewPlansSaveIsInTheList() throws Exception {
        String all = String.join("\n", lines());
        for (Map.Entry<String, CompoundTag> e : today().entrySet()) {
            assertTrue(all.contains(" " + e.getValue()), e.getKey() + " now saves other numbers; add it to released-plans.txt");
        }
    }

    private static List<String> lines() throws IOException {
        try (InputStream in = ReleasedPlansTest.class.getResourceAsStream("/released-plans.txt")) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8).lines().filter(l -> !l.isBlank() && !l.startsWith("#")).toList();
        }
    }

    private static Map<String, CompoundTag> today() {
        Map<String, CompoundTag> out = new java.util.TreeMap<>();
        for (Wonder w : Wonder.values()) {
            WonderTest.Case c = WonderTest.CASES.get(w);
            out.put(w.id(), StructurePlans.save(WonderPlans.planAt(w, WonderTest.sampler(c.terrain(), c.sea()), WonderTest.CX, WonderTest.CZ, 12345L).orElseThrow()));
        }
        for (Megastructure m : Megastructure.values()) {
            out.put(m.id(), StructurePlans.save(MegastructureTest.plan(m, TERRAIN.get(m.id())).orElseThrow()));
        }
        return out;
    }

    private static void record() throws Exception {
        for (Map.Entry<String, CompoundTag> e : today().entrySet()) {
            System.out.println("PLAN " + e.getKey() + " VERSION " + blocks(e.getKey(), e.getValue()) + " " + e.getValue());
            if (e.getKey().equals(Wonder.DWARVEN_KINGDOM.id())) {
                CompoundTag old = e.getValue().copy();
                old.getCompoundOrEmpty("data").remove("crag");
                System.out.println("PLAN " + e.getKey() + " 1.3.0 " + blocks(e.getKey(), old) + " " + old);
            }
            if (!e.getKey().equals(Wonder.ATLAS_MONOLITH.id())) continue;
            CompoundTag old = e.getValue().copy();
            old.getCompoundOrEmpty("data").putInt("pose", 2);
            System.out.println("PLAN " + e.getKey() + " 1.3.3 " + blocks(e.getKey(), old) + " " + old);
            old.getCompoundOrEmpty("data").remove("pose");
            System.out.println("PLAN " + e.getKey() + " 1.3.0 " + blocks(e.getKey(), old) + " " + old);
        }
    }
}
