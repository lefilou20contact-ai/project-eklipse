package com.lefilou.projecteklipse.client;

import com.lefilou.projecteklipse.ProjectEklipse;
import com.lefilou.projecteklipse.horror.EklipseConfig;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

/**
 * Consentement dès le lancement du jeu (demande d'Alexandre) :
 * proposé à l'écran titre, avant même d'entrer dans un monde,
 * au lieu d'attendre le bouton [Accepter] dans le chat en partie.
 *
 * Accepter / Refuser sont persistés (EklipseConfig) : l'écran ne
 * réapparaît pas aux lancements suivants. « Plus tard » (ou Échap)
 * passe pour cette session seulement, sans rien créer, et
 * l'écran reviendra au prochain lancement. Dans tous les cas, le
 * consentement reste gérable en jeu par /eklipse consentement.
 */
public final class ConsentScreen extends Screen {
	private static final Identifier BACKGROUND =
			ProjectEklipse.id("textures/gui/menu_background.png");
	private static final Identifier LOGO =
			ProjectEklipse.id("textures/gui/logo.png");
	private static final int GOLD = 0xFFE8C46A;
	private static final int ICE = 0xFFBFD9E8;
	private static final int WHITE = 0xFFFFFFFF;

	/** Une seule proposition par session, même après « Plus tard ». */
	static boolean shownThisSession;

	private final Screen parent;
	private boolean backgroundHooked;

	public ConsentScreen(Screen parent) {
		super(Component.translatable("menu.project_eklipse.consent.title"));
		this.parent = parent;
	}

	/** Vrai s'il faut proposer l'écran au lancement. */
	static boolean shouldShow() {
		return !shownThisSession && !EklipseConfig.consentDecided();
	}

	@Override
	protected void init() {
		shownThisSession = true;
		if (!backgroundHooked) {
			backgroundHooked = true;
			// Fond + panneau derrière les boutons, même identité
			// que l'écran titre. Une seule fois : init refire au
			// redimensionnement.
			ScreenEvents.afterBackground(this).register(
					(s, graphics, mouseX, mouseY, tick) -> drawPanel(graphics));
		}
		int cx = this.width / 2;
		int buttonsY = panelTop() + panelHeight() - 54;
		addRenderableWidget(Button.builder(
				Component.translatable("menu.project_eklipse.consent.accept"),
				btn -> decide(true)).bounds(cx - 134, buttonsY, 130, 20).build());
		addRenderableWidget(Button.builder(
				Component.translatable("menu.project_eklipse.consent.refuse"),
				btn -> decide(false)).bounds(cx + 4, buttonsY, 130, 20).build());
		addRenderableWidget(Button.builder(
				Component.translatable("menu.project_eklipse.consent.later"),
				btn -> onClose()).bounds(cx - 65, buttonsY + 24, 130, 20).build());
	}

	private void decide(boolean accepted) {
		// Persisté : accepté ou refusé, l'écran ne revient plus.
		// Refusé = aucun fichier créé, compagnons impossibles,
		// jusqu'à un éventuel /eklipse consentement oui en jeu.
		EklipseConfig.setConsent(accepted);
		this.minecraft.gui.setScreen(parent);
	}

	@Override
	public void onClose() {
		// « Plus tard » / Échap : rien n'est décidé ni créé,
		// on passe pour cette session, retour à l'écran titre.
		this.minecraft.gui.setScreen(parent);
	}

	private int panelWidth() {
		return Math.min(440, this.width - 24);
	}

	private int panelHeight() {
		return Math.min(300, this.height - 24);
	}

	private int panelTop() {
		return (this.height - panelHeight()) / 2;
	}

	private void drawPanel(GuiGraphicsExtractor graphics) {
		int w = graphics.guiWidth();
		int h = graphics.guiHeight();
		graphics.blit(BACKGROUND, 0, 0, w, h, 0.0f, 0.0f, 1.0f, 1.0f);
		int pw = panelWidth();
		int ph = panelHeight();
		int x = (w - pw) / 2;
		int y = (h - ph) / 2;
		graphics.fill(x, y, x + pw, y + ph, 0xE0050810);
		graphics.outline(x, y, pw, ph, GOLD);
		int logoH = ph >= 300 ? 80 : 40;
		graphics.blit(LOGO, w / 2 - logoH, y + 8, logoH * 2, logoH,
				0.0f, 0.0f, 1.0f, 1.0f);
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics,
			int mouseX, int mouseY, float delta) {
		super.extractRenderState(graphics, mouseX, mouseY, delta);
		int cx = this.width / 2;
		boolean compact = panelHeight() < 300;
		int y = panelTop() + (compact ? 54 : 96);
		centered(graphics, Component.translatable(
				"menu.project_eklipse.consent.title"), cx, y, GOLD);
		y += compact ? 14 : 16;
		for (int i = 1; i <= 5; i++) {
			centered(graphics, Component.translatable(
					"menu.project_eklipse.consent.line" + i), cx, y, WHITE);
			y += compact ? 10 : 12;
		}
		drawRecommended(graphics, cx, y + 2);
		centered(graphics, Component.translatable(
				"menu.project_eklipse.consent.revoke"), cx, y + 30, ICE);
	}

	/** Recommandation d'Alexandre, visible mais sans pression :
	 *  refus et « Plus tard » restent aussi faciles. */
	private void drawRecommended(GuiGraphicsExtractor graphics, int cx, int y) {
		centered(graphics, Component.translatable(
				"menu.project_eklipse.recommend.line1"), cx, y, GOLD);
		centered(graphics, Component.translatable(
				"menu.project_eklipse.recommend.line2"), cx, y + 12, GOLD);
	}

	private void centered(GuiGraphicsExtractor graphics, Component text,
			int cx, int y, int color) {
		graphics.text(this.font, text,
				cx - this.font.width(text) / 2, y, color, true);
	}
}
