package dev.ksfab.core.mutations;

import dev.ksfab.core.events.NightmareDirector;
import dev.ksfab.core.configuration.MutationConfig;
import dev.ksfab.core.islands.IslandOwnership;
import dev.ksfab.core.difficulty.Tier;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.enchantment.Enchantments;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;

public final class AeronauticalEngineer {
    private static final String MUTATION = "ksfab_core:aeronautical_engineer_v1";
    private static final String ROLLED = "ksfab_core:aeronautical_roll_v1";

    private AeronauticalEngineer() {}

    public static void onJoin(EntityJoinLevelEvent event) {
        if (!(event.getLevel() instanceof ServerLevel level)) {
            return;
        }
        if (event.getEntity() instanceof ItemEntity item && isIssuedWeapon(item.getItem())) {
            event.setCanceled(true);
            return;
        }
        if (!(event.getEntity() instanceof Zombie zombie) || zombie.getType() != EntityType.ZOMBIE) {
            return;
        }
        if (hasMutation(zombie)) {
            if (!isIssuedWeapon(zombie.getMainHandItem())) {
                equip(zombie);
            }
            return;
        }
        if (event.loadedFromDisk() || zombie.getSpawnType() != MobSpawnType.NATURAL
                || zombie.getPersistentData().getBoolean(ROLLED)) {
            return;
        }
        zombie.getPersistentData().putBoolean(ROLLED, true);
        Tier tier = IslandOwnership.tierAt(level, zombie.blockPosition());
        if (zombie.getRandom().nextDouble() < MutationConfig.aviationChance(tier) * NightmareDirector.mutationMultiplier(level, zombie.blockPosition(), true)) {
            assign(zombie);
        }
    }

    public static boolean hasMutation(Zombie zombie) {
        return zombie.getPersistentData().getBoolean(MUTATION);
    }

    public static void assign(Zombie zombie) {
        zombie.getPersistentData().putBoolean(MUTATION, true);
        if (!isIssuedWeapon(zombie.getMainHandItem())) {
            equip(zombie);
        }
    }

    public static void removeIssuedDrops(LivingDropsEvent event) {
        if (event.getEntity() instanceof Zombie zombie && hasMutation(zombie)) {
            event.getDrops().removeIf(drop -> isIssuedWeapon(drop.getItem()));
        }
    }

    private static void equip(Zombie zombie) {
        ItemStack stick = new ItemStack(Items.STICK);
        CompoundTag marker = new CompoundTag();
        marker.putBoolean(MUTATION, true);
        stick.set(DataComponents.CUSTOM_DATA, CustomData.of(marker));
        stick.set(DataComponents.CUSTOM_NAME, Component.literal("Company-Issued Flight Assistance"));
        stick.enchant(zombie.registryAccess().registryOrThrow(Registries.ENCHANTMENT)
                .getHolderOrThrow(Enchantments.KNOCKBACK), 20);
        zombie.setItemSlot(EquipmentSlot.MAINHAND, stick);
        zombie.setDropChance(EquipmentSlot.MAINHAND, 0);
        zombie.setCanPickUpLoot(false);
    }

    private static boolean isIssuedWeapon(ItemStack stack) {
        CustomData marker = stack.get(DataComponents.CUSTOM_DATA);
        return stack.is(Items.STICK) && marker != null && marker.contains(MUTATION);
    }
}
