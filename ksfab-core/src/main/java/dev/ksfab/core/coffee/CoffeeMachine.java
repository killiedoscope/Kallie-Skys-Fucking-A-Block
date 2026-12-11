package dev.ksfab.core.coffee;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.energy.EnergyStorage;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;
import net.neoforged.neoforge.items.ItemStackHandler;

final class CoffeeMachine extends BlockEntity {
    private static final int GROUND = 0;
    private static final int POTS = 1;
    static final int OUTPUT = 2;
    private int progress;

    final ItemStackHandler items = new ItemStackHandler(3) {
        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return (slot == GROUND && stack.is(Coffee.GROUND.get())) || (slot == POTS && stack.is(Coffee.EMPTY_POT.get()));
        }

        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
        }
    };

    final FluidTank water = new FluidTank(Coffee.WATER_CAPACITY, fluid -> fluid.getFluid() == Fluids.WATER) {
        @Override
        protected void onContentsChanged() {
            setChanged();
        }
    };

    final EnergyStorage energy = new EnergyStorage(Coffee.ENERGY_CAPACITY, 1000, Coffee.ENERGY_CAPACITY) {
        @Override
        public int receiveEnergy(int amount, boolean simulate) {
            int accepted = super.receiveEnergy(amount, simulate);
            if (accepted > 0 && !simulate) {
                setChanged();
            }
            return accepted;
        }

        @Override
        public boolean canExtract() {
            return false;
        }

        @Override
        public int extractEnergy(int amount, boolean simulate) {
            return 0;
        }
    };

    CoffeeMachine(BlockPos pos, BlockState state) {
        super(Coffee.MACHINE_ENTITY.get(), pos, state);
    }

    private void consumeEnergy(int amount) {
        int remainder = energy.getEnergyStored() - amount;
        energy.deserializeNBT(level.registryAccess(), net.minecraft.nbt.IntTag.valueOf(remainder));
    }

    void tick() {
        int energyCost = Coffee.BREW_ENERGY.get();
        int waterCost = Coffee.BREW_WATER.get();
        if (items.getStackInSlot(GROUND).isEmpty() || items.getStackInSlot(POTS).isEmpty()
                || !items.getStackInSlot(OUTPUT).isEmpty() || energy.getEnergyStored() < energyCost
                || water.getFluidAmount() < waterCost) {
            if (progress != 0) {
                progress = 0;
                setChanged();
            }
            return;
        }
        progress++;
        if (progress >= Coffee.BREW_TICKS.get()) {
            items.extractItem(GROUND, 1, false);
            items.extractItem(POTS, 1, false);
            water.drain(waterCost, FluidAction.EXECUTE);
            consumeEnergy(energyCost);
            items.setStackInSlot(OUTPUT, new ItemStack(Coffee.FRESH_POT.get()));
            progress = 0;
        }
        setChanged();
    }

    int insert(ItemStack held, boolean simulate) {
        int slot = held.is(Coffee.GROUND.get()) ? GROUND : POTS;
        return held.getCount() - items.insertItem(slot, held, simulate).getCount();
    }

    int brewPercent() {
        return Math.clamp(progress * 100 / Coffee.BREW_TICKS.get(), 0, 100);
    }

    @Override
    protected void saveAdditional(CompoundTag data, HolderLookup.Provider registries) {
        super.saveAdditional(data, registries);
        data.putInt("version", 1);
        data.put("inventory", items.serializeNBT(registries));
        data.put("water", water.writeToNBT(registries, new CompoundTag()));
        data.put("energy", energy.serializeNBT(registries));
        data.putInt("progress", progress);
    }

    @Override
    protected void loadAdditional(CompoundTag data, HolderLookup.Provider registries) {
        super.loadAdditional(data, registries);
        if (data.contains("inventory")) {
            items.deserializeNBT(registries, data.getCompound("inventory"));
        }
        water.readFromNBT(registries, data.getCompound("water"));
        if (data.contains("energy")) {
            energy.deserializeNBT(registries, data.get("energy"));
        }
        progress = data.getInt("progress");
    }
}
