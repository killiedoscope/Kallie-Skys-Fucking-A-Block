package dev.ksfab.core.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import dev.ksfab.core.vanish.Vanish;
import java.util.List;
import net.minecraft.network.PacketSendListener;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundPlayerInfoUpdatePacket;
import net.minecraft.server.network.ServerCommonPacketListenerImpl;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(ServerCommonPacketListenerImpl.class)
abstract class VanishPacketsMixin {
    @WrapMethod(method = "send(Lnet/minecraft/network/protocol/Packet;Lnet/minecraft/network/PacketSendListener;)V")
    private void ksfab$filterPlayerInfo(Packet<?> packet, PacketSendListener listener, Operation<Void> send) {
        if (packet instanceof ClientboundPlayerInfoUpdatePacket info
                && (Object) this instanceof ServerGamePacketListenerImpl game) {
            var list = game.player.serverLevel().getServer().getPlayerList();
            var entries = info.entries().stream().filter(entry -> {
                var candidate = list.getPlayer(entry.profileId());
                return candidate == null || candidate == game.player || !Vanish.isHidden(candidate);
            }).toList();
            if (entries.size() != info.entries().size()) {
                if (entries.isEmpty()) {
                    return;
                }
                var filtered = new ClientboundPlayerInfoUpdatePacket(info.actions(), List.of());
                ((PlayerInfoEntries) filtered).ksfab$setEntries(entries);
                packet = filtered;
            }
        }
        send.call(packet, listener);
    }
}
