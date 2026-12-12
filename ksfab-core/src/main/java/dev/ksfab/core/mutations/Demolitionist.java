package dev.ksfab.core.mutations;

import dev.ksfab.core.events.NightmareDirector;
import dev.ksfab.core.KSFABCore;
import dev.ksfab.core.configuration.MutationConfig;
import dev.ksfab.core.islands.IslandOwnership;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.monster.Zombie;
import net.neoforged.neoforge.event.EventHooks;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.EntityLeaveLevelEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

public final class Demolitionist {
    private static final String MARK = "ksfab_core:demolitionist_v1";
    private static final String ROLLED = "ksfab_core:demolition_roll_v1";
    private static final TagKey<Block> BARRIERS = TagKey.create(Registries.BLOCK,
            ResourceLocation.fromNamespaceAndPath(KSFABCore.ID, "demolition_barriers"));
    private static final Map<Zombie, Work> ACTIVE = new WeakHashMap<>();

    private Demolitionist() {}

    public static boolean hasMutation(Zombie zombie) {
        return zombie.getPersistentData().getBoolean(MARK);
    }

    public static void assign(Zombie zombie) {
        zombie.getPersistentData().putBoolean(MARK, true);
    }

    public static void onJoin(EntityJoinLevelEvent event) {
        if (!(event.getLevel() instanceof ServerLevel level) || !(event.getEntity() instanceof Zombie zombie)
                || zombie.getType() != EntityType.ZOMBIE || event.loadedFromDisk()
                || zombie.getSpawnType() != MobSpawnType.NATURAL || zombie.getPersistentData().getBoolean(ROLLED)) {
            return;
        }
        zombie.getPersistentData().putBoolean(ROLLED, true);
        if (zombie.getRandom().nextDouble() < MutationConfig.demolitionChance(IslandOwnership.tierAt(level, zombie.blockPosition()))
                * NightmareDirector.mutationMultiplier(level, zombie.blockPosition(), false)) {
            assign(zombie);
        }
    }

    public static void onLeave(EntityLeaveLevelEvent event) {
        if (event.getLevel() instanceof ServerLevel level && event.getEntity() instanceof Zombie zombie) {
            clear(level, zombie);
        }
    }

    public static void onTick(EntityTickEvent.Post event) {
        if (!(event.getEntity() instanceof Zombie zombie) || !(zombie.level() instanceof ServerLevel level)
                || !hasMutation(zombie) || Math.floorMod(zombie.tickCount + zombie.getId(), 5) != 0) {
            return;
        }
        var target = zombie.getTarget();
        if (!zombie.isAlive() || zombie.isNoAi() || target == null || !target.isAlive() || zombie.distanceToSqr(target) > 144
                || !EventHooks.canEntityGrief(level, zombie)) {
            clear(level, zombie);
            return;
        }
        Work work = ACTIVE.get(zombie);
        if (work != null && work.pos == null && level.getGameTime() < work.until) {
            return;
        }
        if (work == null || work.pos == null) {
            Vec3 start = zombie.position().add(0, 0.65, 0);
            Vec3 towards = target.position().add(0, 0.65, 0).subtract(start);
            Vec3 end = start.add(towards.normalize().scale(Math.min(towards.length(), 2.2)));
            var obstruction = level.clip(new ClipContext(start, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, zombie));
            if (obstruction.getType() != HitResult.Type.BLOCK) {
                return;
            }
            BlockPos next = obstruction.getBlockPos();
            BlockState state = level.getBlockState(next);
            if (!eligible(level, zombie, next, state)) {
                return;
            }
            int duration = Math.clamp((int) (state.getDestroySpeed(level, next) * 35), 25, 240);
            work = new Work(next, state, level.getGameTime(), level.getGameTime() + duration);
            ACTIVE.put(zombie, work);
        }

        if (zombie.distanceToSqr(work.pos.getCenter()) > 6.25 || level.getBlockState(work.pos) != work.state
                || !eligible(level, zombie, work.pos, work.state)) {
            clear(level, zombie);
            return;
        }
        if (level.getGameTime() >= work.until) {
            level.destroyBlock(work.pos, true, zombie);
            clear(level, zombie);
            ACTIVE.put(zombie, new Work(null, null, 0, level.getGameTime() + MutationConfig.DEMOLITION_COOLDOWN.get()));
        } else {
            int stage = (int) (10 * (level.getGameTime() - work.started) / (work.until - work.started));
            level.destroyBlockProgress(zombie.getId(), work.pos, stage);
        }
    }

    private static boolean eligible(ServerLevel level, Zombie zombie, BlockPos pos, BlockState state) {
        return level.hasChunkAt(pos) && state.is(BARRIERS) && !state.hasBlockEntity()
                && state.getDestroySpeed(level, pos) >= 0 && level.getWorldBorder().isWithinBounds(pos)
                && IslandOwnership.canDemolish(level, zombie.blockPosition(), pos);
    }

    private static void clear(ServerLevel level, Zombie zombie) {
        Work work = ACTIVE.remove(zombie);
        if (work != null && work.pos != null) {
            level.destroyBlockProgress(zombie.getId(), work.pos, -1);
        }
    }

    private record Work(BlockPos pos, BlockState state, long started, long until) {}
}
