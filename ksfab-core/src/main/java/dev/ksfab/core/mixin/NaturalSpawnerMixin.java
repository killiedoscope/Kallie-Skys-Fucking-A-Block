package dev.ksfab.core.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.ksfab.core.islands.IslandOwnership;
import dev.ksfab.core.vanish.Vanish;
import net.minecraft.world.entity.player.Player;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.NaturalSpawner;
import net.minecraft.world.level.chunk.ChunkAccess;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(NaturalSpawner.class)
abstract class NaturalSpawnerMixin {
    @WrapOperation(method = "spawnCategoryForPosition(Lnet/minecraft/world/entity/MobCategory;"
            + "Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/level/chunk/ChunkAccess;"
            + "Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/NaturalSpawner$SpawnPredicate;"
            + "Lnet/minecraft/world/level/NaturalSpawner$AfterSpawnCallback;)V",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/server/level/ServerLevel;getNearestPlayer(DDDDZ)Lnet/minecraft/world/entity/player/Player;"))
    private static Player ksfab$skipHiddenSpawnerPlayer(ServerLevel level, double x, double y, double z,
                                                         double range, boolean ignoreCreative, Operation<Player> original) {
        Player nearest = original.call(level, x, y, z, range, ignoreCreative);
        if (!Vanish.skipsSpawnDistance(nearest)) {
            return nearest;
        }
        double limit = range < 0 ? Double.POSITIVE_INFINITY : range * range;
        Player replacement = null;
        for (var player : level.players()) {
            if (Vanish.skipsSpawnDistance(player) || player.isSpectator() || !player.isAlive()
                    || (ignoreCreative && player.isCreative())) {
                continue;
            }
            double distance = player.distanceToSqr(x, y, z);
            if (distance < limit) {
                replacement = player;
                limit = distance;
            }
        }
        return replacement;
    }

    @WrapOperation(method = "spawnCategoryForPosition(Lnet/minecraft/world/entity/MobCategory;"
            + "Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/level/chunk/ChunkAccess;"
            + "Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/NaturalSpawner$SpawnPredicate;"
            + "Lnet/minecraft/world/level/NaturalSpawner$AfterSpawnCallback;)V",
            at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/NaturalSpawner;isRightDistanceToPlayerAndSpawnPoint"
                    + "(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/level/chunk/ChunkAccess;"
                    + "Lnet/minecraft/core/BlockPos$MutableBlockPos;D)Z"))
    private static boolean ksfab$hostileDistance(ServerLevel level, ChunkAccess chunk,
                                                 BlockPos.MutableBlockPos pos, double distanceSquared,
                                                 Operation<Boolean> original,
                                                 @Local(argsOnly = true) MobCategory category) {
        if (category != MobCategory.MONSTER || distanceSquared > 576) {
            return original.call(level, chunk, pos, distanceSquared);
        }
        int minimum = IslandOwnership.tierAt(level, pos).spawnDistance;
        // Bypass the vanilla player-distance gate only. The shared-spawn and chunk checks still run.
        return distanceSquared >= minimum * minimum && original.call(level, chunk, pos, 577.0);
    }
}
