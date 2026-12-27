package com.lefilou.projecteklipse.client;

import com.lefilou.projecteklipse.ProjectEklipse;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.DeathScreen;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.resources.Identifier;
import com.lefilou.projecteklipse.sound.ModSounds;

/**
 * Interface propre au mod, comme demandé dans le prompt d'origine
 * (« le jeu aura sa propre interface : logo, texture, son, etc. »).
 *
 * Écran titre et écran de pause : fond « Galerie Éclipse »
 * (allée froide, éclipse dorée, pingouins-clients en silhouette),
 * logo PROJECT: EKLIPSE, accroche traduite et barres glitch animées.
 * On passe par les événements d'écran Fabric plutôt que par un mixin :
 * le menu vanilla reste intact et utilisable, on habille seulement
 * son fond et son premier plan.
 */
public final class EclipseMenu {
	private static final Identifier BACKGROUND =
			ProjectEklipse.id("textures/gui/menu_background.png");
	private static final Identifier LOGO =
			ProjectEklipse.id("textures/gui/logo.png");

	private static final Component TAGLINE =
			Component.translatable("menu.project_eklipse.tagline");
	private static final Component PAUSE_TEXT =
			Component.translatable("menu.project_eklipse.pause");
	private static final Component DEATH_TEXT =
			Component.translatable("menu.project_eklipse.death");
	private static final Component VERSION =
			Component.literal("PROJECT: EKLIPSE v0.10.1");
	private static int versionWidth = -1;
	private static long lastChime;
	private static long titleOpenedAt;
	// Splashs progressifs (v0.10) : le ton change avec la mémoire.
	private static final String[] PROGRESS_SPLASHES = {
			"La Galerie est ouverte. Pour toujours.",
			"Vous êtes déjà venu ici.",
			"Le mannequin a bougé. Normalement.",
			"Ne te retourne pas.",
			"Vous n'êtes pas un client… vous êtes en rayon."};

	private static final int GOLD = 0xFFE8C46A;
	private static final int ICE = 0xFFBFD9E8;

	private EclipseMenu() {
	}

	public static void register() {
		ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
			if (screen instanceof TitleScreen) {
				// Identité sonore dès l'écran titre : carillon
				// interphone, une fois par ouverture du menu.
				// AFTER_INIT refire au redimensionnement : anti-répétition.
				long now = System.currentTimeMillis();
				if (now - lastChime > 3000) {
					lastChime = now;
					client.getSoundManager().play(SimpleSoundInstance.forUI(
							ModSounds.INTERCOM_CHIME, 1.0f, 0.7f));
				}
				ScreenEvents.afterBackground(screen).register(
						(s, graphics, mouseX, mouseY, tick) -> drawBackground(graphics));
				titleOpenedAt = System.currentTimeMillis();
				ScreenEvents.afterForeground(screen).register(
						(s, graphics, mouseX, mouseY, tick) -> drawTitleForeground(client, screen, graphics));
				// Consentement dès le lancement : proposé à l'écran
				// titre, avant tout monde, tant que le joueur n'a pas
				// tranché. Différé d'un tick pour ne pas changer
				// d'écran pendant l'init du titre.
				// Connexion compagnon dès la page d'accueil :
				// bouton visible sur l'écran titre, sans monde
				// ni commande. Aucun démarrage automatique.
				Screens.getWidgets(screen).add(Button.builder(
						Component.translatable("menu.project_eklipse.companion.button"),
						btn -> client.gui.setScreen(new CompanionScreen(screen)))
						.bounds(12, 12, 190, 20).build());
				if (ConsentScreen.shouldShow()) {
					client.execute(() -> {
						if (client.gui.screen() instanceof TitleScreen
								&& ConsentScreen.shouldShow()) {
							client.gui.setScreen(new ConsentScreen(screen));
						}
					});
				}
			} else if (screen instanceof DeathScreen) {
				ScreenEvents.afterBackground(screen).register(
						(s, graphics, mouseX, mouseY, tick) -> drawPauseBackground(graphics));
				ScreenEvents.afterForeground(screen).register(
						(s, graphics, mouseX, mouseY, tick) -> {
							graphics.blit(LOGO, 8, 6, 120, 60, 0.0f, 0.0f, 1.0f, 1.0f);
							graphics.text(client.font, DEATH_TEXT,
									12, graphics.guiHeight() - 24, ICE, true);
							graphics.fill(0, 0, graphics.guiWidth(), 2, GOLD);
						});
			} else if (isMenuScreen(client, screen)) {
				// Tous les écrans de menu (options, mondes, multijoueur,
				// création...) portent la même identité, pas seulement
				// titre/pause/mort : avant, ils restaient 100 % vanilla.
				ScreenEvents.afterBackground(screen).register(
						(s, graphics, mouseX, mouseY, tick) -> drawPauseBackground(graphics));
				ScreenEvents.afterForeground(screen).register(
						(s, graphics, mouseX, mouseY, tick) -> {
							graphics.blit(LOGO, 8, 6, 96, 48, 0.0f, 0.0f, 1.0f, 1.0f);
							graphics.fill(0, 0, graphics.guiWidth(), 2, GOLD);
						});
			} else if (screen instanceof PauseScreen) {
				ScreenEvents.afterBackground(screen).register(
						(s, graphics, mouseX, mouseY, tick) -> drawPauseBackground(graphics));
				ScreenEvents.afterForeground(screen).register(
						(s, graphics, mouseX, mouseY, tick) -> drawPauseForeground(client, graphics));
			}
		});
	}

	/** Fond de l'écran titre : la Galerie, voile sombre, glitch animé. */
	private static void drawBackground(GuiGraphicsExtractor graphics) {
		int w = graphics.guiWidth();
		int h = graphics.guiHeight();
		// Une seule passe plein écran : le voile sombre est déjà
		// dans l'image de fond, le fill supplémentaire ne faisait
		// que de l'overdraw sur GPU intégré.
		graphics.blit(BACKGROUND, 0, 0, w, h, 0.0f, 0.0f, 1.0f, 1.0f);
		drawGlitchBars(graphics, w, h);
	}

	/** Pause : même identité, plus discrète, le jeu reste visible. */
	private static void drawPauseBackground(GuiGraphicsExtractor graphics) {
		int w = graphics.guiWidth();
		int h = graphics.guiHeight();
		graphics.fillGradient(0, 0, w, h, 0xB0050810, 0xB010243A);
		drawGlitchBars(graphics, w, h);
	}

	/** Logo en haut à gauche, accroche et version en bas. */
	private static void drawTitleForeground(Minecraft client, Screen screen,
			GuiGraphicsExtractor graphics) {
		int w = graphics.guiWidth();
		int h = graphics.guiHeight();
		// Le logo central vanilla est remplacé par la texture
		// assets/minecraft/textures/gui/title/minecraft.png du mod :
		// plus de double logo, PROJECT: EKLIPSE est LE titre.
		graphics.text(client.font, TAGLINE, 12, h - 24, GOLD, true);
		if (versionWidth < 0) {
			versionWidth = client.font.width(VERSION);
		}
		graphics.text(client.font, VERSION,
				w - versionWidth - 8, h - 24, ICE, true);
		// Menu qui se souvient (v0.10, Kimi/Claude/ChatGPT) :
		// progression persistante entre sessions.
		int progression = com.lefilou.projecteklipse.horror.EklipseConfig.progression();
		if (progression >= 3) {
			// Un pingouin de plus au bord du panorama, puis deux.
			graphics.blit(ProjectEklipse.id("textures/gui/screamer.png"),
					w - 56, h / 3, 48, 48, 0.0f, 0.0f, 1.0f, 1.0f);
			if (progression >= 12) {
				graphics.blit(ProjectEklipse.id("textures/gui/screamer.png"),
						8, h / 3, 40, 40, 0.0f, 0.0f, 1.0f, 1.0f);
			}
			String splash = PROGRESS_SPLASHES[Math.min(
					progression / 4, PROGRESS_SPLASHES.length - 1)];
			graphics.text(client.font, net.minecraft.network.chat.Component.literal(splash), 12, 40, GOLD, true);
		}
		long openedFor = System.currentTimeMillis() - titleOpenedAt;
		if (progression >= 5 && openedFor > 2000 && openedFor < 3000) {
			// Menu qui ment : « Quitter » devient « Rester » une
			// seconde, en surimpression seulement. Le bouton réel
			// quitte toujours, aucun piège.
			for (var widget : Screens.getWidgets(screen)) {
				if (widget instanceof Button button) {
					String label = button.getMessage().getString();
					if (label.contains("Quitter") || label.contains("Quit")) {
						graphics.fill(button.getX(), button.getY(),
								button.getX() + button.getWidth(),
								button.getY() + button.getHeight(), 0xFF201808);
						String rester = "Rester";
						graphics.text(client.font, net.minecraft.network.chat.Component.literal(rester),
								button.getX() + (button.getWidth()
										- client.font.width(rester)) / 2,
								button.getY() + 6, GOLD, true);
					}
				}
			}
		}
		if (progression >= 8 && openedFor > 5000 && openedFor < 5600) {
			// Bouton fantôme « CONTINUER ? », surimpression brève.
			String ghost = "CONTINUER ?";
			int gw = client.font.width(ghost) + 24;
			graphics.fill((w - gw) / 2, h - 70, (w + gw) / 2, h - 50, 0xCC201808);
			graphics.text(client.font, net.minecraft.network.chat.Component.literal(ghost),
					(w - client.font.width(ghost)) / 2, h - 64, GOLD, true);
		}
	}

	private static void drawPauseForeground(Minecraft client, GuiGraphicsExtractor graphics) {
		int w = graphics.guiWidth();
		graphics.blit(LOGO, 8, 6, 120, 60, 0.0f, 0.0f, 1.0f, 1.0f);
		graphics.text(client.font, PAUSE_TEXT,
				12, graphics.guiHeight() - 24, ICE, true);
		// Liseré doré en haut, signature de la Galerie.
		graphics.fill(0, 0, w, 2, GOLD);
	}

	/**
	 * Barres glitch horizontales, déterministes par tranche de temps :
	 * un bref sursaut toutes les ~2 secondes, jamais en continu.
	 */
	private static void drawGlitchBars(GuiGraphicsExtractor graphics, int w, int h) {
		long now = System.currentTimeMillis();
		long slice = now / 120;
		if (slice % 16 > 2) {
			return;
		}
		for (int i = 0; i < 5; i++) {
			long seed = slice * 31 + i * 101;
			int y = (int) Math.floorMod(seed * 37, Math.max(1, h - 4));
			int barHeight = 1 + (int) Math.floorMod(seed, 3);
			int x = (int) Math.floorMod(seed * 53, Math.max(1, w / 2));
			int barWidth = w / 4 + (int) Math.floorMod(seed * 71, Math.max(1, w / 2));
			int color = (i % 2 == 0) ? 0x55E8C46A : 0x55BFD9E8;
			graphics.fill(x, y, Math.min(w, x + barWidth), y + barHeight, color);
		}
	}

	/** Écrans de menu hors jeu : tout sauf inventaires/conteneurs,
	 *  chat et HUD, identifiés par nom de classe pour ne pas dépendre
	 *  d'une liste d'imports fragile entre versions. */
	private static boolean isMenuScreen(Minecraft client, Screen screen) {
		// En jeu, seuls pause et mort sont habillés : avant, tout écran
		// en *Screen (livre, panneau, etc.) recevait le fond de menu
		// par-dessus le monde.
		if (client.level != null) {
			return false;
		}
		if (screen instanceof PauseScreen || screen instanceof DeathScreen
				|| screen instanceof TitleScreen
				|| screen instanceof ConsentScreen
				|| screen instanceof CompanionScreen) {
			// ConsentScreen a sa propre identité, pas d'habillage
			// générique par-dessus son panneau.
			return false;
		}
		String name = screen.getClass().getSimpleName();
		return name.endsWith("Screen")
				&& !name.contains("Inventory")
				&& !name.contains("Container")
				&& !name.contains("Chat")
				&& !name.contains("Advancement")
				&& !name.contains("Stats");
	}
}
