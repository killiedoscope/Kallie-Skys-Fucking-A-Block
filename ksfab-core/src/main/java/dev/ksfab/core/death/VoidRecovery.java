package dev.ksfab.core.death;

import dev.ksfab.core.statistics.EmployeeStatistics;
import dev.ksfab.core.events.NightmareDirector;
import dev.ksfab.core.difficulty.DifficultyState;
import dev.ksfab.core.handbook.Handbooks;
import dev.ksfab.core.difficulty.Tier;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.Filterable;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.WrittenBookContent;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

public final class VoidRecovery {
    private static final String PENDING = "ksfab_core:void_recovery_v1";
    private static final String CRAFTED = "ksfab_core:crafted_v1";
    private static final Map<Tier, ModConfigSpec.DoubleValue> LOSS = new EnumMap<>(Tier.class);

    private static final String ARCHIVE = "ksfab_core:void_incidents_v1";
    private static final int ARCHIVE_LIMIT = 24;
    public static final ModConfigSpec SPEC;
    private static final ModConfigSpec.EnumValue<Mode> MODE;

    static {
        var builder = new ModConfigSpec.Builder();
        MODE = builder.defineEnum("mode", Mode.HYBRID);
        double[] defaults = {0.10, 0.15, 0.25, 0.40, 0.55};
        for (Tier tier : Tier.values()) {
            LOSS.put(tier, builder.defineInRange(tier.id, defaults[tier.ordinal()], 0, 1));
        }
        SPEC = builder.build();
    }

    private VoidRecovery() {}

    public static void register() {
        var bus = NeoForge.EVENT_BUS;
        bus.<PlayerEvent.PlayerRespawnEvent>addListener(e -> recover(e.getEntity()));
        bus.<PlayerEvent.PlayerLoggedInEvent>addListener(e -> recover(e.getEntity()));
        bus.<PlayerTickEvent.Post>addListener(e -> {
            if (e.getEntity().tickCount % 60 == 0) {
                recover(e.getEntity());
            }
        });
        bus.addListener(VoidRecovery::onCraft);
    }

    private static void onCraft(PlayerEvent.ItemCraftedEvent event) {
        ItemStack stack = event.getCrafting();
        if (event.getEntity() instanceof ServerPlayer player && stack.getMaxStackSize() == 1) {
            CustomData.update(DataComponents.CUSTOM_DATA, stack,
                    data -> data.putLong(CRAFTED, player.serverLevel().getGameTime()));
        }
    }

    public static void prepare(ServerPlayer player, DamageSource source) {
        EmployeeStatistics.increment(player, EmployeeStatistics.Counter.DEATHS);
        if (!source.is(DamageTypes.FELL_OUT_OF_WORLD) || player.isCreative()) {
            retainHandbook(player);
            return;
        }

        var server = player.serverLevel().getServer();
        Tier tier = DifficultyState.get(server).effective(player.getUUID());
        var inventory = player.getInventory();
        CompoundTag persisted = persistent(player);
        ListTag pending = persisted.getList(PENDING, Tag.TAG_COMPOUND);
        int retained = 0;
        int destroyed = 0;
        StringBuilder losses = new StringBuilder();
        var mode = MODE.get();
        double chance = LOSS.get(tier).get() * NightmareDirector.lossMultiplier(player);
        long now = player.serverLevel().getGameTime();
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            ItemStack stack = inventory.getItem(slot);
            if (stack.isEmpty()) {
                continue;
            }
            int loss = protectedStack(stack) ? 0 : loss(player, stack, mode, chance, now);
            ItemStack survivor = stack.copyWithCount(stack.getCount() - loss);
            if (!survivor.isEmpty()) {
                pending.add(encode(player, survivor, slot));
            }
            retained += survivor.getCount();
            destroyed += loss;
            if (loss > 0) {
                losses.append(loss).append(" x ").append(stack.getHoverName().getString()).append('\n');
            }
            inventory.setItem(slot, ItemStack.EMPTY);
        }
        CompoundTag last = persisted.getCompound("ksfab_core:last_void_incident_v1");
        ListTag archive = persisted.getList(ARCHIVE, Tag.TAG_COMPOUND);
        if (archive.isEmpty() && last.contains("total")) {
            archive.add(last.copy());
        }
        last.putInt("total", Math.min(last.getInt("total"), Integer.MAX_VALUE - 1) + 1);
        last.putInt("retained", retained);
        last.putInt("destroyed", destroyed);
        last.putString("tier", tier.id);
        last.putLong("timestamp", java.time.Instant.now().getEpochSecond());
        persisted.put("ksfab_core:last_void_incident_v1", last);
        archive.add(last.copy());
        if (archive.size() > ARCHIVE_LIMIT) {
            archive.removeFirst();
        }
        persisted.put(ARCHIVE, archive);
        pending.add(encode(player, report(player, tier, retained, destroyed, losses.toString()), -1));
        persisted.put(PENDING, pending);
        inventory.setChanged();
        EmployeeStatistics.increment(player, EmployeeStatistics.Counter.VOID_DEATHS);
        EmployeeStatistics.add(player, EmployeeStatistics.Counter.VOID_ITEMS_DESTROYED, destroyed);
        EmployeeStatistics.increment(player, EmployeeStatistics.Counter.REPORTS_ISSUED);
    }

    public static Map<String, ?> incidentSummary(ServerPlayer player) {
        CompoundTag last = persistent(player).getCompound("ksfab_core:last_void_incident_v1");
        if (!last.contains("total")) {
            return Map.of("total", 0);
        }
        return Map.of("total", last.getInt("total"), "retained", last.getInt("retained"),
                "destroyed", last.getInt("destroyed"), "tier", last.getString("tier"),
                "timestamp", last.getLong("timestamp"));
    }

    public static java.util.List<Incident> archive(ServerPlayer player) {
        CompoundTag data = persistent(player);
        ListTag archive = data.getList(ARCHIVE, Tag.TAG_COMPOUND);
        CompoundTag legacy = data.getCompound("ksfab_core:last_void_incident_v1");
        if (archive.isEmpty() && legacy.contains("total")) {
            return java.util.List.of(incident(legacy));
        }
        var incidents = new java.util.ArrayList<Incident>();
        for (int i = archive.size() - 1; i >= 0; i--) {
            incidents.add(incident(archive.getCompound(i)));
        }
        return incidents;
    }

    private static Incident incident(CompoundTag entry) {
        String tier = Tier.parse(entry.getString("tier")).map(value -> value.title).orElse("Unknown");
        return new Incident(entry.getInt("total"), entry.getLong("timestamp"), entry.getInt("retained"),
                entry.getInt("destroyed"), tier);
    }

    public record Incident(int number, long timestamp, int retained, int destroyed, String difficulty) {}

    private static void retainHandbook(ServerPlayer player) {
        var inventory = player.getInventory();
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            ItemStack stack = inventory.getItem(slot);
            if (Handbooks.isAuthorized(player, stack)) {
                var data = persistent(player);
                var pending = data.getList(PENDING, Tag.TAG_COMPOUND);
                pending.add(encode(player, stack, slot));
                data.put(PENDING, pending);
                inventory.setItem(slot, ItemStack.EMPTY);
                inventory.setChanged();
            }
        }
    }

    private static boolean protectedStack(ItemStack stack) {
        return stack.is(TagKeyHolder.PROTECTED);
    }

    private static int loss(ServerPlayer player, ItemStack stack, Mode mode, double base, long now) {
        if (mode == Mode.CATASTROPHIC) {
            return stack.getCount();
        }
        var custom = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        boolean recent = custom.contains(CRAFTED) && now >= custom.getLong(CRAFTED) && now - custom.getLong(CRAFTED) < 6000;
        double weight = stack.isEnchanted() ? 1.25 : 1.0;
        if (recent) {
            weight *= 1.5;
        }
        double chance = Math.min(1.0, base * weight);
        if (mode == Mode.FULL_SLOT || (mode == Mode.HYBRID && !stack.isStackable())) {
            return player.getRandom().nextDouble() < chance ? stack.getCount() : 0;
        }
        double expected = stack.getCount() * chance;
        int whole = (int) expected;
        return whole + (player.getRandom().nextDouble() < expected - whole ? 1 : 0);
    }

    private static CompoundTag encode(ServerPlayer player, ItemStack stack, int slot) {
        CompoundTag item = new CompoundTag();
        item.putInt("slot", slot);
        item.put("stack", stack.save(player.registryAccess()));
        return item;
    }

    private static ItemStack report(ServerPlayer player, Tier tier, int retained, int destroyed, String losses) {
        ItemStack book = new ItemStack(Items.WRITTEN_BOOK);
        String summary = "Employee: " + player.getGameProfile().getName() + "\nTier: " + tier.title
                + "\nLoss mode: " + MODE.get().name() + "\nUnits retained: " + retained
                + "\nUnits destroyed: " + destroyed;
        var pages = new java.util.ArrayList<Filterable<Component>>();
        pages.add(Filterable.passThrough(Component.literal(summary)));
        for (int start = 0; start < losses.length() && pages.size() < 40; start += 220) {
            pages.add(Filterable.passThrough(Component.literal(losses.substring(start, Math.min(start + 220, losses.length())))));
        }
        book.set(DataComponents.WRITTEN_BOOK_CONTENT, new WrittenBookContent(Filterable.passThrough("Void Incident Report"),
                "KSFAB Risk Management", 0, List.copyOf(pages), true));
        return book;
    }

    private static void recover(Player entity) {
        if (!(entity instanceof ServerPlayer player) || !player.isAlive()) {
            return;
        }
        var persistent = player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        if (!persistent.contains(PENDING, Tag.TAG_LIST)) {
            return;
        }
        ListTag pending = persistent.getList(PENDING, Tag.TAG_COMPOUND);
        var inventory = player.getInventory();
        for (int i = 0; i < pending.size();) {
            CompoundTag entry = pending.getCompound(i);
            var parsed = ItemStack.parse(player.registryAccess(), entry.get("stack"));
            if (parsed.isEmpty()) {
                i++;
                continue;
            }
            ItemStack stack = parsed.get();
            int slot = entry.getInt("slot");
            if (slot >= 0 && slot < inventory.getContainerSize() && inventory.getItem(slot).isEmpty()) {
                inventory.setItem(slot, stack);
                pending.remove(i);
                continue;
            }
            inventory.add(stack);
            if (stack.isEmpty()) {
                pending.remove(i);
            } else {
                entry.put("stack", stack.save(player.registryAccess()));
                i++;
            }
        }
        if (pending.isEmpty()) {
            persistent.remove(PENDING);
        }
        inventory.setChanged();
    }

    private static CompoundTag persistent(ServerPlayer player) {
        CompoundTag all = player.getPersistentData();
        if (!all.contains(Player.PERSISTED_NBT_TAG, Tag.TAG_COMPOUND)) {
            all.put(Player.PERSISTED_NBT_TAG, new CompoundTag());
        }
        return all.getCompound(Player.PERSISTED_NBT_TAG);
    }

    private enum Mode { PARTIAL_STACK, FULL_SLOT, HYBRID, CATASTROPHIC }

    private static final class TagKeyHolder {
        static final net.minecraft.tags.TagKey<net.minecraft.world.item.Item> PROTECTED = net.minecraft.tags.TagKey.create(
                net.minecraft.core.registries.Registries.ITEM,
                net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("ksfab_core", "void_protected"));
    }
}
