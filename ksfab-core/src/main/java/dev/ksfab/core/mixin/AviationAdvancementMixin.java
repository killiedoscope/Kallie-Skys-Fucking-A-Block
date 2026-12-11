package dev.ksfab.core.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.ksfab.core.advancements.CompanyAdvancements;
import dev.ksfab.core.mutations.AeronauticalEngineer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Zombie;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Mob.class)
abstract class AviationAdvancementMixin {
    @WrapOperation(method = "doHurtTarget", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/LivingEntity;knockback(DDD)V"))
    private void ksfab$awardLaunch(LivingEntity target, double strength, double x, double z, Operation<Void> original) {
        var before = target.getDeltaMovement();
        original.call(target, strength, x, z);
        if ((Object) this instanceof Zombie zombie && AeronauticalEngineer.hasMutation(zombie)
                && target instanceof ServerPlayer player && !before.equals(player.getDeltaMovement())) {
            CompanyAdvancements.award(player, "unscheduled_aviation");
        }
    }
}
