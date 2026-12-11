package dev.ksfab.core.mixin.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.ksfab.core.client.DifficultyWidgets;
import dev.ksfab.core.difficulty.InitialDifficulty;
import dev.ksfab.core.difficulty.Tier;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.screens.worldselection.CreateWorldScreen;
import net.minecraft.client.gui.screens.worldselection.WorldCreationUiState;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Difficulty;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "net.minecraft.client.gui.screens.worldselection.CreateWorldScreen$GameTab")
abstract class WorldCreationGameTabMixin {
    @WrapOperation(method = "<init>", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/components/CycleButton$Builder;create(IIII"
                    + "Lnet/minecraft/network/chat/Component;Lnet/minecraft/client/gui/components/CycleButton$OnValueChange;)"
                    + "Lnet/minecraft/client/gui/components/CycleButton;", ordinal = 1))
    private CycleButton<Tier> ksfab$createTierButton(CycleButton.Builder<Difficulty> builder, int x, int y,
                                                    int width, int height, Component caption,
                                                    CycleButton.OnValueChange<Difficulty> onChange,
                                                    Operation<CycleButton<Difficulty>> original,
                                                    @Local(argsOnly = true) CreateWorldScreen screen) {
        var selection = (InitialDifficulty) screen.getUiState();
        return DifficultyWidgets.builder(selection.ksfab$initialTier())
                .create(x, y, width, height, caption, (button, tier) -> selection.ksfab$initialTier(tier));
    }

    @Inject(method = "lambda$new$5", at = @At("HEAD"), cancellable = true)
    private void ksfab$refreshTier(CycleButton<Tier> button, WorldCreationUiState state, CallbackInfo callback) {
        button.setValue(((InitialDifficulty) state).ksfab$initialTier());
        button.active = !state.isDebug();
        callback.cancel();
    }
}
