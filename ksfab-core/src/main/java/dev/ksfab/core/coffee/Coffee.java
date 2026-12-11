package dev.ksfab.core.coffee;

import dev.ksfab.core.statistics.EmployeeStatistics;
import dev.ksfab.core.KSFABCore;
import dev.ksfab.core.advancements.CompanyAdvancements;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.flag.FeatureFlags;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class Coffee {
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(KSFABCore.ID);
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(KSFABCore.ID);
    private static final DeferredRegister<BlockEntityType<?>> ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, KSFABCore.ID);
    private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(Registries.MENU, KSFABCore.ID);
    public static final DeferredHolder<MenuType<?>, MenuType<CoffeeMenu>> MENU =
            MENUS.register("coffee_machine", () -> new MenuType<>(CoffeeMenu::new, FeatureFlags.DEFAULT_FLAGS));
    private static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, KSFABCore.ID);
    private static final DeferredRegister<MobEffect> EFFECTS = DeferredRegister.create(Registries.MOB_EFFECT, KSFABCore.ID);

    public static final int WATER_CAPACITY = 4000;
    public static final int ENERGY_CAPACITY = 20000;
    public static final ModConfigSpec SPEC;
    static final ModConfigSpec.IntValue BREW_TICKS;
    static final ModConfigSpec.IntValue BREW_ENERGY;
    static final ModConfigSpec.IntValue BREW_WATER;

    public static final net.neoforged.neoforge.registries.DeferredHolder<MobEffect, MobEffect> CAFFEINATED =
            EFFECTS.register("caffeinated", () -> new Caffeinated()
                    .addAttributeModifier(Attributes.MOVEMENT_SPEED, id("coffee_speed"), 0.15, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL)
                    .addAttributeModifier(Attributes.BLOCK_BREAK_SPEED, id("coffee_mining"), 0.20, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
    static final net.neoforged.neoforge.registries.DeferredItem<Item> BEANS = ITEMS.registerSimpleItem("coffee_beans");
    static final net.neoforged.neoforge.registries.DeferredItem<Item> ROASTED = ITEMS.registerSimpleItem("roasted_coffee_beans");
    static final net.neoforged.neoforge.registries.DeferredItem<Item> GROUND = ITEMS.registerSimpleItem("ground_coffee");
    static final net.neoforged.neoforge.registries.DeferredItem<Item> EMPTY_POT = ITEMS.registerSimpleItem("empty_coffee_pot");
    static final net.neoforged.neoforge.registries.DeferredItem<Item> FRESH_POT = ITEMS.register("fresh_pot", FreshPot::new);
    static final net.neoforged.neoforge.registries.DeferredBlock<CoffeeBlock> MACHINE = BLOCKS.register("coffee_machine",
            () -> new CoffeeBlock(BlockBehaviour.Properties.of().strength(3.5F).requiresCorrectToolForDrops()));
    static final net.neoforged.neoforge.registries.DeferredHolder<BlockEntityType<?>, BlockEntityType<CoffeeMachine>> MACHINE_ENTITY =
            ENTITIES.register("coffee_machine", () -> BlockEntityType.Builder.of(CoffeeMachine::new, MACHINE.get()).build(null));

    static {
        var machineItem = ITEMS.registerSimpleBlockItem(MACHINE);
        TABS.register("coffee", () -> CreativeModeTab.builder()
                .title(Component.translatable("itemGroup.ksfab_core.coffee"))
                .icon(FRESH_POT::toStack)
                .displayItems((parameters, output) -> {
                    output.accept(BEANS.get());
                    output.accept(ROASTED.get());
                    output.accept(GROUND.get());
                    output.accept(EMPTY_POT.get());
                    output.accept(FRESH_POT.get());
                    output.accept(machineItem.get());
                }).build());
        var builder = new ModConfigSpec.Builder();
        BREW_TICKS = builder.defineInRange("brewTicks", 100, 1, 1200);
        BREW_ENERGY = builder.defineInRange("brewEnergy", 1000, 1, ENERGY_CAPACITY);
        BREW_WATER = builder.defineInRange("brewWater", 250, 1, WATER_CAPACITY);
        SPEC = builder.build();
    }

    private Coffee() {}

    public static void register(IEventBus bus) {
        BLOCKS.register(bus);
        ENTITIES.register(bus);
        EFFECTS.register(bus);
        MENUS.register(bus);
        TABS.register(bus);
        ITEMS.register(bus);
        bus.addListener(Coffee::capabilities);
    }

    private static void capabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, MACHINE_ENTITY.get(), (machine, side) -> machine.items);
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, MACHINE_ENTITY.get(), (machine, side) -> machine.water);
        event.registerBlockEntity(Capabilities.EnergyStorage.BLOCK, MACHINE_ENTITY.get(), (machine, side) -> machine.energy);
    }

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(KSFABCore.ID, path);
    }

    private static final class Caffeinated extends MobEffect {
        Caffeinated() {
            super(MobEffectCategory.BENEFICIAL, 0xba7d47);
        }
    }

    private static final class FreshPot extends Item {
        FreshPot() {
            super(new Properties().stacksTo(1).food(new FoodProperties.Builder().alwaysEdible()
                    .effect(() -> new MobEffectInstance(CAFFEINATED, 1200), 1).build()));
        }

        @Override
        public UseAnim getUseAnimation(ItemStack stack) {
            return UseAnim.DRINK;
        }

        @Override
        public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
            ItemStack remainder = super.finishUsingItem(stack, level, entity);
            if (entity instanceof ServerPlayer player) {
                CompanyAdvancements.award(player, "fresh_pot");
                EmployeeStatistics.increment(player, EmployeeStatistics.Counter.COFFEES_CONSUMED);
            }
            return remainder.isEmpty() ? new ItemStack(EMPTY_POT.get()) : remainder;
        }
    }
}
