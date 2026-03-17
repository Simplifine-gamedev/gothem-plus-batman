package com.batman.mod;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.BooleanProperty;
import net.minecraft.util.ActionResult;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

public class BatSignalBlock extends Block {
    public static final BooleanProperty ACTIVE = BooleanProperty.of("active");

    public BatSignalBlock(Settings settings) {
        super(settings);
        setDefaultState(getDefaultState().with(ACTIVE, false));
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(ACTIVE);
    }

    @Override
    public ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, BlockHitResult hit) {
        boolean newActive = !state.get(ACTIVE);

        if (!world.isClient) {
            world.setBlockState(pos, state.with(ACTIVE, newActive));

            // Play sound
            if (newActive) {
                world.playSound(null, pos, SoundEvents.BLOCK_BEACON_ACTIVATE, SoundCategory.BLOCKS, 1.0f, 1.0f);
            } else {
                world.playSound(null, pos, SoundEvents.BLOCK_BEACON_DEACTIVATE, SoundCategory.BLOCKS, 1.0f, 1.0f);
            }
        } else {
            // Client-side: register/unregister with renderer
            if (newActive) {
                BatSignalRenderer.addSignal(pos);
            } else {
                BatSignalRenderer.removeSignal(pos);
            }
        }
        return ActionResult.SUCCESS;
    }

    @Override
    public int getOpacity(BlockState state, net.minecraft.world.BlockView world, BlockPos pos) {
        return state.get(ACTIVE) ? 15 : 0;
    }
}
