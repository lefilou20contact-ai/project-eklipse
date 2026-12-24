package com.lefilou.projecteklipse.client;

import com.lefilou.projecteklipse.ProjectEklipse;
import com.lefilou.projecteklipse.companion.CompanionServer;
import com.lefilou.projecteklipse.horror.EklipseConfig;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

/**
 * Connexion compagnon dès la page d'accueil (demande d'Alexandre) :
 * accessible depuis l'écran titre, sans entrer dans un monde ni
 * taper de commande. État du serveur local, démarrer/arrêter,
 * adresse IP et code d'appairage affichés pour le téléphone
 * Android et la page iOS, appareils connectés.
 *
 * Opt-in strict : sans consentement, cet écran propose d'abord le
 * consentement au lieu de démarrer quoi que ce soit. Aucun
 * démarrage automatique : seul le bouton Démarrer lance le serveur.
 */
public final class CompanionScreen extends Screen {
	private static final Identifier BACKGROUND =
			ProjectEklipse.id("textures/gui/menu_background.png");
	private static final Identifier LOGO =
			ProjectEklipse.id("textures/gui/logo.png");
	private static final int GOLD = 0xFFE8C46A;
	private static final int ICE = 0xFFBFD9E8;
	private static final int WHITE = 0xFFFFFFFF;
	private static final int RED = 0xFFFF8A8A;

	private final Screen parent;
	private final String localAddress = CompanionServer.localAddress();
	private boolean backgroundHooked;
	private boolean startFailed;
	private Button consentButton;
	private Button startButton;
	private Button stopButton;

	public CompanionScreen(Screen parent) {
		super(Component.translatable("menu.project_eklipse.companion.title"));
		this.parent = parent;
	}

	@Override
	protected void init() {
		if (!backgroundHooked) {
			backgroundHooked = true;
			ScreenEvents.afterBackground(this).register(
					(s, graphics, mouseX, mouseY, tick) -> drawPanel(graphics));
		}
		int cx = this.width / 2;
		int buttonsY = panelTop() + panelHeight() - 54;
		consentButton = addRenderableWidget(Button.builder(
				Component.translatable("menu.project_eklipse.companion.consent"),
				btn -> this.minecraft.gui.setScreen(new ConsentScreen(this)))
				.bounds(cx - 100, buttonsY, 200, 20).build());
		startButton = addRenderableWidget(Button.builder(
				Component.translatable("menu.project_eklipse.companion.start"),
				btn -> start()).bounds(cx - 134, buttonsY, 130, 20).build());
		stopButton = addRenderableWidget(Button.builder(
				Component.translatable("menu.project_eklipse.companion.stop"),
				btn -> stop()).bounds(cx + 4, buttonsY, 130, 20).build());
		addRenderableWidget(Button.builder(
				Component.translatable("menu.project_eklipse.companion.back"),
				btn -> onClose()).bounds(cx - 65, buttonsY + 24, 130, 20).build());
		refreshButtons();
	}

	private void start() {
		if (!EklipseConfig.hasConsent()) {
			return;
		}
		EklipseConfig.setCompanionsEnabled(true);
		startFailed = CompanionServer.start() == null;
		refreshButtons();
	}

	private void stop() {
		EklipseConfig.setCompanionsEnabled(false);
		CompanionServer.stop();
		startFailed = false;
		refreshButtons();
	}

	private void refreshButtons() {
		boolean consent = EklipseConfig.hasConsent();
		boolean running = CompanionServer.isRunning();
		consentButton.visible = !consent;
		startButton.visible = consent;
		stopButton.visible = consent;
		startButton.active = consent && !running;
		stopButton.active = consent && running;
	}

	@Override
	public void onClose() {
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
		int y = panelTop() + (panelHeight() < 300 ? 54 : 96);
		centered(graphics, Component.translatable(
				"menu.project_eklipse.companion.title"), cx, y, GOLD);
		y += 18;
		if (!EklipseConfig.hasConsent()) {
			centered(graphics, Component.translatable(
					"menu.project_eklipse.companion.need_consent"), cx, y, WHITE);
			drawRecommended(graphics, cx, y + 16);
			centered(graphics, Component.translatable(
					"menu.project_eklipse.companion.optin"), cx, y + 44, ICE);
			return;
		}
		boolean running = CompanionServer.isRunning();
		centered(graphics, Component.translatable(running
				? "menu.project_eklipse.companion.running"
				: "menu.project_eklipse.companion.stopped"), cx, y,
				running ? GOLD : ICE);
		y += 16;
		if (running) {
			centered(graphics, Component.literal("http://" + localAddress
					+ ":" + EklipseConfig.companionPort()), cx, y, WHITE);
			y += 14;
			centered(graphics, Component.translatable(
					"menu.project_eklipse.companion.code",
					CompanionServer.pairingCode()), cx, y, GOLD);
			y += 14;
			centered(graphics, Component.translatable(
					"menu.project_eklipse.companion.devices",
					CompanionServer.connectedDevices()), cx, y, WHITE);
			y += 14;
		} else if (startFailed) {
			centered(graphics, Component.translatable(
					"menu.project_eklipse.companion.failed",
					EklipseConfig.companionPort()), cx, y, RED);
			y += 14;
		}
		centered(graphics, Component.translatable(
				"menu.project_eklipse.companion.optin"), cx, y + 4, ICE);
		drawRecommended(graphics, cx, y + 20);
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
