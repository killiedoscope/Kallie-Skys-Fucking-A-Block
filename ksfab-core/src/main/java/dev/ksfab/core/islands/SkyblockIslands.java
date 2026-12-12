package dev.ksfab.core.islands;

import de.melanx.skyblockbuilder.config.common.WorldConfig;
import de.melanx.skyblockbuilder.data.SkyblockSavedData;
import de.melanx.skyblockbuilder.data.Team;
import de.melanx.skyblockbuilder.events.SkyblockInvitationEvent;
import de.melanx.skyblockbuilder.events.SkyblockJoinRequestEvent;
import de.melanx.skyblockbuilder.events.SkyblockManageTeamEvent;
import de.melanx.skyblockbuilder.events.SkyblockOpManageEvent;
import de.melanx.skyblockbuilder.util.WorldUtil;
import java.util.HashMap;
import java.util.ArrayDeque;
import java.util.Queue;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;

import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

final class SkyblockIslands {
    private static final Map<MinecraftServer, Queue<UUID>> WAITING = new WeakHashMap<>();
    private static final Map<MinecraftServer, Index> INDEXES = new WeakHashMap<>();
    private static final int CELL = 512;
    private static final int REFRESH_TICKS = 100;

    private SkyblockIslands() {}

    static void register() {
        var bus = NeoForge.EVENT_BUS;
        bus.addListener(SkyblockIslands::onLogin);
        bus.addListener(SkyblockIslands::allocateNext);
        bus.<SkyblockInvitationEvent.Invite>addListener(event -> event.setResult(SkyblockInvitationEvent.Result.DENY));
        bus.<SkyblockInvitationEvent.Accept>addListener(event -> event.setResult(SkyblockInvitationEvent.Result.DENY));
        bus.<SkyblockJoinRequestEvent.SendRequest>addListener(event -> event.setResult(SkyblockJoinRequestEvent.Result.DENY));
        bus.<SkyblockJoinRequestEvent.AcceptRequest>addListener(event -> event.setResult(SkyblockJoinRequestEvent.Result.DENY));
        bus.<SkyblockManageTeamEvent.Leave>addListener(event -> event.setResult(SkyblockManageTeamEvent.Result.DENY));
        bus.<SkyblockOpManageEvent.AddToTeam>addListener(event -> {
            if (!event.getTeam().isSpawn() && (event.getPlayers().size() != 1 || !event.getTeam().isEmpty())) {
                event.setCanceled(true);
            }
        });
    }

    private static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !WorldUtil.isSkyblock(player.serverLevel())) {
            return;
        }
        var server = player.serverLevel().getServer();
        WAITING.computeIfAbsent(server, ignored -> new ArrayDeque<>()).add(player.getUUID());
    }

    private static void allocateNext(ServerTickEvent.Post event) {
        var server = event.getServer();
        var queue = WAITING.get(server);
        if (queue == null || queue.isEmpty()) {
            return;
        }
        ServerPlayer player = server.getPlayerList().getPlayer(queue.remove());
        if (player == null) {
            return;
        }
        var data = SkyblockSavedData.get(player.serverLevel());
        Team team = data.getTeamFromPlayer(player.getUUID());
        if (team != null && !team.isSpawn()) {
            if (team.getPlayers().size() != 1) {
                player.sendSystemMessage(Component.literal("This legacy shared island needs an administrator to resolve ownership."));
            }
            return;
        }
        // UUID-derived names survive player renames. Generation and safe teleportation belong to Skyblock Builder.
        String islandName = player.getUUID().toString();
        Team existing = data.getTeam(islandName);
        if (existing != null) {
            player.sendSystemMessage(Component.literal("An island with your identifier already exists. Contact an administrator."));
            return;
        }
        Team created = data.createTeamAndJoin(islandName, player.getUUID());
        INDEXES.remove(server);
        if (created == null) {
            player.sendSystemMessage(Component.literal("Island allocation failed. Contact an administrator."));
        } else {
            created.setAllowJoinRequest(false);
            data.setDirty();
            WorldUtil.teleportToIsland(player, created);
        }
    }

    static UUID ownerAt(ServerLevel level, BlockPos pos) {
        MinecraftServer server = level.getServer();
        int tick = server.getTickCount();
        Index index = INDEXES.get(server);
        if (index == null || tick - index.tick >= REFRESH_TICKS) {
            index = rebuild(server, tick);
            INDEXES.put(server, index);
        }
        var dimension = index.islands.get(level.dimension());
        if (dimension == null) {
            return null;
        }
        var candidates = dimension.get(cell(Math.floorDiv(pos.getX(), CELL), Math.floorDiv(pos.getZ(), CELL)));
        if (candidates == null) {
            return null;
        }
        UUID owner = null;
        for (Island island : candidates) {
            if (island.contains(pos, index.radius)) {
                if (owner != null) {
                    return null;
                }
                owner = island.owner;
            }
        }
        return owner;
    }

    private static Index rebuild(MinecraftServer server, int tick) {
        int radius = Math.clamp((WorldConfig.islandDistance - 1) / 2, 0, CELL);
        var dimensions = new HashMap<ResourceKey<Level>, Map<Long, java.util.List<Island>>>();
        if (!WorldUtil.isSkyblock(server.overworld())) {
            return new Index(tick, radius, dimensions);
        }
        for (Team team : SkyblockSavedData.get(server.overworld()).getTeams()) {
            if (team.isSpawn() || team.getPlayers().size() != 1 || team.getIsland() == null) {
                continue;
            }
            ServerLevel islandLevel = team.getLevel();
            if (islandLevel == null) {
                continue;
            }
            var island = new Island(team.getPlayers().iterator().next(), team.getIsland().getCenter().immutable());
            var cells = dimensions.computeIfAbsent(islandLevel.dimension(), ignored -> new HashMap<>());
            for (int x = Math.floorDiv(island.center.getX() - radius, CELL); x <= Math.floorDiv(island.center.getX() + radius, CELL); x++) {
                for (int z = Math.floorDiv(island.center.getZ() - radius, CELL); z <= Math.floorDiv(island.center.getZ() + radius, CELL); z++) {
                    cells.computeIfAbsent(cell(x, z), ignored -> new java.util.ArrayList<>()).add(island);
                }
            }
        }
        return new Index(tick, radius, dimensions);
    }

    private static long cell(int x, int z) {
        return ChunkPos.asLong(x, z);
    }

    private record Index(int tick, int radius, Map<ResourceKey<Level>, Map<Long, java.util.List<Island>>> islands) {}

    private record Island(UUID owner, BlockPos center) {
        boolean contains(BlockPos pos, int radius) {
            return Math.abs(center.getX() - pos.getX()) <= radius && Math.abs(center.getZ() - pos.getZ()) <= radius;
        }
    }
}
