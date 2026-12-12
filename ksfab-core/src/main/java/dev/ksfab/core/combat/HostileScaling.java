package dev.ksfab.core.combat;

import dev.ksfab.core.KSFABCore;
import dev.ksfab.core.configuration.CombatConfig;
import dev.ksfab.core.islands.IslandOwnership;
import dev.ksfab.core.difficulty.Tier;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

public final class HostileScaling {
    private static final String SNAPSHOT = "ksfab_core:tier_v1";
    private static final ResourceLocation HEALTH = ResourceLocation.fromNamespaceAndPath(KSFABCore.ID, "tier_health");

    private HostileScaling() {}

    public static void onJoin(EntityJoinLevelEvent event) {
        if (!(event.getLevel() instanceof ServerLevel level) || !(event.getEntity() instanceof Mob mob)
                || mob.getType().getCategory() != MobCategory.MONSTER) {
            return;
        }

        AttributeInstance health = mob.getAttribute(Attributes.MAX_HEALTH);
        if (health == null) {
            return;
        }
        String entityId = BuiltInRegistries.ENTITY_TYPE.getKey(mob.getType()).toString();
        if (!CombatConfig.ENABLED.get() || CombatConfig.DENY.get().contains(entityId)
                || (!CombatConfig.ALLOW.get().isEmpty() && !CombatConfig.ALLOW.get().contains(entityId))) {
            health.removeModifier(HEALTH);
            mob.setHealth(Math.min(mob.getHealth(), mob.getMaxHealth()));
            return;
        }

        Tier tier = Tier.parse(mob.getPersistentData().getString(SNAPSHOT)).orElseGet(() -> {
            Tier current = IslandOwnership.tierAt(level, mob.blockPosition());
            mob.getPersistentData().putString(SNAPSHOT, current.id);
            return current;
        });
        if (health.getModifier(HEALTH) == null) {
            float fraction = mob.getHealth() / mob.getMaxHealth();
            health.addPermanentModifier(new AttributeModifier(HEALTH, tier.health - 1,
                    AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
            mob.setHealth(mob.getMaxHealth() * fraction);
        }
    }

    public static void onDamage(LivingIncomingDamageEvent event) {
        if (!(event.getEntity().level() instanceof ServerLevel)
                || !(event.getSource().getEntity() instanceof Mob attacker) || !CombatConfig.ENABLED.get()) {
            return;
        }
        AttributeInstance health = attacker.getAttribute(Attributes.MAX_HEALTH);
        if (health != null && health.getModifier(HEALTH) != null) {
            Tier.parse(attacker.getPersistentData().getString(SNAPSHOT))
                    .ifPresent(tier -> event.setAmount((float) (event.getAmount() * tier.damage)));
        }
    }
}
