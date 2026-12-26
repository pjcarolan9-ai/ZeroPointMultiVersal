package com.zeropoint;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.state.BlockState;

public class ReedBlock extends BushBlock {
    public ReedBlock(Properties p) { super(p); }

    @Override
    protected boolean mayPlaceOn(BlockState ground, BlockGetter level, BlockPos pos) {
        return ground.is(ZeroPoint.ZERO_GRASS.get());
    }
}
