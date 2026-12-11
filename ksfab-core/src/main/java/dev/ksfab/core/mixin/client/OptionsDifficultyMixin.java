package dev.ksfab.core.mixin.client;

import dev.ksfab.core.client.DifficultyWidgets;
import dev.ksfab.core.difficulty.Tier;
import dev.ksfab.core.networking.DifficultyNetwork;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.LockIconButton;
import net.minecraft.client.gui.layouts.EqualSpacingLayout;
import net.minecraft.client.gui.layouts.LayoutElement;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(OptionsScreen.class)
abstract class OptionsDifficultyMixin extends Screen {
    @Unique private CycleButton<Tier> ksfab$tierButton;
    @Unique private LockIconButton ksfab$lockButton;

    protected OptionsDifficultyMixin(Component title) {
        super(title);
    }

    @Inject(method = "createOnlineButton", at = @At("HEAD"), cancellable = true)
    private void ksfab$replaceDifficulty(CallbackInfoReturnable<LayoutElement> callback) {
        if (minecraft.level == null || !minecraft.hasSingleplayerServer()) {
            return;
        }

        boolean hardcore = minecraft.level.getLevelData().isHardcore();
        ksfab$lockButton = hardcore ? null : new LockIconButton(0, 0, button -> ksfab$confirmLock());
        int width = ksfab$lockButton == null ? 150 : 150 - ksfab$lockButton.getWidth();
        ksfab$tierButton = DifficultyWidgets.builder(Tier.TOO_YOUNG_TO_DIE)
                .displayOnlyValue()
                .create(0, 0, width, 20, Component.translatable("options.difficulty"),
                        (button, tier) -> PacketDistributor.sendToServer(new DifficultyNetwork.Change(tier.id, false)));
        ksfab$refreshDifficulty();

        if (ksfab$lockButton == null) {
            callback.setReturnValue(ksfab$tierButton);
            return;
        }
        var row = new EqualSpacingLayout(150, 0, EqualSpacingLayout.Orientation.HORIZONTAL);
        row.addChild(ksfab$tierButton);
        row.addChild(ksfab$lockButton);
        callback.setReturnValue(row);
    }

    @Override
    public void tick() {
        super.tick();
        if (ksfab$tierButton != null) {
            ksfab$refreshDifficulty();
        }
    }

    @Unique
    private void ksfab$refreshDifficulty() {
        var snapshot = DifficultyWidgets.state(minecraft);
        ksfab$tierButton.active = snapshot != null && snapshot.editable();
        Tier tier = snapshot == null ? null : Tier.parse(snapshot.global()).orElse(null);
        if (tier == null) {
            ksfab$tierButton.setMessage(Component.translatable("ksfab.difficulty.unavailable"));
        } else {
            ksfab$tierButton.setValue(tier);
        }
        if (ksfab$lockButton != null) {
            ksfab$lockButton.setLocked(snapshot != null && snapshot.locked());
            ksfab$lockButton.active = ksfab$tierButton.active;
        }
    }

    @Unique
    private void ksfab$confirmLock() {
        var snapshot = DifficultyWidgets.state(minecraft);
        if (snapshot == null || !snapshot.editable()) {
            return;
        }
        Tier.parse(snapshot.global()).ifPresent(tier -> minecraft.setScreen(new ConfirmScreen(confirmed -> {
            if (confirmed) {
                PacketDistributor.sendToServer(new DifficultyNetwork.Change(tier.id, true));
            }
            minecraft.setScreen(this);
        }, Component.translatable("difficulty.lock.title"),
                Component.translatable("difficulty.lock.question", DifficultyWidgets.title(tier)))));
    }
}
