package dev.ksfab.core.mixin;

import dev.ksfab.core.events.NightmareDirector;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.ksfab.core.islands.IslandOwnership;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.ServerLevelAccessor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Monster.class)
abstract class MonsterSpawnMixin {
    @WrapOperation(method = "checkMonsterSpawnRules", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/monster/Monster;isDarkEnoughToSpawn"
                    + "(Lnet/minecraft/world/level/ServerLevelAccessor;Lnet/minecraft/core/BlockPos;"
                    + "Lnet/minecraft/util/RandomSource;)Z"))
    private static boolean ksfab$naturalLight(ServerLevelAccessor level, BlockPos pos, RandomSource random,
                                              Operation<Boolean> original,
                                              @Local(argsOnly = true) MobSpawnType reason) {
        if (reason != MobSpawnType.NATURAL) {
            return original.call(level, pos, random);
        }
        if (NightmareDirector.reduceSpawns(level.getLevel(), pos) && random.nextInt(3) != 0) {
            return false;
        }
        int sky = level.getBrightness(LightLayer.SKY, pos);
        if (sky > random.nextInt(32)) {
            return false;
        }
        int maximum = IslandOwnership.tierAt(level.getLevel(), pos).blockLight;
        if (level.getBrightness(LightLayer.BLOCK, pos) > maximum) {
            return false;
        }
        int skyDarkening = level.getLevel().isThundering() ? 10 : level.getLevel().getSkyDarken();
        int skyAtPosition = Math.max(0, sky - skyDarkening);
        return skyAtPosition <= level.dimensionType().monsterSpawnLightTest().sample(random);
    }
}
