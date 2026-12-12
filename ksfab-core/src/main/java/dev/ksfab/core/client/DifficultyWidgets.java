package dev.ksfab.core.client;

import dev.ksfab.core.difficulty.Tier;
import dev.ksfab.core.networking.DifficultyNetwork;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.network.chat.Component;

public final class DifficultyWidgets {
    private DifficultyWidgets() {}

    public static Component title(Tier tier) {
        return Component.literal(tier.title);
    }

    public static CycleButton.Builder<Tier> builder(Tier selected) {
        return CycleButton.builder(DifficultyWidgets::title)
                .withValues(Tier.values())
                .withInitialValue(selected)
                .withTooltip(tier -> Tooltip.create(tier == Tier.NIGHTMARE
                        ? Component.translatable("ksfab.difficulty.nightmare.warning")
                        : Component.translatable("ksfab.difficulty.tooltip", title(tier))));
    }

    public static DifficultyNetwork.Snapshot state(Minecraft minecraft) {
        var listener = minecraft.getConnection();
        return listener == null ? null : DifficultyNetwork.clientState(listener.getConnection());
    }
}
