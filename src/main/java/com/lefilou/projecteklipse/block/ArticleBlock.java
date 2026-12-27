package com.lefilou.projecteklipse.block;

import com.lefilou.projecteklipse.horror.HorrorDirector;
import com.lefilou.projecteklipse.item.ModItems;
import com.lefilou.projecteklipse.sound.ModSounds;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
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
			if (player.isShiftKeyDown()) {
				String[] labels = {"§7Étiquette : « CLIENT — 1 pièce. Ne pas regarder. »",
						"§7Étiquette : « SORTIE — prix : cinq. »",
						"§7Étiquette : « ÉCLIPSE — ne pas sonner deux fois. »",
						"§7Étiquette : le prix est ton nom, écrit à l'envers."};
				String lastItem = com.lefilou.projecteklipse.horror.PlayerMemory
						.getString(serverPlayer, "dernier_objet");
				serverPlayer.sendSystemMessage(Component.literal(
						!lastItem.isBlank() && Math.floorMod(pos.hashCode(), 2) == 0
								? "§7Étiquette : « " + lastItem
										+ " — déjà en rayon. Prix : ton nom. »"
								: labels[Math.floorMod(pos.hashCode(), labels.length)]));
				return InteractionResult.SUCCESS;
			}
			if (!ReserveDimension.isReserve(level)) {
				serverPlayer.sendSystemMessage(Component.literal(
						"§7Article de vitrine. Les étiquettes ne se prennent que dans la Réserve."));
				return InteractionResult.SUCCESS;
			}
			if (ReserveDimension.countTags(serverPlayer) >= HorrorDirector.pocketTagCap(serverPlayer)) {
				serverPlayer.sendSystemMessage(Component.literal(
						"§bTu as déjà tes " + ReserveDimension.TAGS_REQUIRED + " étiquettes. La caisse t'attend, près de l'entrée."));
				return InteractionResult.SUCCESS;
			}
			ModItems.giveOrDrop(serverPlayer, new ItemStack(ModItems.PRICE_TAG));
			if (level instanceof ServerLevel serverLevel) {
				serverLevel.playSound(null, pos, ModSounds.PENGUIN_MURMUR, SoundSource.HOSTILE, 0.7f, 1.1f);
			}
			level.setBlock(pos, ModBlocks.AISLE_SHELF.defaultBlockState(), Block.UPDATE_ALL);
			int tags = ReserveDimension.countTags(serverPlayer);
			HorrorDirector.onTagTaken(serverPlayer, tags, ReserveDimension.TAGS_REQUIRED);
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
