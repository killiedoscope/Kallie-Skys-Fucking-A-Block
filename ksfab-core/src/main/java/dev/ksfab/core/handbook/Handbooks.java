package dev.ksfab.core.handbook;

import dev.ksfab.core.statistics.EmployeeStatistics;
import com.mojang.logging.LogUtils;
import dev.ksfab.core.KSFABCore;
import dev.ksfab.core.advancements.CompanyAdvancements;
import dev.ksfab.core.administration.Audit;
import dev.ksfab.core.quests.QuestNetwork;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class Handbooks {
    private static final String RECORD = "ksfab_core:handbook_v1";
    private static final String DENIAL_TICK = "ksfab_core:last_handbook_denial";
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(KSFABCore.ID);
    public static final DeferredItem<HandbookItem> HANDBOOK =
            ITEMS.registerItem("employee_handbook", HandbookItem::new, new Item.Properties().stacksTo(1));

    private Handbooks() {}

    public static void register(IEventBus modBus) {
        ITEMS.register(modBus);
        var bus = NeoForge.EVENT_BUS;
        bus.addListener(Handbooks::commands);
        bus.<PlayerEvent.PlayerLoggedInEvent>addListener(event -> {
            if (event.getEntity() instanceof ServerPlayer player) {
                CompoundTag record = record(player);
                if (!record.contains("copy", Tag.TAG_INT)) {
                    issue(player);
                } else {
                    deliver(player, record);
                }
            }
        });
        bus.<PlayerTickEvent.Post>addListener(event -> {
            if (event.getEntity() instanceof ServerPlayer player && player.isAlive() && player.tickCount % 40 == 0) {
                var record = record(player);
                if (record.getBoolean("pending")) {
                    deliver(player, record);
                }
            }
        });
    }

    public static CompoundTag persistent(ServerPlayer player) {
        var all = player.getPersistentData();
        if (!all.contains(Player.PERSISTED_NBT_TAG, Tag.TAG_COMPOUND)) {
            all.put(Player.PERSISTED_NBT_TAG, new CompoundTag());
        }
        return all.getCompound(Player.PERSISTED_NBT_TAG);
    }

    private static CompoundTag record(ServerPlayer player) {
        CompoundTag persistent = persistent(player);
        if (!persistent.contains(RECORD, Tag.TAG_COMPOUND)) {
            persistent.put(RECORD, new CompoundTag());
        }
        return persistent.getCompound(RECORD);
    }

    public static boolean isAuthorized(ServerPlayer player, ItemStack stack) {
        if (!stack.is(HANDBOOK.get())) {
            return false;
        }
        CompoundTag token = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        CompoundTag record = record(player);
        return token.hasUUID("owner") && token.getUUID("owner").equals(player.getUUID())
                && token.hasUUID("serial") && record.hasUUID("serial")
                && token.getUUID("serial").equals(record.getUUID("serial")) && !record.getBoolean("revoked");
    }

    public static boolean hasAuthorized(ServerPlayer player) {
        var inventory = player.getInventory();
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            if (isAuthorized(player, inventory.getItem(slot))) {
                return true;
            }
        }
        return false;
    }

    public static int issueNumber(ServerPlayer player) {
        return record(player).getInt("copy");
    }

    public static int issueReplacement(ServerPlayer player) {
        issue(player);
        CompanyAdvancements.award(player, "misappropriation");
        EmployeeStatistics.increment(player, EmployeeStatistics.Counter.HANDBOOK_REPLACEMENTS);
        return record(player).getInt("copy");
    }

    private static void issue(ServerPlayer player) {
        CompoundTag record = record(player);
        record.putInt("copy", record.getInt("copy") + 1);
        record.putUUID("serial", UUID.randomUUID());
        record.putLong("issued", Instant.now().toEpochMilli());
        record.putBoolean("revoked", false);
        record.putBoolean("pending", true);
        deliver(player, record);
    }

    private static void deliver(ServerPlayer player, CompoundTag record) {
        if (!record.getBoolean("pending") || !player.isAlive() || !record.hasUUID("serial")) {
            return;
        }
        int slot = player.getInventory().getFreeSlot();
        if (slot < 0) {
            return;
        }
        ItemStack item = new ItemStack(HANDBOOK.get());
        CompoundTag token = record.copy();
        token.putUUID("owner", player.getUUID());
        token.remove("pending");
        item.set(DataComponents.CUSTOM_DATA, CustomData.of(token));
        player.getInventory().setItem(slot, item);
        player.getInventory().setChanged();
        record.putBoolean("pending", false);
    }

    private static void commands(RegisterCommandsEvent event) {
        var root = Commands.literal("handbook");
        for (String action : List.of("issue", "inspect", "revoke")) {
            root.then(Commands.literal(action).then(Commands.argument("player", EntityArgument.player()).executes(context -> {
                ServerPlayer player = EntityArgument.getPlayer(context, "player");
                CompoundTag record = record(player);
                String previous = record.getInt("copy") + (record.getBoolean("revoked") ? " revoked" : "");
                switch (action) {
                    case "issue" -> issueReplacement(player);
                    case "revoke" -> {
                        record.putBoolean("revoked", true);
                        record.putBoolean("pending", false);
                    }
                    default -> { }
                }
                if (!action.equals("inspect")) {
                    Audit.log(context.getSource(), player.getUUID(), "handbook." + action, previous,
                            record.getInt("copy") + (record.getBoolean("revoked") ? " revoked" : ""));
                }
                context.getSource().sendSuccess(() -> Component.literal("Handbook copy #" + record.getInt("copy")
                        + (record.getBoolean("pending") ? " pending inventory space" : "")
                        + (record.getBoolean("revoked") ? " revoked" : "")), false);
                return 1;
            })));
        }
        event.getDispatcher().register(Commands.literal("ksfab").requires(source -> source.hasPermission(2)).then(root));
    }

    public static final class HandbookItem extends Item {
        private HandbookItem(Item.Properties properties) {
            super(properties);
        }

        @Override
        public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
            ItemStack stack = player.getItemInHand(hand);
            if (player instanceof ServerPlayer serverPlayer) {
                if (isAuthorized(serverPlayer, stack)) {
                    QuestNetwork.open(serverPlayer);
                } else {
                    player.sendSystemMessage(Component.literal("ACCESS DENIED. You are attempting to access confidential employee documentation. Management has been notified."));
                    long now = level.getGameTime();
                    var data = serverPlayer.getPersistentData();
                    if (!data.contains(DENIAL_TICK) || now - data.getLong(DENIAL_TICK) >= 1200) {
                        data.putLong(DENIAL_TICK, now);
                        LogUtils.getLogger().warn("Rejected handbook access from {}", player.getUUID());
                    }
                }
            }
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
        }

        @Override
        public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
            var data = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
            if (data.contains("copy", Tag.TAG_INT)) {
                lines.add(Component.literal("Copy #%03d".formatted(data.getInt("copy"))));
            }
            lines.add(Component.literal("Company property."));
            lines.add(Component.literal("Employees are required to carry this document at all times for their own convenience, as determined by management."));
        }
    }
}
