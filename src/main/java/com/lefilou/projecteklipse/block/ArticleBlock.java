package com.lefilou.projecteklipse.block;

import com.lefilou.projecteklipse.item.ModItems;
import com.lefilou.projecteklipse.world.ReserveDimension;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Article étiqueté dans les allées de la Réserve. Clic droit :
 * on prend l'étiquette de prix, l'article devient une étagère vide.
 * Il en faut {@link ReserveDimension#TAGS_REQUIRED} pour passer à la caisse.
 */
public class ArticleBlock extends Block {
	public ArticleBlock(Properties properties) {
		super(properties);
	}

	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
			Player player, BlockHitResult hit) {
		if (!level.isClientSide() && player instanceof ServerPlayer serverPlayer) {
			serverPlayer.getInventory().add(new ItemStack(ModItems.PRICE_TAG));
			level.setBlock(pos, ModBlocks.AISLE_SHELF.defaultBlockState(), Block.UPDATE_ALL);
			int tags = ReserveDimension.countTags(serverPlayer);
			serverPlayer.sendSystemMessage(Component.literal(
					"§bÉtiquette arrachée. §7" + tags + "/" + ReserveDimension.TAGS_REQUIRED
							+ (tags >= ReserveDimension.TAGS_REQUIRED
									? " — la caisse t'attend, près de l'entrée."
									: " — les clients ont entendu.")));
			return InteractionResult.SUCCESS;
		}
		return InteractionResult.PASS;
	}
}
