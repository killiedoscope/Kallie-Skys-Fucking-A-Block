package dev.ksfab.core.mixin.client;

import dev.ksfab.core.client.DifficultyWidgets;
import dev.ksfab.core.difficulty.Tier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.options.OnlineOptionsScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Difficulty;
import com.mojang.datafixers.util.Unit;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(OnlineOptionsScreen.class)
abstract class OnlineDifficultyMixin {
    @Inject(method = "lambda$options$0", at = @At("HEAD"), cancellable = true)
    private static void ksfab$displayEffectiveTier(Difficulty vanilla, Component label, Unit value,
                                                    CallbackInfoReturnable<Component> callback) {
        var snapshot = DifficultyWidgets.state(Minecraft.getInstance());
        if (snapshot != null) {
            Tier.parse(snapshot.personal()).ifPresent(tier -> callback.setReturnValue(DifficultyWidgets.title(tier)));
        }
    }
}
