package dev.ksfab.core.coffee;

import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.ItemStackHandler;
import net.neoforged.neoforge.items.SlotItemHandler;

public final class CoffeeMenu extends AbstractContainerMenu {
    private static final int MACHINE_SLOTS = 3;
    private static final int INVENTORY_END = MACHINE_SLOTS + 36;
    private final CoffeeMachine machine;
    private final ContainerData data;

    CoffeeMenu(int id, Inventory playerInventory) {
        this(id, playerInventory, null);
    }

    CoffeeMenu(int id, Inventory playerInventory, CoffeeMachine machine) {
        super(Coffee.MENU.get(), id);
        this.machine = machine;
        ItemStackHandler items = machine == null ? new ItemStackHandler(MACHINE_SLOTS) : machine.items;
        data = machine == null ? new SimpleContainerData(3) : new ContainerData() {
            @Override
            public int get(int index) {
                return switch (index) {
                    case 0 -> machine.energy.getEnergyStored();
                    case 1 -> machine.water.getFluidAmount();
                    case 2 -> machine.brewPercent();
                    default -> 0;
                };
            }

            @Override
            public void set(int index, int value) {
                // These values are supplied by the server's machine.
            }

            @Override
            public int getCount() {
                return 3;
            }
        };
        addSlot(new MachineSlot(items, 0, 21, 33) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return stack.is(Coffee.GROUND.get());
            }
        });
        addSlot(new MachineSlot(items, 1, 67, 33) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return stack.is(Coffee.EMPTY_POT.get());
            }
        });
        addSlot(new MachineSlot(items, 2, 139, 33) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return false;
            }
        });
        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 9; column++) {
                addSlot(new Slot(playerInventory, 9 + row * 9 + column, 8 + column * 18, 105 + row * 18));
            }
        }
        for (int column = 0; column < 9; column++) {
            addSlot(new Slot(playerInventory, column, 8 + column * 18, 163));
        }
        addDataSlots(data);
    }

    private class MachineSlot extends SlotItemHandler {
        MachineSlot(ItemStackHandler items, int slot, int x, int y) {
            super(items, slot, x, y);
        }

        @Override
        public void setChanged() {
            super.setChanged();
            if (machine != null) {
                machine.setChanged();
            }
        }
    }

    @Override
    public boolean stillValid(Player player) {
        return machine == null || (!machine.isRemoved()
                && player.level().getBlockEntity(machine.getBlockPos()) == machine
                && player.distanceToSqr(machine.getBlockPos().getCenter()) <= 64);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        ItemStack stack = slot.getItem();
        if (stack.isEmpty()) {
            return ItemStack.EMPTY;
        }
        ItemStack original = stack.copy();
        if (index < MACHINE_SLOTS) {
            if (!moveItemStackTo(stack, MACHINE_SLOTS, INVENTORY_END, true)) {
                return ItemStack.EMPTY;
            }
            slot.onQuickCraft(stack, original);
        } else if (!moveItemStackTo(stack, 0, 2, false)) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        slot.onTake(player, stack);
        return original;
    }

    public int energy() {
        return data.get(0);
    }

    public int water() {
        return data.get(1);
    }

    public int progress() {
        return data.get(2);
    }
}
