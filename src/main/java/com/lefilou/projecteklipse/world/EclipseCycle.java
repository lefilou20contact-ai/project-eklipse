package com.lefilou.projecteklipse.world;

import com.lefilou.projecteklipse.companion.CompanionServer;
import com.lefilou.projecteklipse.horror.HorrorFiles;
import com.lefilou.projecteklipse.sound.ModSounds;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;

/**
 * Mécanique centrale de PROJECT: EKLIPSE : le cycle d'éclipse.
 * La Galerie et sa Réserve vivent au rythme de trois phases.
 * - CLAIRE   : le magasin est impeccable, les pingouins sont des mannequins.
 * - PARTIELLE: la lumière baisse, les pingouins-clients observent et suivent.
 * - TOTALE   : la porte de la réserve s'ouvre, les pingouins bougent même regardés.
 * Sonner la clochette du comptoir — ou se faire hurler dessus — fait
 * avancer le cycle. Personne ne contrôle l'éclipse. On la subit, ou on l'appelle.
 */
public final class EclipseCycle {
	public enum Phase {
		CLAIRE("Claire", 3600),
		PARTIELLE("Partielle", 2400),
		TOTALE("Totale", 1800);

		public final String label;
		public final int durationTicks;

		Phase(String label, int durationTicks) {
			this.label = label;
			this.durationTicks = durationTicks;
		}

		public Phase next() {
			return values()[(ordinal() + 1) % values().length];
		}
	}

	private static Phase phase = Phase.CLAIRE;
	private static int ticksLeft = Phase.CLAIRE.durationTicks;
	private static long lastManualAdvance = Long.MIN_VALUE / 2;

	private EclipseCycle() {
	}

	public static Phase phase() {
		return phase;
	}

	/** Nouveau serveur : le cycle repart en phase Claire. */
	public static void reset() {
		phase = Phase.CLAIRE;
		ticksLeft = Phase.CLAIRE.durationTicks;
		lastManualAdvance = Long.MIN_VALUE / 2;
	}

	/** Avance manuelle (clochette) avec anti-spam : sonner en boucle
	 *  faisait défiler les phases en quelques secondes. 10 s minimum
	 *  entre deux avances manuelles ; le cycle naturel et l'appel
	 *  caisse ne sont pas concernés. */
	public static boolean tryAdvanceManual(MinecraftServer server, String reason) {
		long now = server.overworld().getGameTime();
		if (now - lastManualAdvance < 200) {
			return false;
		}
		lastManualAdvance = now;
		advance(server, reason);
		return true;
	}

	public static boolean isTotale() {
		return phase == Phase.TOTALE;
	}

	public static int secondsLeft() {
		return ticksLeft / 20;
	}

	public static void tick(MinecraftServer server) {
		if (--ticksLeft <= 0) {
			lastManualAdvance = Long.MIN_VALUE / 2;
			advance(server, "Le cycle suit son cours.");
		}
	}

	/** Fait passer à la phase suivante (clochette, hurlement, ou temps écoulé). */
	public static void advance(MinecraftServer server, String reason) {
		// Anti-rafale global : 12 clients qui hurlent le même tick ne
		// doivent pas avancer 12 phases d'un coup.
		long now = server.overworld().getGameTime();
		if (now - lastManualAdvance < 100) {
			return;
		}
		lastManualAdvance = now;
		phase = phase.next();
		ticksLeft = phase.durationTicks;
		String announcement = switch (phase) {
			case CLAIRE -> "§b[Interphone] §7La Galerie Éclipse vous souhaite une excellente visite.";
			case PARTIELLE -> "§b[Interphone] §7Éclipse partielle. Veuillez ne pas fixer les autres clients.";
			case TOTALE -> "§8[Interphone] §7Éclipse totale. La réserve est ouverte. Bonne chance.";
		};
		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			player.sendSystemMessage(Component.literal(announcement));
			player.level().playSound(null, player.blockPosition(),
					ModSounds.INTERCOM_CHIME, SoundSource.AMBIENT, 0.7f, 1.0f);
		}
		CompanionServer.emit("phase", "Éclipse " + phase.label.toLowerCase() + ".");
		HorrorFiles.appendJournal("Phase d'éclipse : " + phase.label + " (" + reason + ")");
	}
}
