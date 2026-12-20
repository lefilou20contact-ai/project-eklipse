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

	private HorrorFiles() {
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
	public static void onConsentGranted(String playerName) {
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
		appendJournal("Consentement accordé par " + playerName + ". Le dossier existe maintenant.");
	}

	public static void appendJournal(String line) {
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

	public static void onEnterReserve(String playerName) {
		Path folder = folderOrNull();
		if (folder == null) {
			return;
		}
		appendJournal(playerName + " est entré dans la Réserve.");
		write(folder, "note_" + LocalDateTime.now().format(STAMP) + ".txt",
				"Tu es entré.\n\n"
						+ "Les néons grésillent toujours pareil, ici.\n"
						+ "Si tu entends des pas qui ne sont pas les tiens,\n"
						+ "ne te retourne pas tout de suite. Compte jusqu'à trois.\n"
						+ "Le pingouin adore quand on compte.\n");
	}

	public static void onScreamer(String playerName) {
		Path folder = folderOrNull();
		if (folder == null) {
			return;
		}
		appendJournal("Un pingouin a hurlé sur " + playerName + ".");
		writeScreamerImage(folder);
	}

	public static void onExitReserve(String playerName) {
		appendJournal(playerName + " est ressorti de la Réserve. Pour cette fois.");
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
					folder.resolve("il_ta_vu_" + LocalDateTime.now().format(STAMP) + ".png").toFile());
		} catch (IOException e) {
			ProjectEklipse.LOGGER.warn("Image appel caisse non créée", e);
		}
	}
}
