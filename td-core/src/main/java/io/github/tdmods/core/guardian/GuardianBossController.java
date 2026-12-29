package io.github.tdmods.core.guardian;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BooleanSupplier;

/**
 * Makes guardian bosses summon reinforcements. A boss tagged {@code td_boss:<wonder_id>} calls a wave of 3–4 goons
 * (tagged {@code td_goon}) when all of these hold:
 * <ul>
 *   <li>waves are enabled ({@link #setWavesEnabled});</li>
 *   <li>it has a live player target within {@value #TARGET_RANGE} blocks;</li>
 *   <li>fewer than {@value #MAX_NEARBY_GOONS} goons are already nearby;</li>
 *   <li>its health has fallen past the next threshold (75%, 50%, 25%), so it calls at most three waves;</li>
 *   <li>at least {@value #COOLDOWN} ticks have passed since its last wave.</li>
 * </ul>
 * Each wave strikes harmless lightning, bursts particles and plays a summoning sound before the goons appear. The
 * number of waves called is kept in the boss's tags ({@code td_waves:<n>}), so it survives a save and reload.
 */
public final class GuardianBossController {
    public static final String BOSS_TAG_PREFIX = "td_boss:";
    public static final String ELITE_TAG_PREFIX = "td_elite:";
    public static final String GUARDIAN_TAG = "td_guardian";
    public static final String GOON_TAG = "td_goon";
    public static final String WAVES_TAG_PREFIX = "td_waves:";
    /**
     * On every mob a {@link GuardianSpec} was applied to. The number goes up when the specs change, so that a mod can find
     * the guardians saved by an older version.
     */
    public static final String SPEC_TAG = "td_spec:2";
    public static final int TARGET_RANGE = 32;
    public static final int MIN_WAVE = 3, MAX_WAVE = 4;
    public static final int MAX_NEARBY_GOONS = 8;
    public static final int COOLDOWN = 240;
    public static final int CHECK_INTERVAL = 20;
    public static final float[] THRESHOLDS = {0.75F, 0.50F, 0.25F};

    private static final Map<String, List<GuardianSpec>> GOONS = new ConcurrentHashMap<>();
    private static final Set<Mob> LOADED_BOSSES = Collections.newSetFromMap(new ConcurrentHashMap<>());
    private static final Map<UUID, Long> LAST_WAVE = new ConcurrentHashMap<>();
    private static volatile BooleanSupplier wavesEnabled = () -> true;
    private static boolean registered;

    private GuardianBossController() {
    }

    /** Registers the goon types a wonder's boss summons (one is picked at random for each goon). */
    public static void registerGoons(String wonderId, List<GuardianSpec> goons) {
        GOONS.put(wonderId, List.copyOf(goons));
    }

    public static void setWavesEnabled(BooleanSupplier enabled) {
        wavesEnabled = enabled;
    }

    public static synchronized void register() {
        if (registered) {
            return;
        }
        registered = true;
        ServerEntityEvents.ENTITY_LOAD.register((entity, level) -> {
            if (entity instanceof Mob mob && bossId(mob).isPresent()) {
                LOADED_BOSSES.add(mob);
            }
        });
        ServerEntityEvents.ENTITY_UNLOAD.register((entity, level) -> {
            if (entity instanceof Mob mob) {
                LOADED_BOSSES.remove(mob);
            }
        });
        ServerTickEvents.END_LEVEL_TICK.register(GuardianBossController::tick);
    }

    /** The wonder id from a boss's {@code td_boss:<wonder_id>} tag. */
    public static Optional<String> bossId(Entity entity) {
        for (String tag : entity.entityTags()) {
            if (tag.startsWith(BOSS_TAG_PREFIX)) {
                return Optional.of(tag.substring(BOSS_TAG_PREFIX.length()));
            }
        }
        return Optional.empty();
    }

    public static boolean isGuardianOrGoon(Entity entity) {
        return entity.entityTags().contains(GUARDIAN_TAG) || entity.entityTags().contains(GOON_TAG);
    }

    public static int wavesCalled(Entity entity) {
        for (String tag : entity.entityTags()) {
            if (tag.startsWith(WAVES_TAG_PREFIX)) {
                try {
                    return Integer.parseInt(tag.substring(WAVES_TAG_PREFIX.length()));
                } catch (NumberFormatException ignored) {
                    return 0;
                }
            }
        }
        return 0;
    }

    /** Whether a boss at {@code healthFraction} that has called {@code waves} waves is due another one. */
    public static boolean waveDue(float healthFraction, int waves) {
        return waves < THRESHOLDS.length && healthFraction <= THRESHOLDS[waves];
    }

    private static void tick(ServerLevel level) {
        if (LOADED_BOSSES.isEmpty() || level.getGameTime() % CHECK_INTERVAL != 0 || !wavesEnabled.getAsBoolean()) {
            return;
        }
        for (Mob boss : List.copyOf(LOADED_BOSSES)) {
            if (boss.level() == level && boss.isAlive()) {
                tryWave(level, boss);
            }
        }
    }

    private static void tryWave(ServerLevel level, Mob boss) {
        LivingEntity target = boss.getTarget();
        if (!(target instanceof Player player) || !player.isAlive() || player.isSpectator() || player.isCreative()
                || boss.distanceToSqr(player) > TARGET_RANGE * TARGET_RANGE) {
            return;
        }
        int waves = wavesCalled(boss);
        if (!waveDue(boss.getHealth() / boss.getMaxHealth(), waves)) {
            return;
        }
        long now = level.getGameTime();
        Long last = LAST_WAVE.get(boss.getUUID());
        if (last != null && now - last < COOLDOWN) {
            return;
        }
        AABB area = boss.getBoundingBox().inflate(TARGET_RANGE);
        int nearbyGoons = level.getEntitiesOfClass(Mob.class, area, m -> m.isAlive() && m.entityTags().contains(GOON_TAG)).size();
        if (nearbyGoons >= MAX_NEARBY_GOONS) {
            return;
        }
        String wonder = bossId(boss).orElseThrow();
        List<GuardianSpec> goons = GOONS.get(wonder);
        if (goons == null || goons.isEmpty()) {
            return;
        }
        LAST_WAVE.put(boss.getUUID(), now);
        boss.removeTag(WAVES_TAG_PREFIX + waves);
        boss.addTag(WAVES_TAG_PREFIX + (waves + 1));
        summonWave(level, boss, player, wonder, goons, Math.min(MAX_WAVE, MAX_NEARBY_GOONS - nearbyGoons));
    }

    /** Spawns one wave of 3–4 goons (fewer if the area is nearly full) around the boss. */
    public static int summonWave(ServerLevel level, Mob boss, LivingEntity target, String wonder, List<GuardianSpec> goons, int cap) {
        RandomSource random = boss.getRandom();
        LightningBolt bolt = EntityTypes.LIGHTNING_BOLT.create(level, EntitySpawnReason.EVENT);
        if (bolt != null) {
            bolt.snapTo(boss.getX(), boss.getY(), boss.getZ());
            bolt.setVisualOnly(true);
            level.addFreshEntity(bolt);
        }
        level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, boss.getX(), boss.getY() + 1, boss.getZ(), 60, 1.5, 1.0, 1.5, 0.05);
        level.sendParticles(ParticleTypes.LARGE_SMOKE, boss.getX(), boss.getY() + 1, boss.getZ(), 30, 2.0, 1.0, 2.0, 0.02);
        level.playSound(null, boss.blockPosition(), SoundEvents.EVOKER_PREPARE_SUMMON, SoundSource.HOSTILE, 2.0F, 0.7F);

        int count = Math.min(cap, MIN_WAVE + random.nextInt(MAX_WAVE - MIN_WAVE + 1));
        int spawned = 0;
        for (int i = 0; i < count; i++) {
            GuardianSpec spec = goons.get(random.nextInt(goons.size()));
            BlockPos pos = findSpot(level, boss.blockPosition(), random);
            Mob goon = spec.type().create(level, EntitySpawnReason.MOB_SUMMONED);
            if (goon == null) {
                continue;
            }
            goon.snapTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, random.nextFloat() * 360, 0);
            goon.finalizeSpawn(level, level.getCurrentDifficultyAt(pos), EntitySpawnReason.MOB_SUMMONED, null);
            spec.apply(goon, level.registryAccess());
            goon.addTag(GOON_TAG);
            goon.addTag(GOON_TAG + ":" + wonder);
            goon.setTarget(target);
            level.addFreshEntityWithPassengers(goon);
            level.sendParticles(ParticleTypes.SOUL, pos.getX() + 0.5, pos.getY() + 1, pos.getZ() + 0.5, 12, 0.3, 0.6, 0.3, 0.02);
            spawned++;
        }
        return spawned;
    }

    /** A free two-block-high spot with a floor, 2–6 blocks from {@code center}; falls back to the centre. */
    private static BlockPos findSpot(ServerLevel level, BlockPos center, RandomSource random) {
        for (int attempt = 0; attempt < 16; attempt++) {
            double angle = random.nextDouble() * Math.PI * 2;
            double dist = 2 + random.nextDouble() * 4;
            int x = center.getX() + (int) Math.round(Math.cos(angle) * dist);
            int z = center.getZ() + (int) Math.round(Math.sin(angle) * dist);
            for (int dy = 2; dy >= -3; dy--) {
                BlockPos feet = new BlockPos(x, center.getY() + dy, z);
                if (level.getBlockState(feet.below()).isCollisionShapeFullBlock(level, feet.below())
                        && level.getBlockState(feet).getCollisionShape(level, feet).isEmpty()
                        && level.getBlockState(feet.above()).getCollisionShape(level, feet.above()).isEmpty()) {
                    return feet;
                }
            }
        }
        return center;
    }
}
