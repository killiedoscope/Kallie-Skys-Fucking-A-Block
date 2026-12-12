package dev.ksfab.core.administration;

import com.mojang.logging.LogUtils;
import java.util.UUID;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.server.level.ServerPlayer;

/** Retained with Minecraft's normal log rotation. Call only after validating gameplay input. */
public final class Audit {
    private Audit() {}

    public static void log(CommandSourceStack source, UUID target, String action, String previous, String next) {
        String actor = source.getEntity() instanceof ServerPlayer player ? player.getUUID().toString() : source.getTextName();
        write(actor, target, action, previous, next);
    }

    public static void log(ServerPlayer actor, UUID target, String action, String previous, String next) {
        write(actor.getUUID().toString(), target, action, previous, next);
    }

    private static void write(String actor, UUID target, String action, String previous, String next) {
        LogUtils.getLogger().info("KSFAB audit actor={} target={} action={} previous={} next={} outcome=success",
                actor, target == null ? "world" : target, action, previous, next);
    }
}
