package dev.ksfab.core;

import dev.ksfab.core.statistics.EmployeeRanks;
import dev.ksfab.core.statistics.EmployeeStatistics;
import dev.ksfab.core.events.NightmareDirector;
import dev.ksfab.core.coffee.Coffee;
import dev.ksfab.core.vanish.Vanish;
import dev.ksfab.core.discord.DiscordBridge;
import dev.ksfab.core.combat.HostileScaling;
import dev.ksfab.core.advancements.CompanyAdvancements;
import dev.ksfab.core.administration.Diagnostics;
import dev.ksfab.core.configuration.CombatConfig;
import dev.ksfab.core.configuration.MutationConfig;
import dev.ksfab.core.configuration.PresenceConfig;
import dev.ksfab.core.mutations.AeronauticalEngineer;
import dev.ksfab.core.mutations.Demolitionist;
import dev.ksfab.core.mutations.MutationCommands;
import dev.ksfab.core.difficulty.DifficultyState;
import dev.ksfab.core.difficulty.InitialDifficulty;
import dev.ksfab.core.networking.DifficultyNetwork;
import dev.ksfab.core.islands.IslandOwnership;
import dev.ksfab.core.progression.Geology;
import dev.ksfab.core.death.VoidRecovery;
import dev.ksfab.core.handbook.Handbooks;
import dev.ksfab.core.mail.MailNetwork;
import dev.ksfab.core.mail.ManagementMail;
import dev.ksfab.core.quests.Quests;
import dev.ksfab.core.quests.QuestNetwork;
import net.minecraft.world.Difficulty;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.server.ServerStartingEvent;

@Mod(KSFABCore.ID)
public final class KSFABCore {
    public static final String ID = "ksfab_core";

    public KSFABCore(ModContainer container) {
        container.registerConfig(ModConfig.Type.SERVER, CombatConfig.SPEC);
        container.registerConfig(ModConfig.Type.CLIENT, PresenceConfig.SPEC, "ksfab_core-presence.toml");
        container.registerConfig(ModConfig.Type.SERVER, MutationConfig.SPEC, "ksfab_core-mutations.toml");
        NeoForge.EVENT_BUS.addListener(AeronauticalEngineer::onJoin);
        NeoForge.EVENT_BUS.addListener(Demolitionist::onJoin);
        NeoForge.EVENT_BUS.addListener(Demolitionist::onTick);
        NeoForge.EVENT_BUS.addListener(Demolitionist::onLeave);
        NeoForge.EVENT_BUS.addListener(AeronauticalEngineer::removeIssuedDrops);
        NeoForge.EVENT_BUS.addListener(MutationCommands::register);
        container.getEventBus().addListener(DifficultyNetwork::register);
        container.getEventBus().addListener(dev.ksfab.core.networking.PresenceProfile::register);
        IslandOwnership.register();
        container.registerConfig(ModConfig.Type.SERVER, Geology.SPEC, "ksfab_core-geology.toml");
        Geology.register();
        container.registerConfig(ModConfig.Type.SERVER, VoidRecovery.SPEC, "ksfab_core-void.toml");
        VoidRecovery.register();
        container.registerConfig(ModConfig.Type.SERVER, NightmareDirector.SPEC, "ksfab_core-nightmare.toml");
        NightmareDirector.register();
        Handbooks.register(container.getEventBus());
        Coffee.register(container.getEventBus());
        container.registerConfig(ModConfig.Type.SERVER, Vanish.SPEC, "ksfab_core-vanish.toml");
        Vanish.register();
        container.getEventBus().addListener(dev.ksfab.core.vanish.VanishNetwork::register);
        container.registerConfig(ModConfig.Type.SERVER, DiscordBridge.SPEC, "ksfab_core-discord.toml");
        DiscordBridge.register();
        container.registerConfig(ModConfig.Type.SERVER, Coffee.SPEC, "ksfab_core-coffee.toml");
        container.registerConfig(ModConfig.Type.SERVER, ManagementMail.SPEC, "ksfab_core-mail.toml");
        NeoForge.EVENT_BUS.addListener(ManagementMail::commands);
        container.getEventBus().addListener(MailNetwork::register);
        Quests.register();
        EmployeeStatistics.register();
        container.registerConfig(ModConfig.Type.SERVER, EmployeeRanks.SPEC, "ksfab_core-ranks.toml");
        EmployeeRanks.register();
        CompanyAdvancements.register();
        NeoForge.EVENT_BUS.addListener(Diagnostics::register);
        container.getEventBus().addListener(QuestNetwork::register);
        NeoForge.EVENT_BUS.addListener(DifficultyNetwork::onLogin);
        NeoForge.EVENT_BUS.addListener(KSFABCore::start);
        NeoForge.EVENT_BUS.addListener(HostileScaling::onJoin);
        NeoForge.EVENT_BUS.addListener(HostileScaling::onDamage);
    }

    private static void start(ServerStartingEvent event) {
        var server = event.getServer();
        if (server.getWorldData() instanceof InitialDifficulty selection && selection.ksfab$initialTier() != null) {
            DifficultyState.get(server).setGlobal(selection.ksfab$initialTier());
            selection.ksfab$initialTier(null);
        }
        server.setDifficulty(Difficulty.HARD, true);
    }
}
