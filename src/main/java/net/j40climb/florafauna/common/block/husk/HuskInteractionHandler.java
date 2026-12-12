package net.j40climb.florafauna.common.block.husk;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Handles player interaction with Symbiotic Husk blocks.
 *
 * Interaction rules:
 * - Only the owner can interact
 * - Transfer items to player inventory
 * - Partial transfer allowed (remaining items stay in husk)
 * - Restoration husks also restore symbiote abilities
 * - Block transitions to BROKEN when empty
 */
public final class HuskInteractionHandler {
    private HuskInteractionHandler() {} // Utility class

    /**
     * Handle right-click interaction with a husk.
     *
     * @param player The player interacting
     * @param husk The husk block entity
     * @param state The current block state
     * @param level The level
     * @param pos The block position
     * @return InteractionResult indicating success or failure
     */
    public static InteractionResult handleInteraction(
            ServerPlayer player,
            HuskBlockEntity husk,
            BlockState state,
            ServerLevel level,
            BlockPos pos
    ) {
        // Owner-only check
        if (!husk.isOwner(player)) {
            player.sendSystemMessage(
                    Component.translatable("symbiote.florafauna.husk_not_owner")
            );
            return InteractionResult.FAIL;
        }

        HuskType huskType = state.getValue(HuskBlock.HUSK_TYPE);

        // Broken husks have no interaction
        if (huskType == HuskType.BROKEN) {
            return InteractionResult.PASS;
        }

        boolean transferred = HuskRecoveryService.claim(player, husk, false);

        if (husk.getBlockState().getValue(HuskBlock.HUSK_TYPE) == HuskType.BROKEN) {
            level.playSound(null, pos, SoundEvents.SCULK_BLOCK_BREAK, SoundSource.BLOCKS, 0.9F, 0.9F);
            level.sendParticles(ParticleTypes.SMOKE, pos.getX() + 0.5, pos.getY() + 0.85, pos.getZ() + 0.5,
                    8, 0.22, 0.12, 0.22, 0.02);
        } else if (transferred) {
            level.playSound(null, pos, SoundEvents.BUNDLE_REMOVE_ONE, SoundSource.BLOCKS, 0.5F, 0.95F);
        }
        return InteractionResult.SUCCESS;
    }
}
