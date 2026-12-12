package dev.ksfab.core.advancements;

import dev.ksfab.core.KSFABCore;
import dev.ksfab.core.difficulty.DifficultyState;
import dev.ksfab.core.difficulty.Tier;
import dev.ksfab.core.mutations.AeronauticalEngineer;
import dev.ksfab.core.mutations.Demolitionist;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.monster.Zombie;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

public final class CompanyAdvancements {
    private CompanyAdvancements() {}

    public static void register() {
        var bus = NeoForge.EVENT_BUS;
        bus.addListener(EventPriority.LOWEST, CompanyAdvancements::nearbySpawn);
        bus.<LivingDeathEvent>addListener(event -> {
            if (event.getEntity() instanceof Zombie zombie && AeronauticalEngineer.hasMutation(zombie)
                    && Demolitionist.hasMutation(zombie) && event.getSource().getEntity() instanceof ServerPlayer player) {
                award(player, "hostile_workplace");
            }
        });
        bus.<PlayerEvent.PlayerLoggedInEvent>addListener(event -> {
            if (event.getEntity() instanceof ServerPlayer player) {
                checkNightmare(player);
            }
        });
    }

    public static void checkNightmare(ServerPlayer player) {
        if (DifficultyState.get(player.serverLevel().getServer()).effective(player.getUUID()) == Tier.NIGHTMARE) {
            award(player, "informed_consent");
        }
    }

    private static void nearbySpawn(EntityJoinLevelEvent event) {
        if (!(event.getLevel() instanceof ServerLevel level) || event.loadedFromDisk()
                || !(event.getEntity() instanceof Mob mob) || mob.getSpawnType() != MobSpawnType.NATURAL
                || mob.getType().getCategory() != MobCategory.MONSTER) {
            return;
        }
        if (level.getNearestPlayer(mob.getX(), mob.getY(), mob.getZ(), 8, true) instanceof ServerPlayer player) {
            award(player, "behind_you");
        }
    }

    public static void award(ServerPlayer player, String id) {
        var advancement = player.serverLevel().getServer().getAdvancements()
                .get(ResourceLocation.fromNamespaceAndPath(KSFABCore.ID, id));
        if (advancement != null) {
            player.getAdvancements().award(advancement, "earned");
        }
    }
}
