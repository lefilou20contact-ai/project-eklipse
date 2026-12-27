package com.lefilou.projecteklipse.block;

import com.lefilou.projecteklipse.sound.ModSounds;
import com.lefilou.projecteklipse.world.EclipseCycle;
import com.lefilou.projecteklipse.world.ReserveDimension;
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

/** Comptoir de la Galerie. Clic droit : l'interphone répond. Accroupi : on demande le personnel. */
public class CheckoutCounterBlock extends Block {
	public CheckoutCounterBlock(Properties properties) { super(properties); }

	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
			Player player, BlockHitResult hit) {
		if (!level.isClientSide() && player instanceof ServerPlayer serverPlayer
				&& level instanceof ServerLevel serverLevel) {
			int tags = ReserveDimension.countTags(serverPlayer);
			serverLevel.playSound(null, pos, ModSounds.INTERCOM_CHIME, SoundSource.BLOCKS, 0.8f, 1.2f);
			if (player.isShiftKeyDown()) {
				serverPlayer.sendSystemMessage(Component.literal(
						"§b[Interphone] §7Le personnel arrive. §8Il est déjà derrière vous, "
								+ serverPlayer.getGameProfile().name() + "."));
				serverLevel.playSound(null, pos, ModSounds.PENGUIN_MURMUR, SoundSource.HOSTILE, 1.0f, 0.8f);
			} else {
				int visits = com.lefilou.projecteklipse.horror.PlayerMemory
						.get(serverPlayer, "visites");
				serverPlayer.sendSystemMessage(Component.literal(
						"§b[Comptoir] §7Client enregistré : visite n°" + Math.max(1, visits)
								+ ". Phase " + EclipseCycle.phase().label + " (~"
								+ EclipseCycle.secondsLeft() + " s) | Étiquettes : " + tags + "/"
								+ ReserveDimension.TAGS_REQUIRED
								+ (tags >= ReserveDimension.TAGS_REQUIRED
										? " — présentez-vous à la caisse de sortie."
										: " — la réserve ne s'ouvre qu'en éclipse totale.")));
			}
			return InteractionResult.SUCCESS;
		}
		return InteractionResult.PASS;
	}
}
