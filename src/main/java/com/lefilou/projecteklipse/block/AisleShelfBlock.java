package com.lefilou.projecteklipse.block;

import com.lefilou.projecteklipse.item.ModItems;
import com.lefilou.projecteklipse.sound.ModSounds;
import com.lefilou.projecteklipse.world.ReserveDimension;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/** Étagère d'allée. Clic droit : on fouille. Rarement, une étiquette oubliée. Souvent, un murmure. */
public class AisleShelfBlock extends Block {
	public AisleShelfBlock(Properties properties) { super(properties); }

	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
			Player player, BlockHitResult hit) {
		if (!level.isClientSide() && player instanceof ServerPlayer serverPlayer
				&& level instanceof ServerLevel serverLevel) {
			int roll = serverLevel.getRandom().nextInt(100);
			if (roll < 4 && ReserveDimension.isReserve(level)
					&& ReserveDimension.countTags(serverPlayer) < ReserveDimension.TAGS_REQUIRED) {
				ModItems.giveOrDrop(serverPlayer, new ItemStack(ModItems.PRICE_TAG));
				serverPlayer.sendSystemMessage(Component.literal(
						"§bDerrière les boîtes : une étiquette de prix oubliée."));
			} else if (roll < 30) {
				serverLevel.playSound(null, pos, ModSounds.PENGUIN_MURMUR, SoundSource.HOSTILE, 0.9f, 0.9f);
				serverPlayer.sendSystemMessage(Component.literal(
						"§7Quelque chose a bougé dans l'allée d'à côté."));
			} else {
				serverPlayer.sendSystemMessage(Component.literal(
						"§7Des boîtes. Toutes identiques. Toutes face au mur."));
			}
			return InteractionResult.SUCCESS;
		}
		return InteractionResult.PASS;
	}
}
