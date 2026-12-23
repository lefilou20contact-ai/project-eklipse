package com.lefilou.projecteklipse.command;

import com.lefilou.projecteklipse.companion.CompanionServer;
import com.lefilou.projecteklipse.horror.EklipseConfig;
import com.lefilou.projecteklipse.horror.HorrorFiles;
import com.lefilou.projecteklipse.item.ModItems;
import com.lefilou.projecteklipse.entity.ModEntities;
import com.lefilou.projecteklipse.world.EclipseCycle;
import com.lefilou.projecteklipse.world.ReserveDimension;
import com.lefilou.projecteklipse.world.StoreGenerator;
import com.mojang.brigadier.Command;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

/**
 * /eklipse — consentement, compagnons, carte, magasin, phase.
 * Le consentement est explicite, révocable, et expliqué en jeu.
 */
public final class EklipseCommands {
	private EklipseCommands() {
	}

	public static void register() {
		CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> {
			dispatcher.register(Commands.literal("eklipse")
					.then(Commands.literal("consentement")
							.then(Commands.literal("oui").executes(ctx -> {
								EklipseConfig.setConsent(true);
								ServerPlayer player = ctx.getSource().getPlayerOrException();
								HorrorFiles.onConsentGranted(player.getGameProfile().name());
								ctx.getSource().sendSuccess(() -> Component.literal(
										"§aConsentement accordé. §7Le mod créera ses fichiers uniquement dans "
												+ EklipseConfig.dedicatedFolder()
												+ " — jamais ailleurs, et ne lira aucun de tes fichiers. "
												+ "Retrait : /eklipse consentement non"), false);
								return Command.SINGLE_SUCCESS;
							}))
							.then(Commands.literal("non").executes(ctx -> {
								EklipseConfig.setConsent(false);
								EklipseConfig.setCompanionsEnabled(false);
								CompanionServer.stop();
								ctx.getSource().sendSuccess(() -> Component.literal(
										"§7Consentement retiré. Le mod ne touchera plus à ton ordinateur. "
												+ "Tu peux supprimer le dossier ProjectEklipse."), false);
								return Command.SINGLE_SUCCESS;
							})))
					.then(Commands.literal("compagnons")
							.then(Commands.literal("oui").executes(ctx -> {
								if (!EklipseConfig.hasConsent()) {
									ctx.getSource().sendFailure(Component.literal(
											"§cD'abord le consentement : /eklipse consentement oui"));
									return 0;
								}
								EklipseConfig.setCompanionsEnabled(true);
								String code = CompanionServer.start();
								if (code == null) {
									ctx.getSource().sendFailure(Component.literal(
											"§cServeur compagnon impossible à démarrer (port "
													+ EklipseConfig.companionPort() + " occupé ?)"));
									return 0;
								}
								ctx.getSource().sendSuccess(() -> Component.literal(
										"§aCompagnons actifs. §7Sur ton téléphone ou ton 2e écran, ouvre "
												+ "http://<ip-de-ce-pc>:" + EklipseConfig.companionPort()
												+ " et entre le code d'appairage : §e" + code), false);
								return Command.SINGLE_SUCCESS;
							}))
							.then(Commands.literal("non").executes(ctx -> {
								EklipseConfig.setCompanionsEnabled(false);
								CompanionServer.stop();
								ctx.getSource().sendSuccess(() -> Component.literal(
										"§7Compagnons désactivés. Les autres écrans se taisent."), false);
								return Command.SINGLE_SUCCESS;
							})))
					.then(Commands.literal("screamer")
							.executes(ctx -> {
								ctx.getSource().sendSuccess(() -> Component.literal(
										EklipseConfig.screamerEnabled()
												? "§7Screamer automatique : §aactivé§7. Couper : /eklipse screamer non"
												: "§7Screamer automatique : §cdésactivé§7 (version de test). "
														+ "Réactiver : /eklipse screamer oui"), false);
								return Command.SINGLE_SUCCESS;
							})
							.then(Commands.literal("oui").executes(ctx -> {
								EklipseConfig.setScreamerEnabled(true);
								ctx.getSource().sendSuccess(() -> Component.literal(
										"§aScreamer automatique activé. §7À l'appel caisse, le pingouin "
												+ "s'affichera en plein écran. Couper : /eklipse screamer non"), false);
								return Command.SINGLE_SUCCESS;
							}))
							.then(Commands.literal("non").executes(ctx -> {
								EklipseConfig.setScreamerEnabled(false);
								ctx.getSource().sendSuccess(() -> Component.literal(
										"§7Screamer automatique désactivé. §7L'appel caisse, le son et "
												+ "les compagnons continuent, sans le visage plein écran."), false);
								return Command.SINGLE_SUCCESS;
							})))
					.then(Commands.literal("test").executes(ctx -> {
						ServerPlayer player = ctx.getSource().getPlayerOrException();
						if (!CompanionServer.isRunning()) {
							ctx.getSource().sendFailure(Component.literal(
									"§cCompagnons éteints. D'abord : /eklipse consentement oui, "
											+ "puis /eklipse compagnons oui"));
							return 0;
						}
						CompanionServer.emit("screamer",
								"TEST — APPEL CAISSE : " + player.getGameProfile().name());
						HorrorFiles.appendJournal("Test compagnons demandé par "
								+ player.getGameProfile().name() + ".");
						ctx.getSource().sendSuccess(() -> Component.literal(
								"§7Événement de test envoyé à tous tes écrans appairés."), false);
						return Command.SINGLE_SUCCESS;
					}))
					.then(Commands.literal("carte").executes(ctx -> {
						ServerPlayer player = ctx.getSource().getPlayerOrException();
						player.getInventory().add(new ItemStack(ModItems.LOYALTY_CARD));
						ctx.getSource().sendSuccess(() -> Component.literal(
								"§7Une carte de fidélité. Clic droit : phase d'éclipse et étiquettes."), false);
						return Command.SINGLE_SUCCESS;
					}))
					.then(Commands.literal("phase").executes(ctx -> {
						ctx.getSource().sendSuccess(() -> Component.literal(
								"§bÉclipse " + com.lefilou.projecteklipse.world.EclipseCycle.phase().label
										+ " §7— encore ~"
										+ com.lefilou.projecteklipse.world.EclipseCycle.secondsLeft()
										+ " s. La porte de la réserve ne s'ouvre qu'en phase Totale."), false);
						return Command.SINGLE_SUCCESS;
					}))
					.then(Commands.literal("aide").executes(ctx -> {
						ctx.getSource().sendSuccess(() -> Component.literal(
								"§bPROJECT: EKLIPSE §7— /eklipse phase|magasin|carte|galerie|reserve|clients|consentement|compagnons|screamer|test. "
										+ "Clic droit : clochette, comptoir, étagères, articles, plafonniers, porte, caisse. "
										+ "Accroupi + clic droit : lire, demander, sonner deux fois (à vos risques)."), false);
						return Command.SINGLE_SUCCESS;
					}))
					.then(Commands.literal("galerie").executes(ctx -> {
						ServerPlayer player = ctx.getSource().getPlayerOrException();
						var origin = StoreGenerator.storeOrigin();
						if (origin == null) {
							ctx.getSource().sendFailure(Component.literal("§7La Galerie n'a pas encore ouvert..."));
							return 0;
						}
						player.teleportTo(origin.getX() + 10.5, origin.getY() + 1, origin.getZ() + 1.5);
						ctx.getSource().sendSuccess(() -> Component.literal(
								"§bBienvenue à la Galerie Éclipse. §7Ouverte 24h/24. Pour toujours."), false);
						return Command.SINGLE_SUCCESS;
					}))
					.then(Commands.literal("reserve").executes(ctx -> {
						ServerPlayer player = ctx.getSource().getPlayerOrException();
						ReserveDimension.enter(player, ctx.getSource().getLevel());
						return Command.SINGLE_SUCCESS;
					}))
					.then(Commands.literal("clients").executes(ctx -> {
						ServerPlayer player = ctx.getSource().getPlayerOrException();
						var level = ctx.getSource().getLevel();
						int spawned = 0;
						for (int i = 0; i < 3; i++) {
							var penguin = ModEntities.CLIENT_PENGUIN.create(level,
									net.minecraft.world.entity.EntitySpawnReason.EVENT);
							if (penguin != null) {
								penguin.setPos(player.getX() + (i - 1) * 4.0, player.getY(), player.getZ() + 6.0);
								level.addFreshEntity(penguin);
								spawned++;
							}
						}
						int count = spawned;
						ctx.getSource().sendSuccess(() -> Component.literal(
								"§7" + count + " client(s) sont entrés. Phase " + EclipseCycle.phase().label
										+ " : " + (EclipseCycle.phase() == EclipseCycle.Phase.CLAIRE
												? "ils font semblant d'être des mannequins."
												: "ne les fixez pas. Ne les ignorez pas non plus.")), false);
						return Command.SINGLE_SUCCESS;
					}))
					.then(Commands.literal("magasin").executes(ctx -> {
						var origin = StoreGenerator.storeOrigin();
						ctx.getSource().sendSuccess(() -> Component.literal(origin == null
								? "§7La Galerie n'a pas encore ouvert..."
								: "§7La Galerie Éclipse : §e" + origin.getX() + ", "
										+ origin.getY() + ", " + origin.getZ()), false);
						return Command.SINGLE_SUCCESS;
					})));
		});
	}
}
