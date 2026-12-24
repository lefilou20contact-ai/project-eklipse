package com.lefilou.projecteklipse.client;

import com.lefilou.projecteklipse.ProjectEklipse;
import com.lefilou.projecteklipse.entity.ModEntities;
import com.lefilou.projecteklipse.network.BlackoutPayload;
import com.lefilou.projecteklipse.network.ScreamerPayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import com.lefilou.projecteklipse.world.ReserveDimension;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

/**
 * Côté client : rendu du pingouin-client et interface propre au mod
 * (prompt d'origine : « le jeu aura sa propre interface ») — menu
 * éclipse/glitch sur l'écran titre et la pause (EclipseMenu), et dans
 * la Réserve, l'écran se voile de bleu froid sous l'enseigne de la
 * Galerie. Logo et textures : assets/project_eklipse.
 */
public class ProjectEklipseClient implements ClientModInitializer {
	// Mis en cache : avant, un Identifier et un Component étaient
	// recréés à chaque frame, plus un voile plein écran (overdraw
	// coûteux sur GPU intégré). Il ne reste que les bandes haut/bas.
	private static final net.minecraft.resources.Identifier LOGO =
			ProjectEklipse.id("textures/gui/logo.png");
	private static final Component LABEL =
			Component.literal("GALERIE ÉCLIPSE — LA RÉSERVE");
	private static int labelWidth = -1;
	private static final net.minecraft.resources.Identifier SCREAMER =
			ProjectEklipse.id("textures/gui/screamer.png");
	private static volatile long screamerUntil;
	private static volatile long blackoutStart;
	private static volatile boolean blackoutFlicker;

	@Override
	public void onInitializeClient() {
		ModelLayerRegistry.registerModelLayer(ClientPenguinRenderer.LAYER,
				ClientPenguinModel::createBodyLayer);
		EntityRendererRegistry.register(ModEntities.CLIENT_PENGUIN,
				ClientPenguinRenderer::new);

		EclipseMenu.register();

		// Screamer pingouin plein écran, 0,7 s, ordonné par le serveur
		// lors d'un appel caisse. Aucun voile permanent : juste le choc.
		ClientPlayNetworking.registerGlobalReceiver(ScreamerPayload.TYPE,
								(payload, context) -> {
					// Opt-in local aussi : le réglage du serveur ne doit
					// pas imposer le plein écran à un client qui l'a coupé.
					if (com.lefilou.projecteklipse.horror.EklipseConfig.screamerEnabled()) {
						screamerUntil = System.currentTimeMillis() + 700;
					}
				});
		HudElementRegistry.addLast(ProjectEklipse.id("screamer_hud"),
				(graphics, tickCounter) -> {
					long left = screamerUntil - System.currentTimeMillis();
					if (left <= 0) {
						return;
					}
					int w = graphics.guiWidth();
					int h = graphics.guiHeight();
					int size = Math.min(w, h);
					int jitter = (int) ((left / 40) % 3 - 1) * 6;
					graphics.fill(0, 0, w, h, 0xFF000000);
					graphics.blit(SCREAMER, (w - size) / 2 + jitter,
							(h - size) / 2, size, size, 0.0f, 0.0f, 1.0f, 1.0f);
				});

		// Écran noir de cinématique village : clignote avec effet
		// de lumière si le screamer est activé des deux côtés,
		// sinon simple fondu noir atténué. Arrêt net, joueur libre.
		ClientPlayNetworking.registerGlobalReceiver(BlackoutPayload.TYPE,
				(payload, context) -> {
					blackoutFlicker = payload.flicker()
							&& com.lefilou.projecteklipse.horror.EklipseConfig
									.screamerEnabled();
					blackoutStart = System.currentTimeMillis();
				});
		HudElementRegistry.addLast(ProjectEklipse.id("blackout_hud"),
				(graphics, tickCounter) -> {
					long elapsed = System.currentTimeMillis() - blackoutStart;
					if (blackoutStart == 0 || elapsed < 0 || elapsed > 1400) {
						return;
					}
					int w = graphics.guiWidth();
					int h = graphics.guiHeight();
					if (!blackoutFlicker) {
						int alpha = elapsed < 350
								? (int) (elapsed * 255 / 350)
								: elapsed > 1050
										? (int) ((1400 - elapsed) * 255 / 350)
										: 255;
						graphics.fill(0, 0, w, h, (alpha << 24));
						return;
					}
					// Lumière qui vacille : noir, trou de lumière,
					// flash pâle, noir plus long, puis arrêt net.
					long phase = elapsed % 280;
					if (phase < 150) {
						graphics.fill(0, 0, w, h, 0xFF000000);
					} else if (phase < 200) {
						graphics.fill(0, 0, w, h, 0x66FFF3C4);
					} else if (phase < 240) {
						graphics.fill(0, 0, w, h, 0xCC000000);
					}
				});

		HudElementRegistry.addLast(ProjectEklipse.id("reserve_hud"), (graphics, tickCounter) -> {
			Minecraft client = Minecraft.getInstance();
			if (client.level == null || client.player == null
					|| !ReserveDimension.isReserve(client.level)) {
				return;
			}
			int w = graphics.guiWidth();
			int h = graphics.guiHeight();
			graphics.fill(0, 0, w, 24, 0x50000000);
			graphics.fill(0, h - 24, w, h, 0x50000000);
			if (labelWidth < 0) {
				labelWidth = client.font.width(LABEL);
			}
			graphics.text(client.font, LABEL,
					(w - labelWidth) / 2, 8, 0xBFD9E8, true);
			// Liserés dorés et logo : même identité que le menu.
			graphics.fill(0, 24, w, 25, 0xFFE8C46A);
			graphics.fill(0, h - 25, w, h - 24, 0xFFE8C46A);
			graphics.blit(LOGO,
					6, h - 54, 96, 48, 0.0f, 0.0f, 1.0f, 1.0f);
		});

		ProjectEklipse.LOGGER.info("PROJECT: EKLIPSE client prêt. Ne fixe pas les autres clients.");
	}
}
