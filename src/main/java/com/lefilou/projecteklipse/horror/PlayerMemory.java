package com.lefilou.projecteklipse.horror;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.server.level.ServerPlayer;

/**
 * Mémoire du jeu (v0.10, consensus Perplexity/ChatGPT/Claude) :
 * la Galerie se souvient des actions du joueur et les réutilise
 * contre lui. Compteurs persistants entre sessions (config du
 * mod), aucune donnée du PC, uniquement des actions en jeu :
 * visites, morts, clochette, étiquettes, entrées/sorties de la
 * Réserve, villages, poches, Client Zéro, dernier objet obtenu
 * et bloc le plus posé (approximé par les clics avec un bloc).
 */
public final class PlayerMemory {
	/** Histogramme des directions regardées, par joueur (session). */
	private static final Map<UUID, int[]> LOOK_SECTORS = new HashMap<>();
	private static final Map<UUID, Map<String, Integer>> INVENTORY = new HashMap<>();
	private static final Map<UUID, Boolean> ALIVE = new HashMap<>();
	private static final Map<UUID, Boolean> IN_STORE = new HashMap<>();

	private PlayerMemory() {
	}

	private static String key(ServerPlayer player, String field) {
		String name = player.getGameProfile().name()
				.replaceAll("[^A-Za-z0-9_.-]", "_");
		return name + "." + field;
	}

	public static int get(ServerPlayer player, String field) {
		return EklipseConfig.memoryInt(key(player, field));
	}

	public static int increment(ServerPlayer player, String field) {
		return EklipseConfig.memoryIncrement(key(player, field));
	}

	public static String getString(ServerPlayer player, String field) {
		return EklipseConfig.memoryString(key(player, field));
	}

	public static void putString(ServerPlayer player, String field, String value) {
		EklipseConfig.memoryPut(key(player, field), value);
	}

	/** Résumé pour le ticket de caisse personnalisé. */
	public static String ticketLines(ServerPlayer player) {
		StringBuilder out = new StringBuilder();
		out.append("Visites de la Galerie : ").append(get(player, "visites")).append("\n");
		out.append("Morts enregistrées    : ").append(get(player, "morts")).append("\n");
		out.append("Clochette sonnée      : ").append(get(player, "clochette")).append(" fois\n");
		out.append("Étiquettes arrachées  : ").append(get(player, "etiquettes")).append("\n");
		String block = getString(player, "bloc_prefere");
		if (!block.isBlank()) {
			out.append("Bloc le plus posé     : ").append(block).append("\n");
		}
		String item = getString(player, "dernier_objet");
		if (!item.isBlank()) {
			out.append("Dernier article vu    : ").append(item).append("\n");
		}
		out.append("Le sujet est revenu. Le sujet a regardé derrière lui.\n");
		return out.toString();
	}

	/** Direction rarement regardée (Client Zéro apprend, Claude) :
	 *  secteur de 45° le moins observé, en degrés de yaw. */
	public static float leastLookedYaw(ServerPlayer player) {
		int[] sectors = LOOK_SECTORS.get(player.getUUID());
		if (sectors == null) {
			return player.getYRot() + 180.0f;
		}
		int best = 0;
		for (int i = 1; i < sectors.length; i++) {
			if (sectors[i] < sectors[best]) {
				best = i;
			}
		}
		return best * 45.0f;
	}

	/** Suivi léger, appelé quelques fois par seconde par le régisseur. */
	public static void observe(ServerPlayer player, boolean inStore) {
		UUID id = player.getUUID();
		int sector = Math.floorMod((int) ((player.getYRot() + 22.5f) / 45.0f), 8);
		LOOK_SECTORS.computeIfAbsent(id, k -> new int[8])[sector]++;
		boolean alive = player.isAlive();
		if (Boolean.TRUE.equals(ALIVE.get(id)) && !alive) {
			increment(player, "morts");
			HorrorFiles.report("Le sujet " + player.getGameProfile().name()
					+ " est mort. La Galerie a noté l'heure, pas la cause.");
		}
		ALIVE.put(id, alive);
		boolean wasInStore = Boolean.TRUE.equals(IN_STORE.get(id));
		if (inStore && !wasInStore) {
			int visits = increment(player, "visites");
			if (visits > 1) {
				player.sendSystemMessage(net.minecraft.network.chat.Component.literal(
						"§8[Interphone] §7Vous êtes déjà venu ici, "
								+ player.getGameProfile().name() + "."));
			}
		}
		IN_STORE.put(id, inStore);
		observeInventory(player);
	}

	/** Dernier objet obtenu/fabricé : hausse d'inventaire détectée. */
	private static void observeInventory(ServerPlayer player) {
		Map<String, Integer> now = new HashMap<>();
		var inventory = player.getInventory();
		for (int i = 0; i < inventory.getContainerSize(); i++) {
			var stack = inventory.getItem(i);
			if (!stack.isEmpty()) {
				String id = net.minecraft.core.registries.BuiltInRegistries.ITEM
						.getKey(stack.getItem()).getPath();
				now.merge(id, stack.getCount(), Integer::sum);
			}
		}
		Map<String, Integer> before = INVENTORY.put(player.getUUID(), now);
		if (before == null) {
			return;
		}
		for (var entry : now.entrySet()) {
			if (entry.getValue() > before.getOrDefault(entry.getKey(), 0)
					&& !entry.getKey().equals("price_tag")
					&& !entry.getKey().equals("loyalty_card")) {
				putString(player, "dernier_objet", entry.getKey());
				return;
			}
		}
	}

	/** Bloc posé (approximé) : compteur par bloc, préféré retenu. */
	public static void onBlockPlaced(ServerPlayer player, String blockPath) {
		int count = increment(player, "pose." + blockPath);
		if (count >= get(player, "pose_max")) {
			EklipseConfig.memoryPut(key(player, "pose_max"),
					Integer.toString(count));
			putString(player, "bloc_prefere", blockPath);
		}
	}

	public static void onDisconnect(UUID id) {
		LOOK_SECTORS.remove(id);
		INVENTORY.remove(id);
		ALIVE.remove(id);
		IN_STORE.remove(id);
	}

	public static void resetSession() {
		LOOK_SECTORS.clear();
		INVENTORY.clear();
		ALIVE.clear();
		IN_STORE.clear();
	}
}
