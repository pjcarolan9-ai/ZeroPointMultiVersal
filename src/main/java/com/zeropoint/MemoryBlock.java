package com.zeropoint;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/** A stone that remembers part of the old story. */
public class MemoryBlock extends Block {
    private static final String[] MEMORIES = {
        "Before there were worlds, there was a single point of light. The Keepers named it Zero.",
        "We built our towers where the sky was thinnest, and listened to other realities breathing.",
        "Three lights we drew from it: the Ember that burns, the Rift that wanders, the Genesis that grows.",
        "The fourth light would not be divided. Whoever held it could write the world again.",
        "So we hid it, shut the Great Gate, and scattered the three where only the patient would look.",
        "If you are reading this, someone has woken the gate. Seek the Library. Remember us."};

    public MemoryBlock(Properties p) { super(p); }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand,
                                 BlockHitResult hit) {
        if (level instanceof ServerLevel server && hand == InteractionHand.MAIN_HAND) {
            int n = Math.floorMod(pos.getX() * 31 + pos.getZ() * 17 + pos.getY(), MEMORIES.length);
            player.displayClientMessage(Component.literal(MEMORIES[n])
                    .withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.ITALIC), false);
            server.sendParticles(ParticleTypes.ENCHANT, pos.getX() + 0.5, pos.getY() + 1.6, pos.getZ() + 0.5,
                    60, 0.4, 0.4, 0.4, 1);
            level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 2f, 0.5f);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
