package com.lefilou.projecteklipse.block;

import com.lefilou.projecteklipse.sound.ModSounds;
import com.lefilou.projecteklipse.world.EclipseCycle;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Clochette du comptoir. La sonner appelle le personnel…
 * et fait avancer l'éclipse d'une phase. À utiliser en connaissance de cause.
 */
public class ServiceBellBlock extends Block {
	public ServiceBellBlock(Properties properties) {
		super(properties);
	}

	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
			Player player, BlockHitResult hit) {
		if (!level.isClientSide() && level instanceof ServerLevel serverLevel
				&& player instanceof ServerPlayer serverPlayer) {
			serverLevel.playSound(null, pos, ModSounds.INTERCOM_CHIME,
					SoundSource.BLOCKS, 1.0f, 1.6f);
			if (player.isShiftKeyDown()) {
				serverPlayer.sendSystemMessage(Component.literal(
						"§7Ding-ding. On ne sonne pas deux fois à la Galerie."));
				serverLevel.playSound(null, pos, ModSounds.PENGUIN_CALL, SoundSource.HOSTILE, 1.2f, 0.7f);
				return InteractionResult.SUCCESS;
			}
			com.lefilou.projecteklipse.horror.PlayerMemory.increment(serverPlayer, "clochette");
			boolean advanced = EclipseCycle.tryAdvanceManual(serverLevel.getServer(),
					"clochette sonnée par " + serverPlayer.getGameProfile().name());
			serverPlayer.sendSystemMessage(Component.literal(advanced
					? "§7Ding. Quelque part, un client lève la tête."
					: "§7Ding. La Galerie a déjà entendu. Patiente un peu."));
			return InteractionResult.SUCCESS;
		}
		return InteractionResult.PASS;
	}
}
