package dev.ksfab.core.difficulty;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

public final class DifficultyState extends SavedData {
    private static final int VERSION = 1;
    private static final Factory<DifficultyState> FACTORY =
            new Factory<>(DifficultyState::new, DifficultyState::load, null);

    private Tier global = Tier.TOO_YOUNG_TO_DIE;
    private final Map<UUID, Tier> personal = new HashMap<>();

    public static DifficultyState get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(FACTORY, "ksfab_difficulty");
    }

    public boolean isLocked(MinecraftServer server) {
        return server.getWorldData().isHardcore() || server.getWorldData().isDifficultyLocked();
    }

    public Tier global() {
        return global;
    }

    public Tier effective(UUID player) {
        return personal.getOrDefault(player, global);
    }

    public boolean hasOverride(UUID player) {
        return personal.containsKey(player);
    }

    public void setGlobal(Tier tier) {
        global = tier;
        setDirty();
    }

    public void setOverride(UUID player, Tier tier) {
        personal.put(player, tier);
        setDirty();
    }

    public void reset(UUID player) {
        if (personal.remove(player) != null) {
            setDirty();
        }
    }

    private static DifficultyState load(CompoundTag data, HolderLookup.Provider registries) {
        DifficultyState state = new DifficultyState();
        state.global = Tier.parse(data.getString("global")).orElse(Tier.TOO_YOUNG_TO_DIE);
        CompoundTag overrides = data.getCompound("personal");
        for (String key : overrides.getAllKeys()) {
            try {
                UUID player = UUID.fromString(key);
                Tier.parse(overrides.getString(key)).ifPresent(tier -> state.personal.put(player, tier));
            } catch (IllegalArgumentException ignored) {
                // Malformed UUID entries cannot be mapped to a player.
            }
        }
        return state;
    }

    @Override
    public CompoundTag save(CompoundTag data, HolderLookup.Provider registries) {
        data.putInt("version", VERSION);
        data.putString("global", global.id);
        CompoundTag overrides = new CompoundTag();
        personal.forEach((id, tier) -> overrides.putString(id.toString(), tier.id));
        data.put("personal", overrides);
        return data;
    }
}
