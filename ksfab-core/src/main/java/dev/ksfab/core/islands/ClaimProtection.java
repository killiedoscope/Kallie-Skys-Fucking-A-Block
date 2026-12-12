package dev.ksfab.core.islands;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import xaero.pac.common.server.api.OpenPACServerAPI;

final class ClaimProtection {
    private ClaimProtection() {}

    static boolean isUnclaimed(ServerLevel level, BlockPos pos) {
        var api = OpenPACServerAPI.get(level.getServer());
        return api != null && api.getServerClaimsManager().get(level.dimension().location(), pos) == null;
    }
}
