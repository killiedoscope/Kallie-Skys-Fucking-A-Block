package dev.ksfab.core.progression;

import dev.ksfab.core.events.NightmareDirector;
import dev.ksfab.core.KSFABCore;
import dev.ksfab.core.advancements.CompanyAdvancements;
import dev.ksfab.core.administration.Audit;
import dev.ksfab.core.islands.IslandOwnership;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.level.BlockEvent;

public final class Geology {
    private static final ResourceLocation PEBBLE = ResourceLocation.fromNamespaceAndPath("exdeorum", "stone_pebble");
    private static final TagKey<EntityType<?>> SOURCES = TagKey.create(Registries.ENTITY_TYPE,
            ResourceLocation.fromNamespaceAndPath(KSFABCore.ID, "pebble_sources"));
    private static final Map<ServerLevel, Map<BlockPos, Formation>> FORMATIONS = new WeakHashMap<>();
    private static final Map<ServerLevel, Map<UUID, Mining>> FIRST_MINES = new WeakHashMap<>();
    private static final int MAX_FORMATIONS = 2048;
    private static final int PROOF_TICKS = 1200;

    public static final ModConfigSpec SPEC;
    private static final ModConfigSpec.IntValue PEBBLE_COUNT;

    static {
        var builder = new ModConfigSpec.Builder();
        PEBBLE_COUNT = builder.defineInRange("pebblesPerKill", 2, 0, 16);
        SPEC = builder.build();
    }

    private Geology() {}
    public static boolean hasRenewableStone(ServerPlayer player) {
        return GeologyState.get(player.serverLevel().getServer()).hasMilestone(player.getUUID());
    }

    public static void register() {
        var bus = NeoForge.EVENT_BUS;
        bus.addListener(Geology::commands);
        if (ModList.get().isLoaded("exdeorum")) {
            bus.addListener(Geology::onDrop);
            bus.addListener(EventPriority.LOWEST, Geology::onFormation);
            bus.addListener(EventPriority.LOWEST, Geology::onMine);
            bus.addListener(EventPriority.LOWEST, Geology::onPlacement);
        }
    }

    private static void onDrop(LivingDropsEvent event) {
        var entity = event.getEntity();
        if (!(entity.level() instanceof ServerLevel level) || !entity.getType().is(SOURCES)) {
            return;
        }
        if (event.getSource().getEntity() instanceof ServerPlayer player) {
            CompanyAdvancements.award(player, "geological_disagreement");
        }
        UUID owner = IslandOwnership.ownerAt(level, entity.blockPosition());
        if (owner == null && event.getSource().getEntity() instanceof ServerPlayer player) {
            owner = player.getUUID();
        }
        if (owner == null || GeologyState.get(level.getServer()).hasMilestone(owner)) {
            return;
        }
        int count = NightmareDirector.pebbleYield(level.getServer(), owner, PEBBLE_COUNT.get());
        BuiltInRegistries.ITEM.getOptional(PEBBLE).filter(item -> count > 0).ifPresent(item ->
                event.getDrops().add(new ItemEntity(level, entity.getX(), entity.getY(), entity.getZ(), new ItemStack(item, count))));
    }

    private static void onFormation(BlockEvent.FluidPlaceBlockEvent event) {
        if (!(event.getLevel() instanceof ServerLevel level) || !event.getNewState().is(Blocks.COBBLESTONE)) {
            return;
        }
        UUID owner = IslandOwnership.ownerAt(level, event.getPos());
        if (owner == null || GeologyState.get(level.getServer()).hasMilestone(owner)) {
            return;
        }
        var formations = FORMATIONS.computeIfAbsent(level, ignored -> new LinkedHashMap<>());
        formations.put(event.getPos().immutable(), new Formation(owner, level.getGameTime()));
        if (formations.size() > MAX_FORMATIONS) {
            formations.remove(formations.keySet().iterator().next());
        }
    }

    private static void onPlacement(BlockEvent.EntityPlaceEvent event) {
        if (event.getLevel() instanceof ServerLevel level && FORMATIONS.containsKey(level)) {
            FORMATIONS.get(level).remove(event.getPos());
        }
    }

    private static void onMine(BlockEvent.BreakEvent event) {
        if (!(event.getPlayer() instanceof ServerPlayer player) || player.isCreative()
                || !event.getState().is(Blocks.COBBLESTONE) || !player.hasCorrectToolForDrops(event.getState())) {
            return;
        }
        ServerLevel level = player.serverLevel();
        var formations = FORMATIONS.get(level);
        if (formations == null) {
            return;
        }
        Formation formation = formations.get(event.getPos());
        long now = level.getGameTime();
        UUID id = player.getUUID();
        if (formation == null || now - formation.tick > PROOF_TICKS || !formation.owner.equals(id)
                || !id.equals(IslandOwnership.ownerAt(level, event.getPos()))) {
            return;
        }
        formations.remove(event.getPos());
        var first = FIRST_MINES.computeIfAbsent(level, ignored -> new LinkedHashMap<>());
        Mining previous = first.put(id, new Mining(event.getPos().immutable(), now));
        if (first.size() > MAX_FORMATIONS) {
            first.remove(first.keySet().iterator().next());
        }
        if (previous != null && previous.pos.equals(event.getPos()) && previous.tick < formation.tick
                && now - previous.tick <= PROOF_TICKS) {
            first.remove(id);
            GeologyState.get(level.getServer()).setMilestone(id, true);
            CompanyAdvancements.award(player, "geological_independence");
            player.sendSystemMessage(Component.literal("Geological Independence. The deceased have been relieved of their mining duties."));
        }
    }

    private static void commands(RegisterCommandsEvent event) {
        var progression = Commands.literal("progression");
        for (String action : new String[]{"inspect", "grant", "reset"}) {
            progression.then(Commands.literal(action).then(Commands.argument("player", EntityArgument.player())
                    .then(Commands.literal("renewable_stone").executes(context -> {
                        ServerPlayer player = EntityArgument.getPlayer(context, "player");
                        GeologyState state = GeologyState.get(context.getSource().getServer());
                        if (!action.equals("inspect")) {
                            boolean previous = state.hasMilestone(player.getUUID());
                            boolean complete = action.equals("grant");
                            state.setMilestone(player.getUUID(), complete);
                            Audit.log(context.getSource(), player.getUUID(), "progression.renewable_stone",
                                    Boolean.toString(previous), Boolean.toString(complete));
                        }
                        context.getSource().sendSuccess(() -> Component.literal(player.getGameProfile().getName()
                                + " renewable stone: " + state.hasMilestone(player.getUUID())), false);
                        return 1;
                    }))));
        }
        event.getDispatcher().register(Commands.literal("ksfab").requires(source -> source.hasPermission(2)).then(progression));
    }

    private record Formation(UUID owner, long tick) {}
    private record Mining(BlockPos pos, long tick) {}
}
