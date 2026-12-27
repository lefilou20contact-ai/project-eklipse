package com.lefilou.projecteklipse;

import com.lefilou.projecteklipse.block.ModBlocks;
import com.lefilou.projecteklipse.command.EklipseCommands;
import com.lefilou.projecteklipse.entity.ModEntities;
import com.lefilou.projecteklipse.horror.HorrorDirector;
import com.lefilou.projecteklipse.item.ModItems;
import com.lefilou.projecteklipse.world.ReserveDimension;
import com.lefilou.projecteklipse.world.StoreGenerator;
import net.fabricmc.api.ModInitializer;
import com.lefilou.projecteklipse.companion.CompanionServer;
import com.lefilou.projecteklipse.world.EclipseCycle;
import com.lefilou.projecteklipse.world.ReserveBuilder;
import com.lefilou.projecteklipse.horror.EklipseConfig;
import com.lefilou.projecteklipse.network.BlackoutPayload;
import com.lefilou.projecteklipse.network.CinematicPayload;
import com.lefilou.projecteklipse.network.FakeCrashPayload;
import com.lefilou.projecteklipse.network.GlitchPayload;
import com.lefilou.projecteklipse.network.ScreamerPayload;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.fabricmc.fabric.api.creativetab.v1.FabricCreativeModeTab;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.CreativeModeTab;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.world.item.ItemStack;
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
		PayloadTypeRegistry.clientboundPlay().register(
				ScreamerPayload.TYPE, ScreamerPayload.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(
				BlackoutPayload.TYPE, BlackoutPayload.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(
				GlitchPayload.TYPE, GlitchPayload.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(
				CinematicPayload.TYPE, CinematicPayload.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(
				FakeCrashPayload.TYPE, FakeCrashPayload.CODEC);
		// Mémoire du jeu (v0.10) : bloc le plus posé, approximé par
		// les clics droits avec un bloc en main. Aucune donnée PC.
		net.fabricmc.fabric.api.event.player.UseBlockCallback.EVENT.register(
				(player, level, hand, hit) -> {
					if (!level.isClientSide()
							&& player instanceof net.minecraft.server.level.ServerPlayer sp
							&& player.getItemInHand(hand).getItem()
									instanceof net.minecraft.world.item.BlockItem) {
						com.lefilou.projecteklipse.horror.PlayerMemory.onBlockPlaced(sp,
								net.minecraft.core.registries.BuiltInRegistries.ITEM
										.getKey(player.getItemInHand(hand).getItem())
										.getPath());
					}
					return net.minecraft.world.InteractionResult.PASS;
				});
		// Onglet créatif propre au mod : avant, blocs et objets
		// n'existaient dans aucun onglet (interface incomplète).
		var galerieTab = ResourceKey.create(Registries.CREATIVE_MODE_TAB,
				id("galerie"));
		Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, galerieTab,
				FabricCreativeModeTab.builder()
						.title(Component.translatable("itemGroup.project_eklipse.galerie"))
						.icon(() -> new ItemStack(ModItems.LOYALTY_CARD))
						.build());
		CreativeModeTabEvents.modifyOutputEvent(galerieTab).register(output -> {
			output.accept(ModItems.LOYALTY_CARD);
			output.accept(ModItems.PRICE_TAG);
			output.accept(ModBlocks.GALLERY_WALL);
			output.accept(ModBlocks.COLD_FLOOR);
			output.accept(ModBlocks.CEILING_PANEL);
			output.accept(ModBlocks.ECLIPSE_LAMP);
			output.accept(ModBlocks.AISLE_SHELF);
			output.accept(ModBlocks.ARTICLE);
			output.accept(ModBlocks.RESERVE_DOOR);
			output.accept(ModBlocks.CHECKOUT_COUNTER);
			output.accept(ModBlocks.SERVICE_BELL);
			output.accept(ModBlocks.EXIT_CHECKOUT);
		});
		ModEntities.register();
		ReserveDimension.register();
		EklipseCommands.register();
		HorrorDirector.register();

		ServerPlayConnectionEvents.JOIN.register((handler, sender, server) ->
				server.execute(() -> {
					StoreGenerator.ensureStore(server);
					HorrorDirector.onJoinPocketCheck(handler.player);
					welcome(handler.player);
				}));
		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) ->
				HorrorDirector.onDisconnect(handler.player.getUUID()));

		// Stabilité : à l'arrêt du serveur (retour au menu en solo,
		// changement de monde), tout l'état statique est remis à zéro
		// et le serveur compagnon est fermé proprement. Sans ça, un
		// nouveau monde héritait du magasin et des cellules de
		// l'ancien : Réserve sans sol, magasin absent, port occupé.
		ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
			CompanionServer.stop();
			StoreGenerator.reset();
			ReserveBuilder.reset();
			EclipseCycle.reset();
			HorrorDirector.reset();
		});

		ServerTickEvents.END_SERVER_TICK.register(server -> {
			StoreGenerator.tick(server);
			HorrorDirector.tick(server);
		});

		LOGGER.info("PROJECT: EKLIPSE chargé. La Galerie Éclipse est ouverte. Pour toujours.");
	}

	/** Accueil à la connexion : carte de fidélité si le joueur n'en a
	 *  pas, et le consentement PC expliqué avec un clic, au lieu d'être
	 *  caché dans une commande que personne ne devine (prompt points
	 *  4 et 6 : accès PC et création de fichiers, avec consentement). */
	private static void welcome(net.minecraft.server.level.ServerPlayer player) {
		boolean hasCard = player.getInventory().contains(
				new ItemStack(ModItems.LOYALTY_CARD));
		if (!hasCard) {
			ModItems.giveOrDrop(player, new ItemStack(ModItems.LOYALTY_CARD));
		}
		player.sendSystemMessage(Component.literal(
				"§b[Interphone] §7Bienvenue à la Galerie Éclipse, "
						+ player.getGameProfile().name()
						+ ". Carte de fidélité : clic droit. Magasin près du spawn, porte de la réserve au fond, éclipse totale requise."));
		if (!EklipseConfig.hasConsent()) {
			player.sendSystemMessage(Component.literal(
					"§8Effets sur ton ordinateur (fichiers flippants dans Documents/ProjectEklipse, autres écrans, téléphone) : uniquement avec ton consentement explicite, révocable. ")
					.append(Component.literal("§a[Accepter]")
							.withStyle(style -> style
									.withClickEvent(new ClickEvent.RunCommand(
											"/eklipse consentement oui"))
									.withHoverEvent(new HoverEvent.ShowText(
											Component.literal("Le mod écrira uniquement dans Documents/ProjectEklipse. Retrait : /eklipse consentement non"))))));
		}
	}
}
