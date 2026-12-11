package dev.ksfab.core.coffee;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Containers;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;

final class CoffeeBlock extends BaseEntityBlock {
    private static final MapCodec<CoffeeBlock> CODEC = simpleCodec(CoffeeBlock::new);

    CoffeeBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<CoffeeBlock> codec() {
        return CODEC;
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new CoffeeMachine(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null : createTickerHelper(type, Coffee.MACHINE_ENTITY.get(),
                (world, pos, block, machine) -> machine.tick());
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack item, BlockState state, Level level, BlockPos pos,
                                              Player player, InteractionHand hand, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof CoffeeMachine machine)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (item.is(Items.WATER_BUCKET)) {
            if (!level.isClientSide()) {
                var water = new FluidStack(Fluids.WATER, 1000);
                if (machine.water.fill(water, FluidAction.SIMULATE) == 1000) {
                    machine.water.fill(water, FluidAction.EXECUTE);
                    player.setItemInHand(hand, ItemUtils.createFilledResult(item, player, new ItemStack(Items.BUCKET)));
                }
            }
        } else if (item.is(Coffee.GROUND.get()) || item.is(Coffee.EMPTY_POT.get())) {
            if (!level.isClientSide()) {
                item.consume(machine.insert(item, false), player);
            }
        } else {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide());
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide() && level.getBlockEntity(pos) instanceof CoffeeMachine machine) {
            player.openMenu(new SimpleMenuProvider((id, inventory, owner) -> new CoffeeMenu(id, inventory, machine),
                    state.getBlock().getName()));
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    @Override
    protected void onRemove(BlockState old, Level level, BlockPos pos, BlockState next, boolean moving) {
        if (!level.isClientSide() && !old.is(next.getBlock()) && level.getBlockEntity(pos) instanceof CoffeeMachine machine) {
            for (int slot = 0; slot < machine.items.getSlots(); slot++) {
                Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(),
                        machine.items.extractItem(slot, 64, false));
            }
        }
        super.onRemove(old, level, pos, next, moving);
    }
}
