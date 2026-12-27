package com.lefilou.projecteklipse.world;

import com.lefilou.projecteklipse.ProjectEklipse;
import com.lefilou.projecteklipse.horror.HorrorDirector;
import com.lefilou.projecteklipse.item.ModItems;
import java.util.Set;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.phys.Vec3;

/**
 * La Réserve : l'arrière-boutique infinie de la Galerie Éclipse.
 * Pas un labyrinthe jaune : des allées de stock froides, des étagères
 * pleines d'articles étiquetés, et une seule sortie — la caisse,
 * qui ne s'ouvre qu'avec assez d'étiquettes de prix.
 */
public final class ReserveDimension {
	public static final ResourceKey<Level> RESERVE = ResourceKey.create(
			Registries.DIMENSION, ProjectEklipse.id("reserve"));
	public static final int FLOOR_Y = 64;
	public static final int TAGS_REQUIRED = 5;

	private ReserveDimension() {
	}

	public static void register() {
		ProjectEklipse.LOGGER.debug("Dimension Réserve déclarée");
	}

	public static boolean isReserve(Level level) {
		return level.dimension().equals(RESERVE);
	}

	public static int countTags(ServerPlayer player) {
		int count = 0;
		var inventory = player.getInventory();
		for (int i = 0; i < inventory.getContainerSize(); i++) {
			ItemStack stack = inventory.getItem(i);
			if (stack.getItem() == ModItems.PRICE_TAG) {
				count += stack.getCount();
			}
		}
		return count;
	}

	/** Entrée par la porte de la réserve, uniquement pendant l'éclipse totale. */
	public static void enter(ServerPlayer player, ServerLevel from) {
		if (isReserve(from)) {
			player.sendSystemMessage(Component.literal("§7Tu es déjà dans la Réserve."));
			return;
		}
		if (!EclipseCycle.isTotale()) {
			player.sendSystemMessage(Component.literal(
					"§7La porte de la réserve est verrouillée. §8Elle ne s'ouvre que pendant l'éclipse totale (phase actuelle : "
							+ EclipseCycle.phase().label + ", encore ~" + EclipseCycle.secondsLeft() + " s)."));
			return;
		}
		ServerLevel reserve = from.getServer().getLevel(RESERVE);
		if (reserve == null) {
			player.sendSystemMessage(Component.literal("§cLa réserve n'existe pas... (dimension introuvable)"));
			return;
		}
		ReserveBuilder.ensureArea(reserve, 8, 8);
		player.teleport(new TeleportTransition(reserve, new Vec3(8.5, FLOOR_Y + 1, 8.5),
				Vec3.ZERO, player.getYRot(), player.getXRot(), Set.of(),
				TeleportTransition.DO_NOTHING));
		player.sendSystemMessage(Component.literal(
				"§bLa Réserve. §7Trouve " + TAGS_REQUIRED + " étiquettes de prix, puis passe à la caisse. "
						+ "Les clients n'aiment pas qu'on les regarde. Ni qu'on les ignore."));
		HorrorDirector.onEnterReserve(player);
	}

	/** Sortie par la caisse de la Réserve, étiquettes à l'appui. */
	public static void exitViaCheckout(ServerPlayer player, ServerLevel from) {
		if (!isReserve(from)) {
			player.sendSystemMessage(Component.literal("§b[Caisse] §7Cette caisse ne sert que dans la Réserve."));
			return;
		}
		int tags = countTags(player);
		if (tags < TAGS_REQUIRED) {
			player.sendSystemMessage(Component.literal(
					"§b[Caisse] §7Il vous manque des articles : " + tags + "/" + TAGS_REQUIRED
							+ " étiquettes. La sortie reste fermée."));
			return;
		}
		// Caisse qui connaît le joueur (v0.10, ChatGPT) : 6/5.
		if (com.lefilou.projecteklipse.horror.PlayerMemory.get(player, "reserve_sorties") >= 1) {
			player.sendSystemMessage(Component.literal(
					"§8[Caisse] §7CLIENT ENREGISTRÉ : 6/5. §8Le sixième, c'est vous."));
		}
		// Le paiement : les étiquettes sont consommées.
		int toRemove = TAGS_REQUIRED;
		var inventory = player.getInventory();
		for (int i = 0; i < inventory.getContainerSize() && toRemove > 0; i++) {
			ItemStack stack = inventory.getItem(i);
			if (stack.getItem() == ModItems.PRICE_TAG) {
				int taken = Math.min(toRemove, stack.getCount());
				stack.shrink(taken);
				toRemove -= taken;
			}
		}
		ServerLevel overworld = from.getServer().overworld();
		Vec3 spawn = Vec3.atBottomCenterOf(overworld.getRespawnData().pos());
		player.teleport(new TeleportTransition(overworld, spawn, Vec3.ZERO,
				player.getYRot(), player.getXRot(), Set.of(),
				TeleportTransition.DO_NOTHING));
		player.sendSystemMessage(Component.literal(
				"§b[Caisse] §7Merci de votre visite. §8La Galerie Éclipse reste ouverte. Pour toujours."));
		HorrorDirector.onExitReserve(player);
	}
}
