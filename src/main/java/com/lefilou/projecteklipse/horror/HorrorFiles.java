package com.lefilou.projecteklipse.horror;

import com.lefilou.projecteklipse.ProjectEklipse;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import javax.imageio.ImageIO;

/**
 * L'effet « le jeu a accès à ton ordinateur » — version consentie.
 * Le mod crée des notes, un journal et des images flippantes, mais
 * UNIQUEMENT dans le dossier dédié Documents/ProjectEklipse, et
 * uniquement si le joueur a donné son consentement explicite.
 * Il ne lit aucun fichier personnel et n'écrit nulle part ailleurs.
 */
public final class HorrorFiles {
	private static final DateTimeFormatter STAMP =
			DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm-ss");

	// Écritures et génération d'image hors du thread serveur :
	// sur un petit PC, un PNG généré en plein tick se voit en FPS.
	// File bornée et démon : jamais bloquante pour l'arrêt du jeu.
	// File réellement bornée (64) : avant, file illimitée malgré le
	// commentaire, un spam d'événements accumulait les écritures.
	private static final ExecutorService IO = new ThreadPoolExecutor(
			1, 1, 0L, TimeUnit.MILLISECONDS, new ArrayBlockingQueue<>(64),
			r -> {
				Thread t = new Thread(r, "project-eklipse-files");
				t.setDaemon(true);
				return t;
			}, new ThreadPoolExecutor.DiscardPolicy());

	private HorrorFiles() {
	}

	private static void async(Runnable task) {
		try {
			IO.execute(() -> {
				try {
					task.run();
				} catch (Throwable e) {
					// Throwable : AWT peut lever HeadlessError sur serveur dédié.
					ProjectEklipse.LOGGER.warn("Fichier PROJECT: EKLIPSE non écrit", e);
				}
			});
		} catch (RuntimeException ignored) {
			// File saturée/arrêtée : l'horreur attendra, le jeu non.
		}
	}

	private static Path folderOrNull() {
		if (!EklipseConfig.hasConsent()) {
			return null;
		}
		try {
			Path folder = EklipseConfig.dedicatedFolder();
			Files.createDirectories(folder);
			return folder;
		} catch (IOException e) {
			ProjectEklipse.LOGGER.warn("Dossier dédié PROJECT: EKLIPSE inaccessible", e);
			return null;
		}
	}

	private static void write(Path folder, String name, String content) {
		try {
			Files.writeString(folder.resolve(name), content, StandardCharsets.UTF_8);
		} catch (IOException e) {
			ProjectEklipse.LOGGER.warn("Écriture {} impossible", name, e);
		}
	}

	/** Premier consentement : le dossier naît, avec un mot de bienvenue. */
	public static void onConsentGrantedSync(String playerName) {
		Path folder = folderOrNull();
		if (folder == null) {
			return;
		}
		write(folder, "LISEZ-MOI.txt",
				"PROJECT: EKLIPSE\n\n"
						+ "Ce dossier a été créé avec ton consentement explicite.\n"
						+ "Le mod n'écrira jamais ailleurs sur ton ordinateur,\n"
						+ "et ne lit aucun de tes fichiers personnels.\n"
						+ "Tu peux tout supprimer, et retirer ton consentement\n"
						+ "en jeu avec : /eklipse consentement non\n\n"
						+ "Bonne visite, " + playerName + ". Les pingouins t'attendent.\n");
		appendJournalSync("Consentement accordé par " + playerName + ". Le dossier existe maintenant.");
	}

	public static void appendJournalSync(String line) {
		Path folder = folderOrNull();
		if (folder == null) {
			return;
		}
		try {
			Path journal = folder.resolve("journal.txt");
			String entry = "[" + LocalDateTime.now().format(STAMP) + "] " + line + "\n";
			if (Files.exists(journal)) {
				Files.writeString(journal, entry, StandardCharsets.UTF_8,
						java.nio.file.StandardOpenOption.APPEND);
			} else {
				Files.writeString(journal, entry, StandardCharsets.UTF_8);
			}
		} catch (IOException e) {
			ProjectEklipse.LOGGER.warn("Journal PROJECT: EKLIPSE inaccessible", e);
		}
	}

	public static void onEnterReserveSync(String playerName) {
		Path folder = folderOrNull();
		if (folder == null) {
			return;
		}
		appendJournalSync(playerName + " est entré dans la Réserve.");
		String[] notes = {
				"Tu es entré.\n\nLes néons grésillent toujours pareil, ici.\n"
						+ "Si tu entends des pas qui ne sont pas les tiens,\n"
						+ "ne te retourne pas tout de suite. Compte jusqu'à trois.\n"
						+ "Le pingouin adore quand on compte.\n",
				"Encore toi.\n\nLa Réserve a gardé ton allée préférée.\n"
						+ "Les articles ont été remis en place. Tous face au mur.\n"
						+ "Sauf un.\n",
				"Note du personnel :\n\nLe client " + playerName + " est revenu.\n"
						+ "Ne pas le fixer. Le suivre seulement.\n"
						+ "L'éclipse fera le reste.\n"};
		write(folder, "note_" + LocalDateTime.now().format(STAMP) + "_" + System.currentTimeMillis() % 1000 + ".txt",
				notes[Math.floorMod(playerName.hashCode()
						+ LocalDateTime.now().getDayOfYear(), notes.length)]);
	}

	public static void onScreamerSync(String playerName) {
		Path folder = folderOrNull();
		if (folder == null) {
			return;
		}
		appendJournalSync("Un pingouin a hurlé sur " + playerName + ".");
		writeScreamerImage(folder);
	}

	public static void onExitReserve(String playerName) {
		onExitReserve(playerName, 0);
	}

	/** Sortie par la caisse : le ticket s'imprime dans le dossier dédié. */
	public static void onExitReserveSync(String playerName, long secondsInside) {
		onExitReserveSync(playerName, secondsInside, "");
	}

	public static void onExitReserveSync(String playerName, long secondsInside,
			String memoryLines) {
		appendJournalSync(playerName + " est ressorti de la Réserve. Pour cette fois.");
		Path folder = folderOrNull();
		if (folder == null) {
			return;
		}
		String duration = secondsInside > 0
				? (secondsInside / 60) + " min " + (secondsInside % 60) + " s"
				: "inconnue (le temps ne passe pas pareil, ici)";
		write(folder, "ticket_caisse_" + LocalDateTime.now().format(STAMP) + "_" + System.currentTimeMillis() % 1000 + ".txt",
				"GALERIE ÉCLIPSE — OUVERTE 24H/24\n"
						+ "--------------------------------\n"
						+ "Client        : " + playerName + "\n"
						+ "Articles      : 5 étiquettes de prix\n"
						+ "Temps en Réserve : " + duration + "\n"
						+ "Total         : payé. Pour cette fois.\n"
						+ (memoryLines == null || memoryLines.isBlank() ? ""
								: "--------------------------------\n" + memoryLines)
						+ "--------------------------------\n"
						+ "Merci de votre visite.\n"
						+ "La Galerie ne ferme jamais.\n"
						+ "Revenez quand vous voulez.\n"
						+ "Vous reviendrez.\n");
	}

	// Entrées publiques : toujours asynchrones, consentement vérifié
	// au moment de l'écriture (folderOrNull), jamais bloquantes.
	public static void onConsentGranted(String playerName) {
		async(() -> onConsentGrantedSync(playerName));
	}

	public static void appendJournal(String line) {
		async(() -> appendJournalSync(line));
	}

	public static void onEnterReserve(String playerName) {
		async(() -> onEnterReserveSync(playerName));
	}

	public static void onScreamer(String playerName) {
		async(() -> onScreamerSync(playerName));
	}

	public static void onExitReserve(String playerName, long secondsInside) {
		async(() -> onExitReserveSync(playerName, secondsInside, ""));
	}

	/** Ticket personnalisé (v0.10) : la mémoire du jeu s'imprime. */
	public static void onExitReserve(String playerName, long secondsInside,
			String memoryLines) {
		async(() -> onExitReserveSync(playerName, secondsInside, memoryLines));
	}

	/** Rapport « Le sujet... » (v0.10, ChatGPT) : chronologie
	 *  inquiétante, uniquement dossier dédié + consentement. */
	public static void report(String line) {
		async(() -> {
			Path folder = folderOrNull();
			if (folder == null) {
				return;
			}
			appendJournalSync(line);
			write(folder, "rapport_" + LocalDateTime.now().format(STAMP)
					+ "_" + System.currentTimeMillis() % 1000 + ".txt",
					"RAPPORT — GALERIE ÉCLIPSE\n\n" + line + "\n\n"
							+ "Le sujet ne sait pas que ce rapport existe.\n"
							+ "La Galerie n'est pas hantée. Elle est occupée.\n");
		});
	}

	/** Journal mutant (v0.10, DeepSeek) : une ligne s'ajoute toute
	 *  seule au journal du dossier dédié, sans notification en jeu.
	 *  Jamais le bureau, jamais un fichier personnel. */
	public static void mutateJournal(String line) {
		async(() -> appendJournalSync("[ligne ajoutée sans témoin] " + line));
	}

	/** Image générée procéduralement : un pingouin, dans le noir, qui regarde. */
	private static void writeScreamerImage(Path folder) {
		try {
			BufferedImage img = new BufferedImage(640, 640, BufferedImage.TYPE_INT_RGB);
			Graphics2D g = img.createGraphics();
			g.setColor(new Color(12, 10, 4));
			g.fillRect(0, 0, 640, 640);
			// Corps
			g.setColor(new Color(18, 18, 22));
			g.fillOval(220, 140, 200, 380);
			// Ventre
			g.setColor(new Color(225, 220, 200));
			g.fillOval(262, 240, 116, 260);
			// Yeux
			g.setColor(Color.WHITE);
			g.fillOval(272, 205, 26, 26);
			g.fillOval(342, 205, 26, 26);
			g.setColor(Color.BLACK);
			g.fillOval(281, 214, 9, 9);
			g.fillOval(351, 214, 9, 9);
			// Bec ouvert
			g.setColor(new Color(230, 140, 30));
			g.fillPolygon(new int[] {292, 348, 320}, new int[] {252, 252, 300}, 3);
			g.setFont(new Font(Font.MONOSPACED, Font.BOLD, 30));
			g.setColor(new Color(240, 230, 180));
			g.drawString("APPEL CAISSE.", 225, 600);
			g.dispose();
			ImageIO.write(img, "png",
					folder.resolve("il_ta_vu_" + LocalDateTime.now().format(STAMP) + "_" + System.currentTimeMillis() % 1000 + ".png").toFile());
		} catch (IOException e) {
			ProjectEklipse.LOGGER.warn("Image appel caisse non créée", e);
		}
	}
}
