package com.lefilou.projecteklipse.horror;

import com.lefilou.projecteklipse.companion.CompanionServer;
import com.lefilou.projecteklipse.entity.ModEntities;
import com.lefilou.projecteklipse.network.ScreamerPayload;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import com.lefilou.projecteklipse.sound.ModSounds;
import com.lefilou.projecteklipse.world.EclipseCycle;
import com.lefilou.projecteklipse.world.ReserveBuilder;
import com.lefilou.projecteklipse.world.ReserveDimension;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;

/**
 * Le régisseur de la Galerie : cycle d'éclipse, génération de la
 * Réserve autour des joueurs, arrivée des clients, annonces
 * interphone, et diffusion vers les fichiers dédiés (avec
 * consentement) et les compagnons appairés.
 */
public final class HorrorDirector {
	private static final Map<UUID, Long> ENTERED_AT = new HashMap<>();
	private static int tickCounter;
	private static int penguinsSpawned;
	private static final String[] WHISPERS = {
			"§8[Interphone] §7Votre carte de fidélité a été lue. Par quelqu'un d'autre.",
			"§8[Interphone] §7Promotion du jour : une étiquette offerte. Introuvable.",
			"§8[Interphone] §7Les clients vous remercient de ne pas courir.",
			"§8[Interphone] §7Fermeture dans : jamais.",
			"§8[Interphone] §7Le client derrière vous n'existe pas. Ne vérifiez pas.",
			"§8[Interphone] §7Vos pas ont été comptés. Il y en a trop.",
			"§8[Interphone] §7La caisse connaît votre nom. Elle l'a appris toute seule.",
			"§8[Interphone] §7Éclipse totale dans : bientôt. Toujours bientôt."};

	private HorrorDirector() {
	}

	public static void register() {
		ModSounds.register();
	}

	/** Nouveau serveur : aucun état de l'ancien monde ne survit. */
	public static void reset() {
		ENTERED_AT.clear();
		tickCounter = 0;
		penguinsSpawned = 0;
	}

	public static void onDisconnect(java.util.UUID playerId) {
		ENTERED_AT.remove(playerId);
	}

	/** Un client du régisseur est mort : la place se libère, sinon
	 *  plus aucun client n'arrivait après 12 spawns, pour toujours. */
	/** Clients réellement présents : le compteur incrémental fuyait
	 *  (despawn, déchargement, /kill ne décrémentaient pas) jusqu'au
	 *  plafond définitif, et repartait à 0 au redémarrage par-dessus
	 *  les pingouins persistés. On mesure, on ne compte pas. */
	public static int clientsPresent(ServerLevel level) {
		return level.getEntities(ModEntities.CLIENT_PENGUIN,
				e -> !e.isRemoved()).size();
	}

	public static void onPenguinDeath() {
		penguinsSpawned = Math.max(0, penguinsSpawned - 1);
	}

	public static void onEnterReserve(ServerPlayer player) {
		ENTERED_AT.put(player.getUUID(), player.level().getGameTime());
		HorrorFiles.onEnterReserve(player.getGameProfile().name());
		CompanionServer.emit("message", "Tu es entré dans la Réserve.");
	}

	public static void onExitReserve(ServerPlayer player) {
		Long entered = ENTERED_AT.remove(player.getUUID());
		long seconds = entered == null ? 0
				: Math.max(0, (player.level().getGameTime() - entered) / 20);
		HorrorFiles.onExitReserve(player.getGameProfile().name(), seconds);
		CompanionServer.emit("message", "Tu as payé. Pour cette fois.");
	}

	/** Étiquette arrachée : les écrans et le journal le savent aussi. */
	public static void onTagTaken(ServerPlayer player, int tags, int required) {
		CompanionServer.emit("message",
				"Étiquette " + tags + "/" + required + ". Les clients ont entendu.");
		HorrorFiles.appendJournal(player.getGameProfile().name()
				+ " a arraché une étiquette (" + tags + "/" + required + ").");
	}

	/** Un client a hurlé son appel caisse : l'éclipse avance. */
	public static void onClientCall(ServerPlayer player, ServerLevel level, BlockPos pos) {
		player.sendSystemMessage(Component.literal(
				"§b[Interphone] §7Le client " + player.getGameProfile().name()
						+ " est demandé à la caisse. Immédiatement."));
		level.playSound(null, pos, ModSounds.SCREAMER_STING, SoundSource.HOSTILE, 1.0f, 1.0f);
		// Vrai screamer : visage pingouin plein écran chez le joueur,
		// seulement si activé (/eklipse screamer oui ; désactivé par
		// défaut en version de test). Le sting, l'appel caisse, le
		// journal et les compagnons continuent dans tous les cas ;
		// sans screamer, les compagnons reçoivent un simple message,
		// pas le flash plein écran.
		boolean screamer = EklipseConfig.screamerEnabled();
		if (screamer && ServerPlayNetworking.canSend(player, ScreamerPayload.TYPE)) {
			ServerPlayNetworking.send(player, new ScreamerPayload());
		}
		HorrorFiles.onScreamer(player.getGameProfile().name());
		CompanionServer.emit(screamer ? "screamer" : "message",
				"APPEL CAISSE : " + player.getGameProfile().name());
		EclipseCycle.advance(level.getServer(),
				"appel caisse sur " + player.getGameProfile().name());
	}

	public static void tick(MinecraftServer server) {
		tickCounter++;
		EclipseCycle.tick(server);
		ServerLevel reserve = server.getLevel(ReserveDimension.RESERVE);
		if (reserve == null) {
			return;
		}
		// Construction étalée de la Réserve : budget fixe par tick,
		// jamais de rafale de milliers de blocs sur un petit PC.
		ReserveBuilder.tick(reserve);
		// Le reste (ambiance, spawns, annonces) n'a pas besoin de
		// tourner 20 fois par seconde : 4 fois suffit, invisible en jeu.
		if (tickCounter % 5 != 0) {
			return;
		}
		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			if (!ReserveDimension.isReserve(player.level())) {
				// Dans la Galerie : musique d'ascenseur et interphone, de loin en loin.
				var origin = com.lefilou.projecteklipse.world.StoreGenerator.storeOrigin();
				if (origin != null && tickCounter % 600 == 0
						&& player.blockPosition().distSqr(origin) < 900) {
					player.level().playSound(null, player.blockPosition(),
							ModSounds.MUZAK_HUM, SoundSource.AMBIENT, 0.3f, 1.0f);
					if (server.overworld().getRandom().nextInt(3) == 0) {
						player.sendSystemMessage(Component.literal(
								"§b[Interphone] §7Le client " + player.getGameProfile().name()
										+ " est prié de ne pas fixer les mannequins."));
					}
				}
				continue;
			}
			if (tickCounter % 10 == 0) {
				ReserveBuilder.ensureAround(reserve,
						player.blockPosition().getX(), player.blockPosition().getZ(), 1);
			}
			// Joueur revenu dans la Réserve après redémarrage/reconnexion :
			// sans entrée connue, inside valait le temps total du monde
			// et tous les événements partaient d'un coup.
			long entered = ENTERED_AT.computeIfAbsent(player.getUUID(),
					id -> reserve.getGameTime());
			long inside = reserve.getGameTime() - entered;
			// Musique d'ascenseur, très basse, légèrement fausse.
			if (tickCounter % 200 == 0) {
				reserve.playSound(null, player.blockPosition(),
						ModSounds.MUZAK_HUM, SoundSource.AMBIENT, 0.25f, 0.94f);
			}
			// Grésillement des plafonniers, au-dessus de la tête.
			if (tickCounter % 340 == 0 && reserve.getRandom().nextInt(2) == 0) {
				reserve.playSound(null, player.blockPosition().above(4),
						ModSounds.FLUORESCENT_BUZZ, SoundSource.AMBIENT, 0.35f,
						0.9f + reserve.getRandom().nextFloat() * 0.2f);
			}
			// Des pas, juste derrière. Il n'y a personne. Bien sûr.
			if (inside > 900 && tickCounter % 1100 == 500
					&& reserve.getRandom().nextInt(2) == 0) {
				var look = player.getLookAngle();
				var behind = player.blockPosition().offset(
						(int) Math.round(-look.x * 3), 0, (int) Math.round(-look.z * 3));
				reserve.playSound(null, behind,
						ModSounds.FOOTSTEPS_BEHIND, SoundSource.HOSTILE, 0.8f, 0.95f);
			}
			// Les clients arrivent quand l'éclipse n'est plus Claire.
			if (inside > 600 && tickCounter % 500 == 0
					&& clientsPresent(reserve) < 12
					&& EclipseCycle.phase() != EclipseCycle.Phase.CLAIRE
					&& reserve.getRandom().nextInt(2) == 0) {
				spawnClientNear(reserve, player);
			}
			if (inside > 1200 && tickCounter % 900 == 0
					&& reserve.getRandom().nextInt(2) == 0) {
				player.sendSystemMessage(Component.literal(
						WHISPERS[reserve.getRandom().nextInt(WHISPERS.length)]));
				reserve.playSound(null, player.blockPosition(),
						ModSounds.PENGUIN_MURMUR, SoundSource.HOSTILE, 0.6f, 0.7f);
			}
			if (inside > 2400 && tickCounter % 1100 == 0
					&& reserve.getRandom().nextInt(3) == 0) {
				player.sendSystemMessage(Component.literal(
						"§b[Interphone] §7Nous rappelons à " + player.getGameProfile().name()
								+ " que la Galerie ne ferme jamais."));
				CompanionServer.emit("message", "La Galerie ne ferme jamais.");
			}
		}
	}

	private static void spawnClientNear(ServerLevel level, ServerPlayer player) {
		double angle = level.getRandom().nextDouble() * Math.PI * 2;
		double dist = 20 + level.getRandom().nextInt(10);
		int x = (int) (player.getX() + Math.cos(angle) * dist);
		int z = (int) (player.getZ() + Math.sin(angle) * dist);
		ReserveBuilder.ensureArea(level, x, z);
		var penguin = ModEntities.CLIENT_PENGUIN.create(level,
				net.minecraft.world.entity.EntitySpawnReason.EVENT);
		if (penguin != null) {
			penguin.setPos(x + 0.5, ReserveDimension.FLOOR_Y + 1, z + 0.5);
			if (level.addFreshEntity(penguin)) {
				penguinsSpawned++;
			}
		}
	}
}
