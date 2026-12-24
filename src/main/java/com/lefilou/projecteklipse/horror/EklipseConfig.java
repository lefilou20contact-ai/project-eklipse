package com.lefilou.projecteklipse.horror;

import com.lefilou.projecteklipse.ProjectEklipse;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;
import net.fabricmc.loader.api.FabricLoader;

/**
 * Configuration et CONSENTEMENT.
 *
 * Règle non négociable du mod : aucun fichier n'est créé ou lu sur
 * l'ordinateur du joueur, et aucun serveur compagnon n'est démarré,
 * sans consentement explicite (commande /eklipse consentement oui).
 * Même avec consentement, le mod n'écrit QUE dans son dossier dédié
 * (Documents/ProjectEklipse). Jamais ailleurs.
 */
public final class EklipseConfig {
	private static final Path FILE = FabricLoader.getInstance().getConfigDir()
			.resolve("project_eklipse.properties");
	private static final Properties PROPS = new Properties();
	private static boolean loaded;

	private EklipseConfig() {
	}

	public static synchronized void load() {
		if (loaded) {
			return;
		}
		loaded = true;
		if (Files.exists(FILE)) {
			try (InputStream in = Files.newInputStream(FILE)) {
				PROPS.load(in);
			} catch (IOException e) {
				ProjectEklipse.LOGGER.warn("Config PROJECT: EKLIPSE illisible", e);
			}
		}
	}

	private static synchronized void save() {
		try {
			Files.createDirectories(FILE.getParent());
			try (OutputStream out = Files.newOutputStream(FILE)) {
				PROPS.store(out, "PROJECT: EKLIPSE - consentement et options");
			}
		} catch (IOException e) {
			ProjectEklipse.LOGGER.warn("Config PROJECT: EKLIPSE non sauvegardée", e);
		}
	}

	public static synchronized boolean hasConsent() {
		load();
		return Boolean.parseBoolean(PROPS.getProperty("consentement_fichiers", "false"));
	}

	public static synchronized void setConsent(boolean value) {
		load();
		PROPS.setProperty("consentement_fichiers", Boolean.toString(value));
		// Décision explicite (écran au lancement ou commande) :
		// l'écran de consentement ne réapparaît plus ensuite.
		PROPS.setProperty("consentement_decision", value ? "accepte" : "refuse");
		save();
	}

	/** Le joueur a-t-il déjà tranché (accepté ou refusé) ?
	 *  Un consentement accordé avant l'écran au lancement compte. */
	public static synchronized boolean consentDecided() {
		load();
		return hasConsent()
				|| !PROPS.getProperty("consentement_decision", "").isBlank();
	}

	public static synchronized boolean companionsEnabled() {
		load();
		return hasConsent()
				&& Boolean.parseBoolean(PROPS.getProperty("compagnons_actifs", "false"));
	}

	public static synchronized void setCompanionsEnabled(boolean value) {
		load();
		PROPS.setProperty("compagnons_actifs", Boolean.toString(value));
		save();
	}

	/** Screamer plein écran automatique : désactivé par défaut
	 *  (version de test), réactivable par /eklipse screamer oui. */
	public static synchronized boolean screamerEnabled() {
		load();
		return Boolean.parseBoolean(PROPS.getProperty("screamer_actif", "false"));
	}

	public static synchronized void setScreamerEnabled(boolean value) {
		load();
		PROPS.setProperty("screamer_actif", Boolean.toString(value));
		save();
	}

	public static synchronized int companionPort() {
		load();
		try {
			int port = Integer.parseInt(PROPS.getProperty("compagnons_port", "8765"));
			return port >= 1024 && port <= 65535 ? port : 8765;
		} catch (NumberFormatException e) {
			return 8765;
		}
	}

	/** Dossier dédié unique où le mod a le droit d'écrire (avec consentement). */
	public static Path dedicatedFolder() {
		String home = System.getProperty("user.home");
		Path documents = Path.of(home == null || home.isBlank() ? "." : home, "Documents");
		return documents.resolve("ProjectEklipse");
	}
}
