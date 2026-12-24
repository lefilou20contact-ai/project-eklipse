package com.lefilou.projecteklipse.item;

import com.lefilou.projecteklipse.ProjectEklipse;
import com.lefilou.projecteklipse.world.EclipseCycle;
import com.lefilou.projecteklipse.world.ReserveDimension;
import com.lefilou.projecteklipse.world.StoreGenerator;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.item.ItemStack;
import net.minecraft.util.Prediction;

/**
 * Objets du mod : l'étiquette de prix (la monnaie de la sortie)
 * et la carte de fidélité (clic droit : phase d'éclipse + étiquettes).
 * Aucun ticket : ici, on ne voyage pas, on fait ses courses. Ou on essaie.
 */
public final class ModItems {
	public static final Item PRICE_TAG = Registry.register(
			BuiltInRegistries.ITEM, ProjectEklipse.id("price_tag"),
			new Item(new Item.Properties()
					.setId(ResourceKey.create(Registries.ITEM,
							ProjectEklipse.id("price_tag")))
					.stacksTo(16)));

	public static final Item LOYALTY_CARD = Registry.register(
			BuiltInRegistries.ITEM, ProjectEklipse.id("loyalty_card"),
			new Item(new Item.Properties()
					.setId(ResourceKey.create(Registries.ITEM,
							ProjectEklipse.id("loyalty_card")))
					.stacksTo(1)) {
				@Override
				public InteractionResult use(Level level, Player player, InteractionHand hand) {
					if (!level.isClientSide() && player instanceof ServerPlayer serverPlayer) {
						if (player.isShiftKeyDown()) {
							var origin = StoreGenerator.storeOrigin();
							serverPlayer.sendSystemMessage(Component.literal(
									ReserveDimension.isReserve(level)
											? "§bCarte de fidélité §7| Caisse de sortie : près de l'arrivée (8, 3). Les allées, elles, n'ont pas de fin."
											: origin == null ? "§bCarte de fidélité §7| La Galerie n'a pas encore ouvert."
											: "§bCarte de fidélité §7| Galerie Éclipse : " + origin.getX() + ", " + origin.getY() + ", " + origin.getZ()));
							return InteractionResult.SUCCESS;
						}
						serverPlayer.sendSystemMessage(Component.literal(
								"§bCarte de fidélité — Galerie Éclipse §7| Phase : §e"
										+ EclipseCycle.phase().label + " §7(~"
										+ EclipseCycle.secondsLeft() + " s) | Étiquettes : §e"
										+ ReserveDimension.countTags(serverPlayer) + "/"
										+ ReserveDimension.TAGS_REQUIRED));
						return InteractionResult.SUCCESS;
					}
					return InteractionResult.PASS;
				}
			});

	private ModItems() {
	}

	public static void register() {
	}

	/** Donne un objet sans le perdre si l'inventaire est plein :
	 *  avant, add() échouait en silence et l'étiquette/carte
	 *  disparaissait (article consommé, rien reçu). Le reste
	 *  tombe aux pieds du joueur. */
	public static void giveOrDrop(ServerPlayer player, ItemStack stack) {
		player.getInventory().add(stack);
		if (!stack.isEmpty()) {
			player.drop(stack, false, Prediction.SERVER_ONLY);
		}
	}
}
