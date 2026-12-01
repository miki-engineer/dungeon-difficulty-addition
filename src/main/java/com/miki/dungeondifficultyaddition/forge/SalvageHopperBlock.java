package com.miki.dungeondifficultyaddition.forge;

import com.mojang.serialization.MapCodec;
import net.minecraft.block.Block;
import net.minecraft.block.BlockRenderType;
import net.minecraft.block.BlockState;
import net.minecraft.block.BlockWithEntity;
import net.minecraft.block.ShapeContext;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.BlockEntityTicker;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.util.ActionResult;
import net.minecraft.util.ItemScatterer;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;

/** A hopper without its spout: placed on an anvil, it feeds levelled gear onto it for salvage. */
public final class SalvageHopperBlock extends BlockWithEntity {
    public static final MapCodec<SalvageHopperBlock> CODEC = createCodec(SalvageHopperBlock::new);
    // The vanilla hopper's bowl and middle section; the spout below is left out.
    private static final VoxelShape SHAPE = VoxelShapes.union(
            Block.createCuboidShape(0, 10, 0, 16, 16, 16),
            Block.createCuboidShape(4, 4, 4, 12, 10, 12));

    public SalvageHopperBlock(Settings settings) {
        super(settings);
    }

    @Override protected MapCodec<? extends BlockWithEntity> getCodec() { return CODEC; }

    @Override protected BlockRenderType getRenderType(BlockState state) { return BlockRenderType.MODEL; }

    @Override protected VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return SHAPE;
    }

    @Override public BlockEntity createBlockEntity(BlockPos pos, BlockState state) {
        return new SalvageHopperBlockEntity(pos, state);
    }

    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(World world, BlockState state, BlockEntityType<T> type) {
        return world.isClient ? null : validateTicker(type, RunicForge.SALVAGE_HOPPER_ENTITY.get(), SalvageHopperBlockEntity::serverTick);
    }

    @Override protected ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, BlockHitResult hit) {
        if (!world.isClient && world.getBlockEntity(pos) instanceof SalvageHopperBlockEntity hopper) {
            player.openHandledScreen(hopper);
        }
        return ActionResult.success(world.isClient);
    }

    @Override protected void onStateReplaced(BlockState state, World world, BlockPos pos, BlockState newState, boolean moved) {
        ItemScatterer.onStateReplaced(state, newState, world, pos);
        super.onStateReplaced(state, world, pos, newState, moved);
    }

    @Override protected boolean hasComparatorOutput(BlockState state) { return true; }

    @Override protected int getComparatorOutput(BlockState state, World world, BlockPos pos) {
        return ScreenHandler.calculateComparatorOutput(world.getBlockEntity(pos));
    }
}
