package com.lefilou.projecteklipse;

import com.lefilou.projecteklipse.block.ModBlocks;
import com.lefilou.projecteklipse.command.EklipseCommands;
import com.lefilou.projecteklipse.entity.ModEntities;
import com.lefilou.projecteklipse.horror.HorrorDirector;
import com.lefilou.projecteklipse.item.ModItems;
import com.lefilou.projecteklipse.world.ReserveDimension;
import com.lefilou.projecteklipse.world.StoreGenerator;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * PROJECT: EKLIPSE — mod horreur créé par Eklipse, 3e IA de la série
 * vidéo d'Alexandre (LeFilou2.0). Interprétation originale du prompt
 * (Backrooms, magasin généré, pingouins, effets PC/téléphone) :
 * la Galerie Éclipse, un magasin impeccable qui vit au rythme d'un
 * cycle d'éclipse, et sa Réserve infinie gardée par des
 * pingouins-clients. Code et assets écrits par Eklipse, sans reprise
 * des dépôts de Mistral ni de ChatGPT.
 * Le jeu ne touche à l'ordinateur du joueur qu'avec son consentement
 * explicite, uniquement dans un dossier dédié (horror.HorrorFiles).
 */
public class ProjectEklipse implements ModInitializer {
	public static final String MOD_ID = "project_eklipse";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}

	@Override
	public void onInitialize() {
		ModBlocks.register();
		ModItems.register();
		ModEntities.register();
		ReserveDimension.register();
		EklipseCommands.register();
		HorrorDirector.register();

		ServerPlayConnectionEvents.JOIN.register((handler, sender, server) ->
				server.execute(() -> StoreGenerator.ensureStore(server)));

		ServerTickEvents.END_SERVER_TICK.register(server -> {
			StoreGenerator.tick(server);
			HorrorDirector.tick(server);
		});

		LOGGER.info("PROJECT: EKLIPSE chargé. La Galerie Éclipse est ouverte. Pour toujours.");
	}
}
