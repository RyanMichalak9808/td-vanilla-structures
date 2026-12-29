package io.github.tdexpeditions.world.wonder;

import io.github.tdexpeditions.Wonder;
import io.github.tdmods.core.build.StructurePlacer3D;
import io.github.tdmods.core.guardian.GuardianBossController;
import io.github.tdmods.core.guardian.GuardianSpec;
import io.github.tdmods.core.structure.PlannedPiece;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.ChunkPos;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Brings wonder guardians saved by an older version up to date when their chunk loads: a guardian without the current
 * {@link GuardianBossController#SPEC_TAG} gets its spec again (keeping its share of health), and the Dwarven Kingdom's
 * guardians, who used to stand inside the treasury, walk out to their posts in the hall.
 */
final class GuardianUpdate {
    private static final Logger LOGGER = LoggerFactory.getLogger("td_expeditions");
    /** On a guardian that still has to move; saved with it, in case its post's chunk is not loaded yet. */
    static final String MOVE_TAG = "td_move";
    /** {@code td_post:<n>} on a moved Forge-Guard: the post in {@link DwarvenPlan#GUARD_POSTS} it took. */
    static final String POST_TAG_PREFIX = "td_post:";
    private static final int CHECK_INTERVAL = 20;

    private static final Set<Mob> PENDING = Collections.newSetFromMap(new ConcurrentHashMap<>());

    private GuardianUpdate() {
    }

    static void register() {
        ServerEntityEvents.ENTITY_LOAD.register((entity, level) -> {
            if (entity instanceof Mob mob && mob.entityTags().contains(GuardianBossController.GUARDIAN_TAG)
                    && (!mob.entityTags().contains(GuardianBossController.SPEC_TAG) || mob.entityTags().contains(MOVE_TAG))) {
                PENDING.add(mob); // changed on the next check, not while its chunk is still being added
            }
        });
        ServerEntityEvents.ENTITY_UNLOAD.register((entity, level) -> {
            if (entity instanceof Mob mob) {
                PENDING.remove(mob);
            }
        });
        ServerTickEvents.END_LEVEL_TICK.register(level -> {
            if (!PENDING.isEmpty() && level.getGameTime() % CHECK_INTERVAL == 0) {
                for (Mob mob : List.copyOf(PENDING)) {
                    if (mob.level() == level && (!mob.isAlive() || update(level, mob))) {
                        PENDING.remove(mob);
                    }
                }
            }
        });
    }

    /** Updates one guardian; false if it has to wait for its post's chunk. */
    private static boolean update(ServerLevel level, Mob mob) {
        Optional<String> bossOf = GuardianBossController.bossId(mob);
        String wonder = bossOf.or(() -> tagValue(mob, GuardianBossController.ELITE_TAG_PREFIX)).orElse("");
        if (!mob.entityTags().contains(GuardianBossController.SPEC_TAG)) {
            GuardianSpec spec = spec(wonder, bossOf.isPresent(), mob.getType());
            if (spec == null) {
                return true;
            }
            float health = mob.getHealth() / mob.getMaxHealth();
            spec.apply(mob, level.registryAccess());
            mob.setHealth(mob.getMaxHealth() * Math.min(1, health));
            if (wonder.equals(Wonder.DWARVEN_KINGDOM.id())) {
                mob.addTag(MOVE_TAG);
            }
            LOGGER.info("Updated {} at {}", mob.getName().getString(), mob.blockPosition().toShortString());
        }
        return !mob.entityTags().contains(MOVE_TAG) || moveToPost(level, mob);
    }

    static GuardianSpec spec(String wonder, boolean boss, EntityType<?> type) {
        List<GuardianSpec> specs = WonderGuardians.PLACED.getOrDefault(wonder, List.of());
        // The boss comes first in the list; each wonder's guards are all of different types.
        for (GuardianSpec spec : boss ? specs.subList(0, Math.min(1, specs.size())) : specs.subList(Math.min(1, specs.size()), specs.size())) {
            if (spec.type() == type) {
                return spec;
            }
        }
        return null;
    }

    private static boolean moveToPost(ServerLevel level, Mob mob) {
        DwarvenPlan plan = plan(level, mob.blockPosition());
        if (plan == null) {
            mob.removeTag(MOVE_TAG); // it has left the kingdom
            return true;
        }
        int[] post;
        int number = -1;
        if (GuardianBossController.bossId(mob).isPresent()) {
            post = DwarvenPlan.THRAIN_POST;
        } else if (mob.getType() == EntityTypes.EVOKER) {
            post = DwarvenPlan.KEEPER_POST;
        } else {
            number = freePost(level, mob);
            post = DwarvenPlan.GUARD_POSTS[number];
        }
        BlockPos pos = StructurePlacer3D.toWorld(plan.origin(), plan.facing(), post[0], post[1], post[2]);
        if (!level.isPositionEntityTicking(pos)) {
            return false;
        }
        mob.getNavigation().stop();
        mob.snapTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, plan.facing().toYRot(), 0);
        mob.setYHeadRot(plan.facing().toYRot());
        if (mob.hasHome()) {
            mob.setHomeTo(pos, mob.getHomeRadius());
        }
        mob.removeTag(MOVE_TAG);
        if (number >= 0) {
            mob.addTag(POST_TAG_PREFIX + number);
        }
        LOGGER.info("Moved {} out of the treasury to {}", mob.getName().getString(), pos.toShortString());
        return true;
    }

    /** The first post no loaded guard has taken (all are taken only if guards were added by hand: then the last). */
    private static int freePost(ServerLevel level, Mob mob) {
        List<String> taken = new ArrayList<>();
        for (Mob other : level.getEntitiesOfClass(Mob.class, mob.getBoundingBox().inflate(96))) {
            tagValue(other, POST_TAG_PREFIX).ifPresent(taken::add);
        }
        int post = 0;
        while (post < DwarvenPlan.GUARD_POSTS.length - 1 && taken.contains(Integer.toString(post))) {
            post++;
        }
        return post;
    }

    /** The Dwarven Kingdom whose structure reaches the chunk of {@code pos}, or null. */
    private static DwarvenPlan plan(ServerLevel level, BlockPos pos) {
        ChunkPos chunk = ChunkPos.containing(pos);
        for (var start : level.structureManager().startsForStructure(chunk.x(), chunk.z(),
                s -> s instanceof WonderStructure)) {
            for (var piece : start.getPieces()) {
                if (piece instanceof PlannedPiece planned && planned.plan() instanceof DwarvenPlan plan) {
                    return plan;
                }
            }
        }
        return null;
    }

    private static Optional<String> tagValue(Entity entity, String prefix) {
        return entity.entityTags().stream().filter(t -> t.startsWith(prefix)).map(t -> t.substring(prefix.length())).findFirst();
    }
}
