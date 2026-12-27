package com.lefilou.projecteklipse.horror;

import com.lefilou.projecteklipse.companion.CompanionServer;
import com.lefilou.projecteklipse.entity.ModEntities;
import com.lefilou.projecteklipse.network.BlackoutPayload;
import com.lefilou.projecteklipse.network.CinematicPayload;
import com.lefilou.projecteklipse.network.FakeCrashPayload;
import com.lefilou.projecteklipse.network.GlitchPayload;
import com.lefilou.projecteklipse.network.ScreamerPayload;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import com.lefilou.projecteklipse.sound.ModSounds;
import com.lefilou.projecteklipse.world.EclipseCycle;
import com.lefilou.projecteklipse.world.ReserveBuilder;
import com.lefilou.projecteklipse.world.ReserveDimension;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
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
	// Événements téléphone aléatoires : cooldown long, jamais en rafale.
	private static int nextPhoneAt = 3600;
	private static final String[] PHONE_MESSAGES = {
			"Il est derrière toi. Ne te retourne pas tout de suite.",
			"Ton téléphone a vibré tout seul. La Galerie aussi.",
			"Un client vient de lire ta carte de fidélité.",
			"Éclipse en approche. Garde ton téléphone près de toi.",
			"Quelqu'un marche dans l'allée. Ce n'est pas toi.",
			"Ton jeu ne t'appartient plus. Il nous appartient.",
			"Tu peux fermer le jeu. La Galerie, elle, reste ouverte.",
			"Tu es seul ?",
			"Ne te retourne pas.",
			"Il n'est pas resté au village."};
	// Cinématique village : état par joueur, un seul village à la fois.
	private static final Map<UUID, VillageState> VILLAGES = new HashMap<>();
	private static final Set<Long> VILLAGES_DONE = new HashSet<>();
	private static int villageCooldownUntil;
	// Corruption de chunk : une seule à la fois, blocs sauvegardés
	// puis restaurés, jamais de destruction irréversible.
	private static int nextCorruptionAt = 6000;
	private static Corruption corruption;
	// Monde de poche : notification creepy, téléportation, bloqué
	// jusqu'à résolution, retour exact, secours anti-softlock.
	private static final Map<UUID, PocketState> POCKETS = new HashMap<>();
	private static int nextPocketAt = 12000;
	public static final BlockPos POCKET_CENTER = new BlockPos(10000, 65, 10000);
	public static final int POCKET_TAGS = 3;
	// Cinématique d'approche de la fin (26/12, demande
	// d'Alexandre, pensée pour être filmée dans sa vidéo) :
	// séquence teaser courte d'environ 26 s, plans courts, lancée par
	// /eklipse cinematique quand il tourne. Montée, tension,
	// bascule finale ouverte — pas une annonce de fin. Aucun bloc touché,
	// inventaire préservé, retour exact à l'origine, annulable
	// par /eklipse secours, cooldown 5 min par joueur.
	private static final Map<UUID, CinematicState> CINEMATICS = new HashMap<>();
	private static final Map<UUID, Integer> CINEMATIC_COOLDOWN = new HashMap<>();
	public static final int CINEMATIC_DURATION_TICKS = 640;
	public static final int CINEMATIC_COOLDOWN_TICKS = 6000;

	private static final class CinematicState {
		net.minecraft.resources.ResourceKey<net.minecraft.world.level.Level> originDimension;
		net.minecraft.world.phys.Vec3 originPos;
		float originYaw;
		float originPitch;
		int startTick;
		int step;
		int shot; // 0 enchaîné, 1-10 plan teaser séparé
		List<com.lefilou.projecteklipse.entity.ClientPenguin> penguins = new ArrayList<>();
	}

	private static final class PocketState {
		net.minecraft.resources.ResourceKey<net.minecraft.world.level.Level> originDimension;
		net.minecraft.world.phys.Vec3 originPos;
		float originYaw;
		float originPitch;
		int baselineTags;
		int stage; // 0 notification, 1 bloqué dedans
		int stageTick;
	}

	private static final class VillageState {
		BlockPos center;
		int stage; // 0 visité, 1 parti (revenir), 2 cinématique, 3 noir
		int stageTick;
		boolean preChaos;
		java.util.List<net.minecraft.world.entity.Entity> namedVillagers =
				new ArrayList<>();
		com.lefilou.projecteklipse.entity.ClientPenguin penguin;
	}

	private record SavedBlock(BlockPos pos,
			net.minecraft.world.level.block.state.BlockState original,
			net.minecraft.world.level.block.state.BlockState replacement) {
	}

	private static final class Corruption {
		ServerLevel level;
		UUID owner;
		BlockPos center;
		int restoreTick;
		List<SavedBlock> saved = new ArrayList<>();
	}
	// Client Zéro (v0.10) : silhouette angles morts, un à la fois.
	private static final Map<UUID, ClientZeroState> CLIENT_ZERO = new HashMap<>();
	private static int nextClientZeroAt = 2400;
	// Faux crash (v0.10) : une fois par session et par joueur.
	private static final Set<UUID> FAKE_CRASH_DONE = new HashSet<>();
	private static int nextFakeCrashAt = 7200;
	// Article manquant en vitrine (v0.10, version sûre : affichage
	// seulement, aucun objet retiré de l'inventaire).
	private static final Map<UUID, Integer> VITRINE_AT = new HashMap<>();
	// Conséquences village : cloche lointaine différée.
	private static final Map<UUID, Integer> VILLAGE_BELL_AT = new HashMap<>();

	private static final class ClientZeroState {
		com.lefilou.projecteklipse.entity.ClientPenguin penguin;
		int spawnTick;
		boolean totale;
		java.util.List<com.lefilou.projecteklipse.entity.ClientPenguin> frozen =
				new ArrayList<>();
	}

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
		restoreCorruption();
		for (VillageState state : VILLAGES.values()) {
			if (state.penguin != null && !state.penguin.isRemoved()) {
				state.penguin.discard();
			}
		}
		VILLAGES.clear();
		VILLAGES_DONE.clear();
		ENTERED_AT.clear();
		tickCounter = 0;
		penguinsSpawned = 0;
		nextPhoneAt = 3600;
		nextCorruptionAt = 6000;
		villageCooldownUntil = 0;
		POCKETS.clear();
		nextPocketAt = 12000;
		for (CinematicState state : CINEMATICS.values()) {
			discardCinematicPenguins(state);
		}
		CINEMATICS.clear();
		CINEMATIC_COOLDOWN.clear();
		for (ClientZeroState state : CLIENT_ZERO.values()) {
			discardClientZero(state);
		}
		CLIENT_ZERO.clear();
		FAKE_CRASH_DONE.clear();
		VITRINE_AT.clear();
		VILLAGE_BELL_AT.clear();
		nextClientZeroAt = 2400;
		nextFakeCrashAt = 7200;
		PlayerMemory.resetSession();
	}

	public static void onDisconnect(java.util.UUID playerId) {
		ENTERED_AT.remove(playerId);
		VillageState state = VILLAGES.remove(playerId);
		if (state != null && state.penguin != null && !state.penguin.isRemoved()) {
			state.penguin.discard();
		}
		if (corruption != null && playerId.equals(corruption.owner)) {
			restoreCorruption();
		}
		ClientZeroState zero = CLIENT_ZERO.remove(playerId);
		if (zero != null) {
			discardClientZero(zero);
		}
		PlayerMemory.onDisconnect(playerId);
		CinematicState cinematic = CINEMATICS.remove(playerId);
		if (cinematic != null) {
			discardCinematicPenguins(cinematic);
		}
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
		PlayerMemory.increment(player, "reserve_entrees");
		HorrorFiles.onEnterReserve(player.getGameProfile().name());
		phoneContext("Tu es seul ?");
	}

	public static void onExitReserve(ServerPlayer player) {
		Long entered = ENTERED_AT.remove(player.getUUID());
		long seconds = entered == null ? 0
				: Math.max(0, (player.level().getGameTime() - entered) / 20);
		PlayerMemory.increment(player, "reserve_sorties");
		HorrorFiles.onExitReserve(player.getGameProfile().name(), seconds,
				PlayerMemory.ticketLines(player));
		HorrorFiles.mutateJournal(player.getGameProfile().name()
				+ " est ressorti. Le ticket liste ce qu'il a fait. Il ne l'a pas lu.");
		CompanionServer.emit("message", "Tu as payé. Pour cette fois.");
	}

	/** Étiquette arrachée : les écrans et le journal le savent aussi. */
	public static void onTagTaken(ServerPlayer player, int tags, int required) {
		PlayerMemory.increment(player, "etiquettes");
		if (tags == 3) {
			HorrorFiles.mutateJournal("Troisième étiquette. "
					+ player.getGameProfile().name()
					+ " croit encore que la sortie est un prix.");
		}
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
		glitchAllScreens(player, "APPEL CAISSE : " + player.getGameProfile().name());
		HorrorFiles.onScreamer(player.getGameProfile().name());
		CompanionServer.emit(screamer ? "screamer" : "message",
				"APPEL CAISSE : " + player.getGameProfile().name());
		EclipseCycle.advance(level.getServer(),
				"appel caisse sur " + player.getGameProfile().name());
	}

	public static void tick(MinecraftServer server) {
		tickCounter++;
		EclipseCycle.tick(server);
		tickPhoneEvents(server);
		tickClientZero(server);
		tickFakeCrash(server);
		tickVitrine(server);
		tickVillage(server);
		tickCorruption(server);
		tickPocket(server);
		tickCinematic(server);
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
			var storeOrigin = com.lefilou.projecteklipse.world.StoreGenerator.storeOrigin();
			PlayerMemory.observe(player, storeOrigin != null
					&& player.blockPosition().distSqr(storeOrigin) < 30 * 30);
			Integer bellAt = VILLAGE_BELL_AT.get(player.getUUID());
			if (bellAt != null && tickCounter >= bellAt) {
				VILLAGE_BELL_AT.remove(player.getUUID());
				player.level().playSound(null, player.blockPosition(),
						ModSounds.INTERCOM_CHIME, SoundSource.AMBIENT, 0.5f, 0.6f);
				player.sendSystemMessage(Component.literal(
						"§8[Interphone] §7La cloche du village sonne encore. De loin. Trop loin."));
			}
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

	/** Glitch sur tous les écrans : principal côté client Fabric,
	 *  secondaires et téléphone via le compagnon. Atténué si le
	 *  screamer est désactivé, complet si activé. Consentement et
	 *  opt-in inchangés : rien ne démarre en silence. */
	public static void glitchAllScreens(ServerPlayer player, String message) {
		boolean intense = EklipseConfig.screamerEnabled();
		if (ServerPlayNetworking.canSend(player, GlitchPayload.TYPE)) {
			ServerPlayNetworking.send(player, new GlitchPayload(intense));
		}
		CompanionServer.emit("glitch", message);
	}

	// ---------- Événements aléatoires sur le téléphone ----------

	/** Vibrations, messages interphone et flashs légers sur le
	 *  téléphone compagnon, de façon aléatoire mais bornée :
	 *  toutes les 90 à 240 s (60 à 150 s en Réserve / éclipse
	 *  totale), uniquement compagnon connecté et consentement
	 *  accordé. Flash seulement si le screamer est activé. */
	private static void tickPhoneEvents(MinecraftServer server) {
		if (tickCounter < nextPhoneAt) {
			return;
		}
		if (!CompanionServer.isRunning() || !EklipseConfig.hasConsent()
				|| CompanionServer.connectedDevices() == 0
				|| server.getPlayerList().getPlayers().isEmpty()) {
			nextPhoneAt = tickCounter + 600;
			return;
		}
		emitPhoneEvent(server);
		boolean intense = EclipseCycle.isTotale() || server.getPlayerList()
				.getPlayers().stream()
				.anyMatch(pl -> ReserveDimension.isReserve(pl.level()));
		nextPhoneAt = tickCounter + (intense
				? 1200 + server.overworld().getRandom().nextInt(1800)
				: 1800 + server.overworld().getRandom().nextInt(3000));
	}

	/** Un événement téléphone, forcé par /eklipse evenement telephone. */
	public static boolean forcePhoneEvent(MinecraftServer server) {
		if (!CompanionServer.isRunning() || !EklipseConfig.hasConsent()) {
			return false;
		}
		emitPhoneEvent(server);
		return true;
	}

	private static void emitPhoneEvent(MinecraftServer server) {
		var random = server.overworld().getRandom();
		String message = PHONE_MESSAGES[random.nextInt(PHONE_MESSAGES.length)];
		int roll = random.nextInt(10);
		if (roll < 5) {
			CompanionServer.emit("vibrate", message);
		} else if (roll < 8 || !EklipseConfig.screamerEnabled()) {
			CompanionServer.emit("message", message);
		} else {
			// Flash léger : seulement screamer activé, jamais agressif.
			CompanionServer.emit("flash", message);
		}
	}

	/** Téléphone deuxième personnage (v0.10) : vibration d'abord,
	 *  message ensuite côté compagnon (type "context"). Consentement
	 *  et opt-in inchangés : rien si compagnons éteints. */
	public static void phoneContext(String message) {
		if (CompanionServer.isRunning() && EklipseConfig.hasConsent()) {
			CompanionServer.emit("context", message);
		}
	}

	/** Message différé (v0.10, Kimi) : le compagnon le joue ~45 s
	 *  plus tard, même si le jeu est fermé entre-temps, tant que
	 *  la page/app compagnon reste ouverte. App fermée = rien,
	 *  documenté honnêtement. */
	public static void phoneDelayed(String message) {
		if (CompanionServer.isRunning() && EklipseConfig.hasConsent()) {
			CompanionServer.emit("delayed", message);
		}
	}

	// ---------- Client Zéro (angles morts) ----------

	/** Silhouette en périphérie : apparaît là où le joueur regarde
	 *  rarement (apprentissage simple), disparaît dès qu'elle est
	 *  regardée, pas derrière. En éclipse totale, les autres
	 *  clients se figent : « Le responsable est arrivé. » */
	private static void tickClientZero(MinecraftServer server) {
		for (var entry : new ArrayList<>(CLIENT_ZERO.entrySet())) {
			ServerPlayer player = server.getPlayerList().getPlayer(entry.getKey());
			ClientZeroState state = entry.getValue();
			if (player == null || state.penguin == null
					|| state.penguin.isRemoved()) {
				CLIENT_ZERO.remove(entry.getKey());
				discardClientZero(state);
				continue;
			}
			var look = player.getLookAngle();
			double dx = state.penguin.getX() - player.getX();
			double dz = state.penguin.getZ() - player.getZ();
			double len = Math.max(0.001, Math.sqrt(dx * dx + dz * dz));
			double dot = (look.x * dx + look.z * dz) / len;
			boolean watched = dot > 0.86 && player.hasLineOfSight(state.penguin);
			if (watched || tickCounter - state.spawnTick > 160) {
				CLIENT_ZERO.remove(entry.getKey());
				discardClientZero(state);
				if (watched) {
					var behind = player.blockPosition().offset(
							(int) Math.round(-look.x * 3), 0,
							(int) Math.round(-look.z * 3));
					player.level().playSound(null, behind,
							ModSounds.FOOTSTEPS_BEHIND, SoundSource.HOSTILE, 0.7f, 0.9f);
					phoneContext("Ne te retourne pas.");
				}
			}
		}
		if (tickCounter < nextClientZeroAt || !CLIENT_ZERO.isEmpty()) {
			return;
		}
		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			if (EclipseCycle.phase() != EclipseCycle.Phase.CLAIRE
					&& spawnClientZero(player, false)) {
				nextClientZeroAt = tickCounter + 3600
						+ server.overworld().getRandom().nextInt(3600);
				return;
			}
		}
		nextClientZeroAt = tickCounter + 600;
	}

	public static boolean forceClientZero(ServerPlayer player) {
		return !CLIENT_ZERO.containsKey(player.getUUID())
				&& spawnClientZero(player, true);
	}

	private static boolean spawnClientZero(ServerPlayer player, boolean forced) {
		if (!(player.level() instanceof ServerLevel level)) {
			return false;
		}
		float yaw = forced ? player.getYRot() + 100.0f
				: PlayerMemory.leastLookedYaw(player);
		double rad = Math.toRadians(yaw);
		double dist = 11.0;
		double x = player.getX() - Math.sin(rad) * dist;
		double z = player.getZ() + Math.cos(rad) * dist;
		double y = ReserveDimension.isReserve(level)
				? ReserveDimension.FLOOR_Y + 1
				: level.getHeight(
						net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
						(int) x, (int) z);
		var penguin = ModEntities.CLIENT_PENGUIN.create(level,
				net.minecraft.world.entity.EntitySpawnReason.EVENT);
		if (penguin == null) {
			return false;
		}
		penguin.setPos(x, y, z);
		penguin.setStatue(true);
		penguin.setPermanentlyInvulnerable(true);
		penguin.setCustomName(Component.literal("CLIENT ZÉRO"));
		penguin.setCustomNameVisible(false);
		if (!level.addFreshEntity(penguin)) {
			return false;
		}
		ClientZeroState state = new ClientZeroState();
		state.penguin = penguin;
		state.spawnTick = tickCounter;
		state.totale = EclipseCycle.isTotale();
		if (state.totale) {
			var box = new net.minecraft.world.phys.AABB(player.blockPosition())
					.inflate(32, 16, 32);
			for (var other : level.getEntities(player, box,
					e -> e instanceof com.lefilou.projecteklipse.entity.ClientPenguin
							&& e != penguin && !e.isRemoved())) {
				var client = (com.lefilou.projecteklipse.entity.ClientPenguin) other;
				client.setNoAi(true);
				state.frozen.add(client);
			}
			player.sendSystemMessage(Component.literal(
					"§8[Interphone] §7Le responsable est arrivé."));
		}
		CLIENT_ZERO.put(player.getUUID(), state);
		PlayerMemory.increment(player, "client_zero");
		HorrorFiles.report("Le sujet " + player.getGameProfile().name()
				+ " a été observé depuis son angle mort. Il ne l'a pas vu.");
		return true;
	}

	private static void discardClientZero(ClientZeroState state) {
		if (state.penguin != null && !state.penguin.isRemoved()) {
			state.penguin.discard();
		}
		for (var frozen : state.frozen) {
			if (!frozen.isRemoved()) {
				frozen.setNoAi(false);
			}
		}
		state.frozen.clear();
	}

	// ---------- Faux crash propre ----------

	/** Rare, une fois par session, désactivé par défaut (test) :
	 *  jamais en combat ni en hauteur, après au moins 3 événements
	 *  de mémoire. Pseudo en jeu uniquement dans le payload. */
	private static void tickFakeCrash(MinecraftServer server) {
		if (tickCounter < nextFakeCrashAt || !EklipseConfig.fakeCrashEnabled()) {
			return;
		}
		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			if (tryFakeCrash(player, false)) {
				nextFakeCrashAt = tickCounter + 72000;
				return;
			}
		}
		nextFakeCrashAt = tickCounter + 1200;
	}

	public static boolean forceFakeCrash(ServerPlayer player) {
		return tryFakeCrash(player, true);
	}

	private static boolean tryFakeCrash(ServerPlayer player, boolean forced) {
		if (!EklipseConfig.fakeCrashEnabled()
				|| FAKE_CRASH_DONE.contains(player.getUUID())
				|| player.getDeltaMovement().y < -0.5 || player.isInWater()
				|| ReserveDimension.isReserve(player.level())) {
			return false;
		}
		if (!forced && PlayerMemory.get(player, "visites")
				+ PlayerMemory.get(player, "etiquettes")
				+ PlayerMemory.get(player, "clochette") < 3) {
			return false;
		}
		if (player.level() instanceof ServerLevel level) {
			var box = new net.minecraft.world.phys.AABB(player.blockPosition())
					.inflate(16, 8, 16);
			boolean hostile = !level.getEntities(player, box,
					e -> e instanceof net.minecraft.world.entity.monster.Monster
							&& !(e instanceof com.lefilou.projecteklipse.entity.ClientPenguin)
							&& !e.isRemoved()).isEmpty();
			if (hostile) {
				return false;
			}
		}
		if (!ServerPlayNetworking.canSend(player, FakeCrashPayload.TYPE)) {
			return false;
		}
		FAKE_CRASH_DONE.add(player.getUUID());
		ServerPlayNetworking.send(player,
				new FakeCrashPayload(player.getGameProfile().name()));
		player.level().playSound(null, player.blockPosition(),
				ModSounds.FLUORESCENT_BUZZ, SoundSource.HOSTILE, 0.6f, 0.5f);
		PlayerMemory.increment(player, "faux_crash");
		HorrorFiles.report("Le sujet " + player.getGameProfile().name()
				+ " a cru que le jeu avait planté. Le jeu allait très bien.");
		phoneContext("Tu peux fermer le jeu. La Galerie, elle, reste ouverte.");
		return true;
	}

	// ---------- Article manquant en vitrine (version sûre) ----------

	/** Éclipse partielle près du magasin : un objet de l'inventaire
	 *  est « en vitrine » avec un prix, case « VENDU ». Version sûre
	 *  documentée : affichage seulement, aucun objet retiré, donc
	 *  aucun risque de perte. */
	private static void tickVitrine(MinecraftServer server) {
		if (tickCounter % 200 != 0 || EclipseCycle.phase()
				!= EclipseCycle.Phase.PARTIELLE) {
			return;
		}
		var origin = com.lefilou.projecteklipse.world.StoreGenerator.storeOrigin();
		if (origin == null) {
			return;
		}
		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			if (player.blockPosition().distSqr(origin) > 30 * 30
					|| tickCounter < VITRINE_AT.getOrDefault(player.getUUID(), 0)) {
				continue;
			}
			String item = PlayerMemory.getString(player, "dernier_objet");
			if (item.isBlank()) {
				continue;
			}
			VITRINE_AT.put(player.getUUID(), tickCounter + 24000);
			player.sendSystemMessage(Component.literal(
					"§8[Vitrine] §7" + item + " — prix : ton nom. §cVENDU§7. "
							+ "Il est toujours dans ton inventaire. Vérifie. Lentement."));
			PlayerMemory.increment(player, "vitrine");
		}
	}

	// ---------- Cinématique village ----------

	/** Détection légère : villageois proches comptés toutes les
	 *  5 s, aucun scan de blocs. Visite, départ d'environ 1 à
	 *  2 chunks, ordre de revenir, retour en chaos cosmétique,
	 *  pingouin au milieu, écran noir clignotant, disparition.
	 *  Cooldown global 20 min, un même village une seule fois
	 *  par session. Aucun bloc détruit. */
	private static void tickVillage(MinecraftServer server) {
		if (tickCounter % 100 != 0 && VILLAGES.values().stream()
				.noneMatch(st -> st.stage >= 2)) {
			return;
		}
		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			if (ReserveDimension.isReserve(player.level())
					|| !(player.level() instanceof ServerLevel level)) {
				continue;
			}
			VillageState state = VILLAGES.get(player.getUUID());
			if (state == null) {
				if (tickCounter % 100 != 0 || tickCounter < villageCooldownUntil) {
					continue;
				}
				BlockPos center = villageCenterNear(level, player);
				if (center == null || VILLAGES_DONE.contains(villageKey(center))) {
					continue;
				}
				state = new VillageState();
				state.center = center;
				state.stage = 0;
				state.stageTick = tickCounter;
				VILLAGES.put(player.getUUID(), state);
				continue;
			}
			double dist = Math.sqrt(player.blockPosition().distSqr(state.center));
			switch (state.stage) {
				case 0 -> {
					// Pré-chaos (v0.10, Kimi) : après ~60 s dans le
					// village, les villageois regardent le joueur et
					// une cloche sonne seule. Aucun bloc touché.
					if (!state.preChaos && tickCounter - state.stageTick > 1200
							&& dist < 24) {
						state.preChaos = true;
						var box = new net.minecraft.world.phys.AABB(state.center)
								.inflate(32, 16, 32);
						for (var villager : level.getEntities(player, box,
								e -> !e.isRemoved() && isVillager(e))) {
							villager.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, player.position());
						}
						level.playSound(null, state.center,
								ModSounds.INTERCOM_CHIME, SoundSource.AMBIENT, 0.6f, 0.8f);
						player.sendSystemMessage(Component.literal(
								"§8[Interphone] §7Ils te regardent. Ils ne regardaient personne, avant."));
					}
					if (dist > 32) { // ~2 chunks : ordre de revenir
						state.stage = 1;
						state.stageTick = tickCounter;
						player.sendSystemMessage(Component.literal(
								"§8[Interphone] §7Revenez. Votre article vous attend."));
						CompanionServer.emit("vibrate",
								"Reviens au village. Tout de suite.");
						level.playSound(null, player.blockPosition(),
								ModSounds.INTERCOM_CHIME, SoundSource.HOSTILE, 0.8f, 0.7f);
					}
				}
				case 1 -> {
					if (dist < 24) {
						startVillageChaos(player, level, state);
					} else if (tickCounter - state.stageTick > 12000) {
						VILLAGES.remove(player.getUUID());
					}
				}
				case 2 -> {
					chaosParticles(level, state.center);
					if (state.penguin != null && !state.penguin.isRemoved()) {
						state.penguin.lookAt(player, 30.0f, 30.0f);
					}
					if (dist < 10 || tickCounter - state.stageTick > 240) {
						state.stage = 3;
						state.stageTick = tickCounter;
						boolean flicker = EklipseConfig.screamerEnabled();
						if (ServerPlayNetworking.canSend(player, BlackoutPayload.TYPE)) {
							ServerPlayNetworking.send(player, new BlackoutPayload(flicker));
						}
						glitchAllScreens(player, "Il était au milieu du village.");
						level.playSound(null, player.blockPosition(),
								ModSounds.SCREAMER_STING, SoundSource.HOSTILE, 0.7f, 0.8f);
					}
				}
				case 3 -> {
					// Le pingouin disparaît pendant le noir clignotant.
					if (tickCounter - state.stageTick >= 32) { // noir fini, puis il n'est plus là
						if (state.penguin != null && !state.penguin.isRemoved()) {
							state.penguin.discard();
						}
						for (var villager : state.namedVillagers) {
							if (!villager.isRemoved()) {
								villager.setCustomName(null);
								villager.setCustomNameVisible(false);
							}
						}
						VILLAGES_DONE.add(villageKey(state.center));
						VILLAGES.remove(player.getUUID());
						villageCooldownUntil = tickCounter + 24000;
						PlayerMemory.increment(player, "villages");
						VILLAGE_BELL_AT.put(player.getUUID(), tickCounter + 6000);
						phoneContext("Il n'est pas resté au village.");
						phoneDelayed("La cloche du village sonne encore.");
						HorrorFiles.report("Le sujet " + player.getGameProfile().name()
								+ " est revenu au village. Le village l'attendait.");
						player.sendSystemMessage(Component.literal(
								"§8[Interphone] §7Merci de votre visite. Le village va très bien. Il n'y avait personne au milieu."));
					}
				}
				default -> VILLAGES.remove(player.getUUID());
			}
		}
	}

	/** EntityType.VILLAGER n'existe plus en 26.3 : on passe par
	 *  la clé de registre, vérifié dans le vrai client.jar. */
	private static boolean isVillager(net.minecraft.world.entity.Entity entity) {
		return net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE
				.getKey(entity.getType()).getPath().equals("villager");
	}

	private static long villageKey(BlockPos center) {
		return ((long) (center.getX() >> 6) << 32) | (center.getZ() >> 6 & 0xffffffffL);
	}

	/** Centre approximatif d'un village proche : au moins 3
	 *  villageois dans 48 blocs, centroïde de leurs positions. */
	private static BlockPos villageCenterNear(ServerLevel level, ServerPlayer player) {
		var box = new net.minecraft.world.phys.AABB(player.blockPosition())
				.inflate(48, 24, 48);
		var villagers = level.getEntities(player, box,
				e -> !e.isRemoved() && isVillager(e));
		if (villagers.size() < 3) {
			return null;
		}
		double x = 0, y = 0, z = 0;
		for (var villager : villagers) {
			x += villager.getX();
			y += villager.getY();
			z += villager.getZ();
		}
		BlockPos center = BlockPos.containing(
				x / villagers.size(), y / villagers.size(), z / villagers.size());
		return player.blockPosition().distSqr(center) < 24 * 24 ? center : null;
	}

	private static void startVillageChaos(ServerPlayer player, ServerLevel level,
			VillageState state) {
		state.stage = 2;
		state.stageTick = tickCounter;
		player.sendSystemMessage(Component.literal(
				"§8[Interphone] §7Tu es revenu. Regarde au milieu du village. Ton jeu ne t'appartient plus."));
		glitchAllScreens(player, "Le village a changé. Ton jeu ne t'appartient plus.");
		CompanionServer.emit("vibrate", "Regarde au milieu du village.");
		// Villageois en panique, sans dégâts ni destruction.
		// Têtes pingouins (v0.10, DeepSeek) : version sûre, nom
		// « CLIENT » visible pendant le chaos, retiré après le noir.
		// Aucune texture de villageois modifiée.
		var box = new net.minecraft.world.phys.AABB(state.center).inflate(32, 16, 32);
		for (var villager : level.getEntities(player, box,
				e -> !e.isRemoved() && isVillager(e))) {
			double dx = villager.getX() - state.center.getX();
			double dz = villager.getZ() - state.center.getZ();
			double len = Math.max(1.0, Math.sqrt(dx * dx + dz * dz));
			villager.setDeltaMovement(dx / len * 0.45, 0.12, dz / len * 0.45);
			villager.setCustomName(Component.literal("CLIENT"));
			villager.setCustomNameVisible(true);
			state.namedVillagers.add(villager);
		}
		int groundY = level.getHeight(
				net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
				state.center.getX(), state.center.getZ());
		var penguin = ModEntities.CLIENT_PENGUIN.create(level,
				net.minecraft.world.entity.EntitySpawnReason.EVENT);
		if (penguin != null) {
			penguin.setPos(state.center.getX() + 0.5, groundY, state.center.getZ() + 0.5);
			penguin.setStatue(true);
			penguin.setPermanentlyInvulnerable(true);
			if (level.addFreshEntity(penguin)) {
				state.penguin = penguin;
			}
		}
		chaosParticles(level, state.center);
		level.playSound(null, state.center, ModSounds.PENGUIN_MURMUR,
				SoundSource.HOSTILE, 1.2f, 0.6f);
	}

	/** Chaos cosmétique : fumée, braises, étincelles. Aucun feu,
	 *  aucun bloc touché, tout se dissipe tout seul. */
	private static void chaosParticles(ServerLevel level, BlockPos center) {
		if (tickCounter % 10 != 0) {
			return;
		}
		level.sendParticles(net.minecraft.core.particles.ParticleTypes.LARGE_SMOKE,
				center.getX() + 0.5, center.getY() + 2, center.getZ() + 0.5,
				24, 10, 3, 10, 0.02);
		level.sendParticles(net.minecraft.core.particles.ParticleTypes.FLAME,
				center.getX() + 0.5, center.getY() + 1, center.getZ() + 0.5,
				16, 8, 2, 8, 0.01);
		level.sendParticles(net.minecraft.core.particles.ParticleTypes.ELECTRIC_SPARK,
				center.getX() + 0.5, center.getY() + 3, center.getZ() + 0.5,
				20, 9, 3, 9, 0.05);
	}

	/** Cinématique village forcée pour tester, devant le joueur. */
	public static boolean forceVillage(ServerPlayer player) {
		if (!(player.level() instanceof ServerLevel level)
				|| ReserveDimension.isReserve(level)) {
			return false;
		}
		VillageState old = VILLAGES.remove(player.getUUID());
		if (old != null && old.penguin != null && !old.penguin.isRemoved()) {
			old.penguin.discard();
		}
		var look = player.getLookAngle();
		VillageState state = new VillageState();
		state.center = BlockPos.containing(
				player.getX() + look.x * 14, player.getY(), player.getZ() + look.z * 14);
		VILLAGES.put(player.getUUID(), state);
		startVillageChaos(player, level, state);
		return true;
	}

	// ---------- Corruption de chunk ----------

	/** Rare : premier passage après ~5 min, puis cooldown
	 *  15 à 30 min. Un chunk à 2-3 chunks du joueur, jamais le
	 *  sien, jamais près du magasin ni dans la Réserve. Au plus
	 *  48 blocs de surface remplacés par des blocs de la Galerie,
	 *  sauvegardés puis restaurés après 20 s, à la déconnexion
	 *  du joueur concerné ou à l'arrêt du serveur. */
	private static void tickCorruption(MinecraftServer server) {
		if (corruption != null) {
			if (tickCounter >= corruption.restoreTick) {
				restoreCorruption();
				nextCorruptionAt = tickCounter + 18000
						+ server.overworld().getRandom().nextInt(18000);
			} else if (tickCounter % 20 == 0) {
				corruption.level.sendParticles(
						net.minecraft.core.particles.ParticleTypes.ELECTRIC_SPARK,
						corruption.center.getX() + 0.5, corruption.center.getY() + 2,
						corruption.center.getZ() + 0.5, 30, 7, 3, 7, 0.08);
			}
			return;
		}
		if (tickCounter < nextCorruptionAt) {
			return;
		}
		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			if (player.level() instanceof ServerLevel level
					&& !ReserveDimension.isReserve(level)
					&& startCorruption(player, level)) {
				return;
			}
		}
		nextCorruptionAt = tickCounter + 2400;
	}

	/** Corruption forcée pour tester, hors cooldown. */
	public static boolean forceCorruption(ServerPlayer player) {
		return player.level() instanceof ServerLevel level
				&& !ReserveDimension.isReserve(level)
				&& corruption == null && startCorruption(player, level);
	}

	private static boolean startCorruption(ServerPlayer player, ServerLevel level) {
		var random = level.getRandom();
		int chunkX = (player.blockPosition().getX() >> 4)
				+ (random.nextBoolean() ? 1 : -1) * (2 + random.nextInt(2));
		int chunkZ = (player.blockPosition().getZ() >> 4)
				+ (random.nextBoolean() ? 1 : -1) * (2 + random.nextInt(2));
		BlockPos center = new BlockPos(chunkX * 16 + 8, player.blockPosition().getY(),
				chunkZ * 16 + 8);
		var origin = com.lefilou.projecteklipse.world.StoreGenerator.storeOrigin();
		if (origin != null && center.distSqr(origin) < 80 * 80) {
			return false;
		}
		Corruption event = new Corruption();
		event.level = level;
		event.owner = player.getUUID();
		event.center = center;
		event.restoreTick = tickCounter + 400;
		int maxBlocks = EklipseConfig.screamerEnabled() ? 48 : 24;
		var replacements = new net.minecraft.world.level.block.state.BlockState[] {
				com.lefilou.projecteklipse.block.ModBlocks.GALLERY_WALL.defaultBlockState(),
				com.lefilou.projecteklipse.block.ModBlocks.COLD_FLOOR.defaultBlockState(),
				com.lefilou.projecteklipse.block.ModBlocks.ECLIPSE_LAMP.defaultBlockState()};
		for (int dx = 0; dx < 16 && event.saved.size() < maxBlocks; dx += 2) {
			for (int dz = 0; dz < 16 && event.saved.size() < maxBlocks; dz += 2) {
				if (random.nextInt(3) == 0) {
					continue;
				}
				int x = chunkX * 16 + dx;
				int z = chunkZ * 16 + dz;
				int y = level.getHeight(
						net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
						x, z) - 1;
				BlockPos pos = new BlockPos(x, y, z);
				var state = level.getBlockState(pos);
				if (!corruptible(state)) {
					continue;
				}
				var replacement = replacements[random.nextInt(replacements.length)];
				event.saved.add(new SavedBlock(pos, state, replacement));
				level.setBlock(pos, replacement, 3);
			}
		}
		if (event.saved.isEmpty()) {
			return false;
		}
		corruption = event;
		player.sendSystemMessage(Component.literal(
				"§8[Interphone] §7Un chunk proche vient de se corrompre. La Galerie déborde. Ton jeu ne t'appartient plus."));
		glitchAllScreens(player, "Un chunk vient de se corrompre.");
		level.playSound(null, center, ModSounds.FLUORESCENT_BUZZ,
				SoundSource.HOSTILE, 1.0f, 0.6f);
		return true;
	}

	/** Jamais de bloc-entité, fluide, bedrock, portail ou bloc du mod. */
	private static boolean corruptible(
			net.minecraft.world.level.block.state.BlockState state) {
		if (state.isAir() || state.hasBlockEntity()
				|| !state.getFluidState().isEmpty()) {
			return false;
		}
		var block = state.getBlock();
		if (block == net.minecraft.world.level.block.Blocks.BEDROCK
				|| block == net.minecraft.world.level.block.Blocks.BARRIER
				|| block == net.minecraft.world.level.block.Blocks.NETHER_PORTAL
				|| block == net.minecraft.world.level.block.Blocks.END_PORTAL) {
			return false;
		}
		return !net.minecraft.core.registries.BuiltInRegistries.BLOCK
				.getKey(block).getNamespace()
				.equals(com.lefilou.projecteklipse.ProjectEklipse.MOD_ID);
	}

	/** Restauration exacte, seulement si le bloc est encore le
	 *  nôtre : un changement du joueur pendant l'événement gagne. */
	private static void restoreCorruption() {
		if (corruption == null) {
			return;
		}
		for (SavedBlock saved : corruption.saved) {
			if (corruption.level.getBlockState(saved.pos()).equals(saved.replacement())) {
				corruption.level.setBlock(saved.pos(), saved.original(), 3);
			}
		}
		corruption = null;
	}


	// ---------- Monde de poche ----------

	/** Rare : premier passage après ~10 min, puis cooldown
	 *  12 à 25 min. Notification creepy, puis téléportation dans
	 *  une poche fermée de la Réserve, loin de tout. Objectif :
	 *  arracher 3 étiquettes cachées et passer à la caisse
	 *  miniature. Retour exact à l'origine. Secours : retour
	 *  automatique après 8 min, /eklipse secours après 3 min,
	 *  mort ou reconnexion hors poche = état nettoyé. */
	private static void tickPocket(MinecraftServer server) {
		for (var entry : new ArrayList<>(POCKETS.entrySet())) {
			ServerPlayer player = server.getPlayerList().getPlayer(entry.getKey());
			PocketState state = entry.getValue();
			if (player == null) {
				continue;
			}
			if (state.stage == 0 && tickCounter - state.stageTick >= 60) {
				enterPocket(player, state);
			} else if (state.stage == 1) {
				if (!ReserveDimension.isReserve(player.level())
						|| player.blockPosition().distSqr(POCKET_CENTER) > 64 * 64) {
					// Mort/respawn ou sortie externe : pas de softlock.
					POCKETS.remove(entry.getKey());
					continue;
				}
				int inside = tickCounter - state.stageTick;
				if (inside == 4800) {
					player.sendSystemMessage(Component.literal(
							"§8[Interphone] §7La poche se referme dans 4 minutes. Trouve les étiquettes."));
				}
				if (inside >= 9600) {
					player.sendSystemMessage(Component.literal(
							"§8[Interphone] §7Temps écoulé. La Galerie te rend, pour cette fois."));
					exitPocket(player, false);
				}
			}
		}
		if (tickCounter < nextPocketAt || !POCKETS.isEmpty()
				|| corruption != null || !EklipseConfig.hasConsent()
				|| VILLAGES.values().stream().anyMatch(st -> st.stage >= 1)) {
			return;
		}
		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			if (!ReserveDimension.isReserve(player.level())
					&& startPocket(player)) {
				return;
			}
		}
		nextPocketAt = tickCounter + 2400;
	}

	/** Poche forcée pour tester, hors cooldown. */
	public static boolean forcePocket(ServerPlayer player) {
		return !ReserveDimension.isReserve(player.level())
				&& !POCKETS.containsKey(player.getUUID()) && startPocket(player);
	}

	private static boolean startPocket(ServerPlayer player) {
		PocketState state = new PocketState();
		state.originDimension = player.level().dimension();
		state.originPos = player.position();
		state.originYaw = player.getYRot();
		state.originPitch = player.getXRot();
		state.baselineTags = ReserveDimension.countTags(player);
		state.stage = 0;
		state.stageTick = tickCounter;
		POCKETS.put(player.getUUID(), state);
		player.sendSystemMessage(Component.literal(
				"§8[Notification] §7La Galerie t'a choisi, " + player.getGameProfile().name()
						+ ". Ton jeu ne t'appartient plus. Ne bouge pas. Elle arrive."));
		glitchAllScreens(player,
				"NOTIFICATION — Ton jeu ne t'appartient plus. Ne bouge pas.");
		player.level().playSound(null, player.blockPosition(),
				ModSounds.INTERCOM_CHIME, SoundSource.HOSTILE, 1.0f, 0.5f);
		nextPocketAt = tickCounter + 14400
				+ player.level().getRandom().nextInt(15600);
		return true;
	}

	private static void enterPocket(ServerPlayer player, PocketState state) {
		ServerLevel reserve = player.level().getServer().getLevel(ReserveDimension.RESERVE);
		if (reserve == null) {
			POCKETS.remove(player.getUUID());
			return;
		}
		buildPocket(reserve);
		state.stage = 1;
		state.stageTick = tickCounter;
		if (ServerPlayNetworking.canSend(player, BlackoutPayload.TYPE)) {
			ServerPlayNetworking.send(player,
					new BlackoutPayload(EklipseConfig.screamerEnabled()));
		}
		player.teleport(new net.minecraft.world.level.portal.TeleportTransition(
				reserve, new net.minecraft.world.phys.Vec3(
						POCKET_CENTER.getX() + 0.5, POCKET_CENTER.getY(),
						POCKET_CENTER.getZ() + 0.5),
				net.minecraft.world.phys.Vec3.ZERO, state.originYaw, state.originPitch,
				java.util.Set.of(),
				net.minecraft.world.level.portal.TeleportTransition.DO_NOTHING));
		player.sendSystemMessage(Component.literal(
				"§8[Interphone] §7Bienvenue dans la poche. Arrache " + POCKET_TAGS
						+ " étiquettes cachées, puis passe à la caisse. Aucune autre sortie."));
		CompanionServer.emit("vibrate", "Tu es dans la poche. 3 étiquettes, puis la caisse.");
	}

	/** Petite pièce fermée 17x17, reconstruite à chaque événement :
	 *  sol froid, murs, plafonniers, étagères, 3 articles étiquetés
	 *  aux coins, caisse miniature, un mannequin qui regarde. */
	private static void buildPocket(ServerLevel level) {
		int cx = POCKET_CENTER.getX();
		int cy = POCKET_CENTER.getY() - 1;
		int cz = POCKET_CENTER.getZ();
		var floor = com.lefilou.projecteklipse.block.ModBlocks.COLD_FLOOR.defaultBlockState();
		var wall = com.lefilou.projecteklipse.block.ModBlocks.GALLERY_WALL.defaultBlockState();
		var ceiling = com.lefilou.projecteklipse.block.ModBlocks.CEILING_PANEL.defaultBlockState();
		var lamp = com.lefilou.projecteklipse.block.ModBlocks.ECLIPSE_LAMP.defaultBlockState();
		var shelf = com.lefilou.projecteklipse.block.ModBlocks.AISLE_SHELF.defaultBlockState();
		var article = com.lefilou.projecteklipse.block.ModBlocks.ARTICLE.defaultBlockState();
		var air = net.minecraft.world.level.block.Blocks.AIR.defaultBlockState();
		for (int dx = -8; dx <= 8; dx++) {
			for (int dz = -8; dz <= 8; dz++) {
				boolean edge = Math.abs(dx) == 8 || Math.abs(dz) == 8;
				level.setBlock(new BlockPos(cx + dx, cy, cz + dz), floor, 3);
				level.setBlock(new BlockPos(cx + dx, cy + 6, cz + dz),
						(dx % 4 == 0 && dz % 4 == 0) ? lamp : ceiling, 3);
				for (int y = 1; y <= 5; y++) {
					var state = edge ? wall : air;
					if (!edge && y <= 3 && (dx == -5 || dx == 5) && dz % 3 == 0) {
						state = shelf;
					}
					level.setBlock(new BlockPos(cx + dx, cy + y, cz + dz), state, 3);
				}
			}
		}
		// Les 3 étiquettes à résoudre, aux coins, à hauteur de main.
		level.setBlock(new BlockPos(cx - 7, cy + 2, cz - 7), article, 3);
		level.setBlock(new BlockPos(cx + 7, cy + 2, cz - 7), article, 3);
		level.setBlock(new BlockPos(cx, cy + 2, cz + 7), article, 3);
		// Pièce impossible simple (v0.10, ChatGPT) : quatre portes
		// de réserve qui ne mènent nulle part, miniature de Galerie.
		level.setBlock(new BlockPos(cx - 7, cy + 2, cz),
				com.lefilou.projecteklipse.block.ModBlocks.RESERVE_DOOR.defaultBlockState(), 3);
		level.setBlock(new BlockPos(cx + 7, cy + 2, cz),
				com.lefilou.projecteklipse.block.ModBlocks.RESERVE_DOOR.defaultBlockState(), 3);
		level.setBlock(new BlockPos(cx, cy + 2, cz + 7),
				com.lefilou.projecteklipse.block.ModBlocks.RESERVE_DOOR.defaultBlockState(), 3);
		// Caisse miniature de sortie, près du mur sud.
		level.setBlock(new BlockPos(cx, cy + 1, cz - 6),
				com.lefilou.projecteklipse.block.ModBlocks.CHECKOUT_COUNTER.defaultBlockState(), 3);
		level.setBlock(new BlockPos(cx, cy + 2, cz - 6),
				com.lefilou.projecteklipse.block.ModBlocks.EXIT_CHECKOUT.defaultBlockState(), 3);
		level.setBlock(new BlockPos(cx + 2, cy + 1, cz - 6),
				com.lefilou.projecteklipse.block.ModBlocks.SERVICE_BELL.defaultBlockState(), 3);
		var penguin = ModEntities.CLIENT_PENGUIN.create(level,
				net.minecraft.world.entity.EntitySpawnReason.EVENT);
		if (penguin != null) {
			penguin.setPos(cx - 3.5, cy + 1, cz - 3.5);
			penguin.setStatue(true);
			penguin.setPermanentlyInvulnerable(true);
			level.addFreshEntity(penguin);
		}
	}

	public static boolean inPocket(ServerPlayer player) {
		PocketState state = POCKETS.get(player.getUUID());
		return state != null && state.stage == 1;
	}

	/** Plafond d'étiquettes pendant la poche : celles d'avant + 3. */
	public static int pocketTagCap(ServerPlayer player) {
		PocketState state = POCKETS.get(player.getUUID());
		return state == null ? ReserveDimension.TAGS_REQUIRED
				: state.baselineTags + POCKET_TAGS;
	}

	/** Caisse de la poche : résolution seulement avec les 3. */
	public static boolean tryPocketExit(ServerPlayer player) {
		PocketState state = POCKETS.get(player.getUUID());
		if (state == null || state.stage != 1) {
			return false;
		}
		int found = ReserveDimension.countTags(player) - state.baselineTags;
		if (found < POCKET_TAGS) {
			player.sendSystemMessage(Component.literal(
					"§b[Caisse] §7La poche reste fermée : " + Math.max(0, found)
							+ "/" + POCKET_TAGS + " étiquettes de la poche."));
			return true;
		}
		// Paiement : les 3 étiquettes de la poche sont consommées,
		// l'inventaire d'origine est préservé.
		int toRemove = POCKET_TAGS;
		var inventory = player.getInventory();
		for (int i = 0; i < inventory.getContainerSize() && toRemove > 0; i++) {
			var stack = inventory.getItem(i);
			if (stack.getItem() == com.lefilou.projecteklipse.item.ModItems.PRICE_TAG) {
				int taken = Math.min(toRemove, stack.getCount());
				stack.shrink(taken);
				toRemove -= taken;
			}
		}
		player.sendSystemMessage(Component.literal(
				"§b[Caisse] §7Résolu. La poche te rend exactement où elle t'a pris."));
		exitPocket(player, true);
		return true;
	}

	/** Secours anti-softlock : après 3 min dans la poche, ou si
	 *  l'état a été perdu (redémarrage) mais le joueur est dedans. */
	public static boolean rescuePocket(ServerPlayer player) {
		PocketState state = POCKETS.get(player.getUUID());
		if (state != null && state.stage == 1
				&& tickCounter - state.stageTick >= 3600) {
			exitPocket(player, false);
			return true;
		}
		if (state == null && ReserveDimension.isReserve(player.level())
				&& player.blockPosition().distSqr(POCKET_CENTER) < 32 * 32) {
			ServerLevel overworld = player.level().getServer().overworld();
			player.teleport(new net.minecraft.world.level.portal.TeleportTransition(
					overworld,
					net.minecraft.world.phys.Vec3.atBottomCenterOf(
							overworld.getRespawnData().pos()),
					net.minecraft.world.phys.Vec3.ZERO, player.getYRot(), player.getXRot(),
					java.util.Set.of(),
					net.minecraft.world.level.portal.TeleportTransition.DO_NOTHING));
			player.sendSystemMessage(Component.literal(
					"§8[Interphone] §7Secours. La poche t'a recraché au spawn."));
			return true;
		}
		return false;
	}

	/** Reconnexion dans la poche sans état (redémarrage serveur) :
	 *  secours automatique, jamais coincé pour toujours. */
	public static void onJoinPocketCheck(ServerPlayer player) {
		if (!POCKETS.containsKey(player.getUUID())
				&& ReserveDimension.isReserve(player.level())
				&& player.blockPosition().distSqr(POCKET_CENTER) < 32 * 32) {
			rescuePocket(player);
		}
	}

	private static void exitPocket(ServerPlayer player, boolean solved) {
		// Objet de poche « ??? » (v0.10, Kimi) : version sûre, pas
		// d'objet impossible à jeter qui bloquerait l'inventaire.
		// La carte de fidélité porte le message, qui change à
		// chaque retour de poche.
		if (solved) {
			int returns = PlayerMemory.increment(player, "poche_retours");
			String[] descriptions = {
					"§8[???] §7Un article sans prix est dans ta poche. Tu ne te souviens pas de l'avoir pris.",
					"§8[???] §7L'article sans prix a changé de rayon. Tout seul.",
					"§8[???] §7L'article sans prix porte ton nom, écrit à l'envers.",
					"§8[???] §7IL FAUT RAPPORTER."};
			player.sendSystemMessage(Component.literal(
					descriptions[Math.min(returns - 1, descriptions.length - 1)]));
		}
		PocketState state = POCKETS.remove(player.getUUID());
		if (state == null) {
			return;
		}
		ServerLevel origin = player.level().getServer().getLevel(state.originDimension);
		if (origin == null) {
			origin = player.level().getServer().overworld();
		}
		if (ServerPlayNetworking.canSend(player, BlackoutPayload.TYPE)) {
			ServerPlayNetworking.send(player,
					new BlackoutPayload(EklipseConfig.screamerEnabled()));
		}
		player.teleport(new net.minecraft.world.level.portal.TeleportTransition(
				origin, state.originPos, net.minecraft.world.phys.Vec3.ZERO,
				state.originYaw, state.originPitch, java.util.Set.of(),
				net.minecraft.world.level.portal.TeleportTransition.DO_NOTHING));
		CompanionServer.emit("message", solved
				? "Poche résolue. Tu es revenu." : "La poche t'a rendu.");
	}


	// ---------- Cinématique d'approche de la fin (vidéo) ----------

	/** Lance la cinématique d'approche de la fin, pensée pour la vidéo : magasin, Réserve, pingouins,
	 *  éclipse, interphone, fondu noir (clignotant seulement si le
	 *  screamer est activé, fondu simple sinon), puis retour exact
	 *  à l'origine. Aucun bloc détruit, inventaire jamais touché.
	 *  Refusée si déjà en cours, en poche, ou en cooldown (5 min). */
	public static boolean startCinematic(ServerPlayer player) {
		if (CINEMATICS.containsKey(player.getUUID())
				|| POCKETS.containsKey(player.getUUID())
				|| !(player.level() instanceof ServerLevel)) {
			return false;
		}
		Integer cooldownUntil = CINEMATIC_COOLDOWN.get(player.getUUID());
		if (cooldownUntil != null && tickCounter < cooldownUntil) {
			return false;
		}
		CinematicState state = new CinematicState();
		state.originDimension = player.level().dimension();
		state.originPos = player.position();
		state.originYaw = player.getYRot();
		state.originPitch = player.getXRot();
		state.startTick = tickCounter;
		state.step = 0;
		CINEMATICS.put(player.getUUID(), state);
		CINEMATIC_COOLDOWN.put(player.getUUID(),
				tickCounter + CINEMATIC_COOLDOWN_TICKS);
		spawnCinematicPenguins(player, state);
		if (ServerPlayNetworking.canSend(player, CinematicPayload.TYPE)) {
			ServerPlayNetworking.send(player, new CinematicPayload(true,
					state.originPos.x, state.originPos.y, state.originPos.z,
					state.originYaw, state.originPitch, 0));
		}
		player.sendSystemMessage(Component.literal(
				"§8[Interphone] §7La Galerie Éclipse va bientôt fermer. "
						+ "Caméra détachée : /eklipse secours annule."));
		player.level().playSound(null, player.blockPosition(),
				ModSounds.INTERCOM_CHIME, SoundSource.HOSTILE, 0.9f, 0.6f);
		CompanionServer.emit("vibrate",
				"PROJECT: EKLIPSE — teaser. Ton téléphone vibre tout seul.");
		HorrorFiles.appendJournal(player.getGameProfile().name()
				+ " a lancé la cinématique d'approche de la fin (vidéo).");
		return true;
	}

	/** Plan teaser séparé (v0.10) : mise en scène par plan pour
	 *  filmer proprement, montage vidéo ensuite. Voir
	 *  docs/TEASER-v0.10.md. Même caméra détachée, un seul plan. */
	public static boolean startPlan(ServerPlayer player, int shot) {
		if (shot < 1 || shot > 10 || CINEMATICS.containsKey(player.getUUID())
				|| POCKETS.containsKey(player.getUUID())
				|| !(player.level() instanceof ServerLevel)) {
			return false;
		}
		CinematicState state = new CinematicState();
		state.originDimension = player.level().dimension();
		state.originPos = player.position();
		state.originYaw = player.getYRot();
		state.originPitch = player.getXRot();
		state.startTick = tickCounter;
		state.step = 99;
		state.shot = shot;
		CINEMATICS.put(player.getUUID(), state);
		spawnCinematicPenguins(player, state);
		if (ServerPlayNetworking.canSend(player, CinematicPayload.TYPE)) {
			ServerPlayNetworking.send(player, new CinematicPayload(true,
					state.originPos.x, state.originPos.y, state.originPos.z,
					state.originYaw, state.originPitch, shot));
		}
		// Libellés de tournage seulement (chat, pas incrustés) :
		// storyboard 80 s validé, image avant texte, voix minimales.
		String[] labels = {
				"plan 1/10 — noir, éclipse dorée (0:00-0:08), aucun texte",
				"plan 2/10 — grand plan Galerie (0:08-0:18), voix : Nous sommes ouverts",
				"plan 3/10 — rayons, mannequin tourne la tête (0:18-0:28)",
				"plan 4/10 — Réserve, étiquette, plafonniers (0:28-0:40)",
				"plan 5/10 — porte Réserve, travelling arrière (0:28-0:40)",
				"plan 6/10 — climax contre-plongée (0:40-0:52), voix : Vous n'êtes pas un client",
				"plan 7/10 — éclipse totale, clients avancent (0:40-0:52)",
				"plan 8/10 — noir téléphone (0:52-1:02), Ne te retourne pas",
				"plan 9/10 — respiration, mannequins tournent la tête (1:02-1:12)",
				"plan 10/10 — logo noir (1:12-1:20), voix : …vous êtes en rayon, 2027 au montage"};
		player.sendSystemMessage(Component.literal("§8[Teaser] §7"
				+ labels[shot - 1] + " §8(/eklipse secours annule)"));
		switch (shot) {
			case 1 -> player.level().playSound(null, player.blockPosition(),
					ModSounds.INTERCOM_CHIME, SoundSource.AMBIENT, 0.5f, 0.7f);
			case 2 -> {
				player.level().playSound(null, player.blockPosition(),
						ModSounds.MUZAK_HUM, SoundSource.AMBIENT, 0.5f, 0.9f);
				player.sendSystemMessage(Component.literal(
						"§8[Interphone] §7Nous sommes ouverts."));
			}
			case 4, 5 -> player.level().playSound(null, player.blockPosition(),
					ModSounds.FLUORESCENT_BUZZ, SoundSource.HOSTILE, 0.8f, 0.6f);
			case 6 -> player.sendSystemMessage(Component.literal(
					"§8[Interphone] §7Vous n'êtes pas un client."));
			case 8 -> CompanionServer.emit("context",
					"Ne te retourne pas");
			case 10 -> player.level().playSound(null, player.blockPosition(),
					ModSounds.INTERCOM_CHIME, SoundSource.HOSTILE, 0.9f, 0.6f);
			default -> {
			}
		}
		return true;
	}

	public static boolean inCinematic(ServerPlayer player) {
		return CINEMATICS.containsKey(player.getUUID());
	}

	/** Annulation propre : pingouins retirés, retour exact à
	 *  l'origine, aucun bloc ni inventaire touché. */
	public static boolean cancelCinematic(ServerPlayer player) {
		CinematicState state = CINEMATICS.remove(player.getUUID());
		if (state == null) {
			return false;
		}
		endCinematic(player, state, false);
		return true;
	}

	private static void tickCinematic(MinecraftServer server) {
		for (var entry : new ArrayList<>(CINEMATICS.entrySet())) {
			ServerPlayer player = server.getPlayerList().getPlayer(entry.getKey());
			CinematicState state = entry.getValue();
			if (player == null) {
				continue;
			}
			if (!player.isAlive()
					|| !player.level().dimension().equals(state.originDimension)) {
				// Mort ou changement de dimension : on nettoie sans
				// téléporter, jamais de softlock ni de retour forcé.
				CINEMATICS.remove(entry.getKey());
				discardCinematicPenguins(state);
				if (ServerPlayNetworking.canSend(player, CinematicPayload.TYPE)) {
					ServerPlayNetworking.send(player, new CinematicPayload(false,
							state.originPos.x, state.originPos.y, state.originPos.z,
							state.originYaw, state.originPitch, 0));
				}
				continue;
			}
			int elapsed = tickCounter - state.startTick;
			int[] planTicks = {70, 70, 60, 60, 50, 60, 60, 60, 60, 80};
			if (state.step == 99 && state.shot >= 1 && state.shot <= 10
					&& elapsed >= planTicks[state.shot - 1] + 10) {
				CINEMATICS.remove(entry.getKey());
				endCinematic(player, state, true);
				continue;
			}
			// Tête du mannequin (plan 3) et de tous (plan 9) :
			// immobiles face ailleurs, puis rotation vers caméra.
			for (int i = 0; i < state.penguins.size(); i++) {
				var penguin = state.penguins.get(i);
				if (penguin.isRemoved()) {
					continue;
				}
				boolean holdHead = (state.shot == 3 && elapsed < 30
						&& i == state.penguins.size() / 2)
						|| (state.shot == 9 && elapsed < 40);
				if (holdHead) {
					penguin.setYHeadRot(state.originYaw + 90.0f);
				} else {
					penguin.lookAt(player, 30.0f, 30.0f);
				}
			}
			if (elapsed % 20 == 0 && state.step >= 2 && state.step <= 6
					&& player.level() instanceof ServerLevel level) {
				level.sendParticles(
						net.minecraft.core.particles.ParticleTypes.ELECTRIC_SPARK,
						player.getX(), player.getY() + 2, player.getZ(),
						12, 4, 2, 4, 0.03);
			}
			switch (state.step) {
				case 0 -> {
					if (elapsed >= 70) {
						state.step = 1;
						player.sendSystemMessage(Component.literal(
								"§8[Interphone] §7Nous sommes ouverts."));
						player.level().playSound(null, player.blockPosition(),
								ModSounds.MUZAK_HUM, SoundSource.AMBIENT, 0.5f, 0.9f);
					}
				}
				case 1 -> {
					if (elapsed >= 130) {
						state.step = 2;
						player.sendSystemMessage(Component.literal(
								"§8[Teaser] §7Mannequins parfaits. Un tourne la tête."));
						player.level().playSound(null, player.blockPosition(),
								ModSounds.PENGUIN_MURMUR, SoundSource.HOSTILE, 0.9f, 0.7f);
					}
				}
				case 2 -> {
					if (elapsed >= 210) {
						state.step = 3;
						player.sendSystemMessage(Component.literal(
								"§8[Teaser] §7La Réserve. Les plafonniers meurent."));
						glitchAllScreens(player, "NOTIFICATION — La Galerie t'a choisi.");
					}
				}
				case 3 -> {
					if (elapsed >= 320) {
						state.step = 4;
						EclipseCycle.advance(player.level().getServer(),
								"cinématique d'approche de la fin");
						player.sendSystemMessage(Component.literal(
								"§8[Interphone] §7Vous n'êtes pas un client."));
						CompanionServer.emit("vibrate",
								"L'éclipse approche.");
					}
				}
				case 4 -> {
					if (elapsed >= 440) {
						state.step = 5;
						if (ServerPlayNetworking.canSend(player, BlackoutPayload.TYPE)) {
							ServerPlayNetworking.send(player, new BlackoutPayload(
									EklipseConfig.screamerEnabled()));
						}
						player.level().playSound(null, player.blockPosition(),
								ModSounds.FLUORESCENT_BUZZ, SoundSource.HOSTILE, 0.8f, 0.6f);
					}
				}
				case 5 -> {
					if (elapsed >= 500) {
						state.step = 6;
						discardCinematicPenguins(state);
						player.sendSystemMessage(Component.literal(
								"§8[Teaser] §7Respiration. Les mannequins tournent la tête."));
					}
				}
				case 6 -> {
					if (elapsed >= 560) {
						state.step = 7;
						player.sendSystemMessage(Component.literal(
								"§bPROJECT: EKLIPSE §7— vous êtes en rayon."));
						CompanionServer.emit("message",
								"Ne te retourne pas");
					}
				}
				default -> {
					if (elapsed >= CINEMATIC_DURATION_TICKS) {
						CINEMATICS.remove(entry.getKey());
						endCinematic(player, state, true);
					}
				}
			}
		}
	}

	/** Trois pingouins statues en arc devant le joueur, retirés
	 *  pendant le fondu noir. Cosmétique : aucun bloc touché. */
	private static void spawnCinematicPenguins(ServerPlayer player,
			CinematicState state) {
		if (!(player.level() instanceof ServerLevel level)) {
			return;
		}
		var look = player.getLookAngle();
		double sideX = -look.z;
		double sideZ = look.x;
		for (int i = -2; i <= 2; i++) {
			var penguin = ModEntities.CLIENT_PENGUIN.create(level,
					net.minecraft.world.entity.EntitySpawnReason.EVENT);
			if (penguin == null) {
				continue;
			}
			penguin.setPos(player.getX() + look.x * 6 + sideX * i * 2.2,
					player.getY(), player.getZ() + look.z * 6 + sideZ * i * 2.2);
			penguin.setStatue(true);
			penguin.setPermanentlyInvulnerable(true);
			if (level.addFreshEntity(penguin)) {
				state.penguins.add(penguin);
			}
		}
	}

	private static void discardCinematicPenguins(CinematicState state) {
		for (var penguin : state.penguins) {
			if (!penguin.isRemoved()) {
				penguin.discard();
			}
		}
		state.penguins.clear();
	}

	private static void endCinematic(ServerPlayer player,
			CinematicState state, boolean finished) {
		discardCinematicPenguins(state);
		if (ServerPlayNetworking.canSend(player, CinematicPayload.TYPE)) {
			ServerPlayNetworking.send(player, new CinematicPayload(false,
					state.originPos.x, state.originPos.y, state.originPos.z,
					state.originYaw, state.originPitch, 0));
		}
		ServerLevel origin = player.level().getServer()
				.getLevel(state.originDimension);
		if (origin != null && player.isAlive()) {
			player.teleport(new net.minecraft.world.level.portal.TeleportTransition(
					origin, state.originPos, net.minecraft.world.phys.Vec3.ZERO,
					state.originYaw, state.originPitch, java.util.Set.of(),
					net.minecraft.world.level.portal.TeleportTransition.DO_NOTHING));
		}
		player.sendSystemMessage(Component.literal(finished
				? "§7La Galerie te rend exactement où elle t'a pris. Fin de la cinématique."
				: "§7Cinématique annulée. La Galerie te rend exactement où elle t'a pris."));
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
