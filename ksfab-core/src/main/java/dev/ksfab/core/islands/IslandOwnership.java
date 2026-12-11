package dev.ksfab.core.islands;

import dev.ksfab.core.difficulty.DifficultyState;
import dev.ksfab.core.difficulty.Tier;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.fml.ModList;

public final class IslandOwnership {
    private static final String SKYBLOCK = "skyblockbuilder";
    private static final String CLAIMS = "openpartiesandclaims";

    private IslandOwnership() {}

    public static void register() {
        if (ModList.get().isLoaded(SKYBLOCK)) {
            SkyblockIslands.register();
        }
    }

    public static UUID ownerAt(ServerLevel level, BlockPos pos) {
        return ModList.get().isLoaded(SKYBLOCK) ? SkyblockIslands.ownerAt(level, pos) : null;
    }

    public static Tier tierAt(ServerLevel level, BlockPos pos) {
        DifficultyState state = DifficultyState.get(level.getServer());
        UUID owner = ownerAt(level, pos);
        return owner == null ? state.global() : state.effective(owner);
    }

    public static boolean canDemolish(ServerLevel level, BlockPos zombie, BlockPos barrier) {
        UUID owner = ownerAt(level, zombie);
        if (owner == null || !owner.equals(ownerAt(level, barrier))) {
            return false;
        }
        return !ModList.get().isLoaded(CLAIMS) || ClaimProtection.isUnclaimed(level, barrier);
    }
}
