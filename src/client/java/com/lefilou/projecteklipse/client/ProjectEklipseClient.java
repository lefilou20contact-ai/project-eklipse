package com.lefilou.projecteklipse.client;

import com.lefilou.projecteklipse.ProjectEklipse;
import com.lefilou.projecteklipse.entity.ModEntities;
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

	@Override
	public void onInitializeClient() {
		ModelLayerRegistry.registerModelLayer(ClientPenguinRenderer.LAYER,
				ClientPenguinModel::createBodyLayer);
		EntityRendererRegistry.register(ModEntities.CLIENT_PENGUIN,
				ClientPenguinRenderer::new);

		EclipseMenu.register();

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
