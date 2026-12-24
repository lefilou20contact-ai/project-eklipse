package com.lefilou.projecteklipse.block;

import com.lefilou.projecteklipse.world.ReserveDimension;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Caisse de sortie de la Réserve. Clic droit : paiement en étiquettes,
 * ou refus poli et définitif.
 */
public class ExitCheckoutBlock extends Block {
	public ExitCheckoutBlock(Properties properties) {
		super(properties);
	}

	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
			Player player, BlockHitResult hit) {
		if (!level.isClientSide() && player instanceof ServerPlayer serverPlayer
				&& level instanceof ServerLevel serverLevel) {
			if (!com.lefilou.projecteklipse.horror.HorrorDirector.tryPocketExit(serverPlayer)) {
				ReserveDimension.exitViaCheckout(serverPlayer, serverLevel);
			}
			return InteractionResult.SUCCESS;
		}
		return InteractionResult.PASS;
	}
}
