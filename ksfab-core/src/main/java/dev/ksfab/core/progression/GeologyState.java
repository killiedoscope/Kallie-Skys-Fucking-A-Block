package dev.ksfab.core.progression;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

final class GeologyState extends SavedData {
    private static final Factory<GeologyState> FACTORY = new Factory<>(GeologyState::new, GeologyState::load, null);
    private final Set<UUID> renewableStone = new HashSet<>();

    static GeologyState get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(FACTORY, "ksfab_geology");
    }

    boolean hasMilestone(UUID player) {
        return renewableStone.contains(player);
    }

    void setMilestone(UUID player, boolean complete) {
        if (complete ? renewableStone.add(player) : renewableStone.remove(player)) {
            setDirty();
        }
    }

    private static GeologyState load(CompoundTag data, HolderLookup.Provider registries) {
        GeologyState state = new GeologyState();
        for (Tag entry : data.getList("renewable_stone", Tag.TAG_INT_ARRAY)) {
            try {
                state.renewableStone.add(NbtUtils.loadUUID(entry));
            } catch (IllegalArgumentException ignored) {
                // Ignore malformed UUID entries.
            }
        }
        return state;
    }

    @Override
    public CompoundTag save(CompoundTag data, HolderLookup.Provider registries) {
        data.putInt("version", 1);
        ListTag entries = new ListTag();
        renewableStone.forEach(uuid -> entries.add(NbtUtils.createUUID(uuid)));
        data.put("renewable_stone", entries);
        return data;
    }
}
