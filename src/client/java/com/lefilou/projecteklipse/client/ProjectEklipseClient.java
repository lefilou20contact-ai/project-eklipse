package com.lefilou.projecteklipse.client;

import com.lefilou.projecteklipse.ProjectEklipse;
import com.lefilou.projecteklipse.entity.ModEntities;
import com.lefilou.projecteklipse.world.ReserveDimension;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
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
	@Override
	public void onInitializeClient() {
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
			graphics.fill(0, 0, w, h, 0x1410243A);
			graphics.fill(0, 0, w, 24, 0x50000000);
			graphics.fill(0, h - 24, w, h, 0x50000000);
			String label = "GALERIE ÉCLIPSE — LA RÉSERVE";
			graphics.text(client.font, Component.literal(label),
					(w - client.font.width(label)) / 2, 8, 0xBFD9E8, true);
			// Liserés dorés et logo : même identité que le menu.
			graphics.fill(0, 24, w, 25, 0xFFE8C46A);
			graphics.fill(0, h - 25, w, h - 24, 0xFFE8C46A);
			graphics.blit(ProjectEklipse.id("textures/gui/logo.png"),
					6, h - 54, 96, 48, 0.0f, 0.0f, 1.0f, 1.0f);
		});

		ProjectEklipse.LOGGER.info("PROJECT: EKLIPSE client prêt. Ne fixe pas les autres clients.");
	}
}
