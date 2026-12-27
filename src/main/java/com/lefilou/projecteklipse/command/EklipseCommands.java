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

	/** Commandes sensibles (consentement, compagnons, screamer,
	 *  téléports, spawns) : propriétaire solo ou gamemaster seulement.
	 *  Avant, n'importe quel joueur d'un serveur pouvait accorder le
	 *  consentement fichiers sur la machine hôte. */
	private static boolean canAdmin(net.minecraft.commands.CommandSourceStack source) {
		if (source.permissions().hasPermission(
				net.minecraft.server.permissions.Permissions.COMMANDS_GAMEMASTER)) {
			return true;
		}
		ServerPlayer player = source.getPlayer();
		return player != null && source.getServer().isSingleplayerOwner(player.nameAndId());
	}

	public static void register() {
		CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> {
			dispatcher.register(Commands.literal("eklipse")
					.executes(ctx -> {
						ctx.getSource().sendSuccess(() -> Component.literal(
								"§bPROJECT: EKLIPSE §7— /eklipse aide pour les commandes."), false);
						return Command.SINGLE_SUCCESS;
					})
					.then(Commands.literal("consentement").requires(EklipseCommands::canAdmin)
							.then(Commands.literal("oui").executes(ctx -> {
								// Joueur d'abord : depuis la console, le consentement
								// était accordé avant l'exception.
								ServerPlayer player = ctx.getSource().getPlayerOrException();
								EklipseConfig.setConsent(true);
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
					.then(Commands.literal("compagnons").requires(EklipseCommands::canAdmin)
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
					.then(Commands.literal("screamer").requires(EklipseCommands::canAdmin)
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
					.then(Commands.literal("test").requires(EklipseCommands::canAdmin).executes(ctx -> {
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
					.then(Commands.literal("evenement").requires(EklipseCommands::canAdmin)
							.then(Commands.literal("telephone").executes(ctx -> {
								if (!com.lefilou.projecteklipse.horror.HorrorDirector
										.forcePhoneEvent(ctx.getSource().getServer())) {
									ctx.getSource().sendFailure(Component.literal(
											"\u00a7cCompagnons \u00e9teints ou consentement absent."));
									return 0;
								}
								ctx.getSource().sendSuccess(() -> Component.literal(
										"\u00a77\u00c9v\u00e9nement t\u00e9l\u00e9phone envoy\u00e9."), false);
								return Command.SINGLE_SUCCESS;
							}))
							.then(Commands.literal("village").executes(ctx -> {
								ServerPlayer player = ctx.getSource().getPlayerOrException();
								if (!com.lefilou.projecteklipse.horror.HorrorDirector
										.forceVillage(player)) {
									ctx.getSource().sendFailure(Component.literal(
											"\u00a77Pas ici. La cin\u00e9matique village se joue dehors."));
									return 0;
								}
								ctx.getSource().sendSuccess(() -> Component.literal(
										"\u00a77Cin\u00e9matique village lanc\u00e9e devant toi."), false);
								return Command.SINGLE_SUCCESS;
							}))
							.then(Commands.literal("poche").executes(ctx -> {
								ServerPlayer player = ctx.getSource().getPlayerOrException();
								if (!com.lefilou.projecteklipse.horror.HorrorDirector
										.forcePocket(player)) {
									ctx.getSource().sendFailure(Component.literal(
											"\u00a77Poche impossible ici ou d\u00e9j\u00e0 en cours."));
									return 0;
								}
								ctx.getSource().sendSuccess(() -> Component.literal(
										"\u00a77Notification envoy\u00e9e. Ne bouge pas."), false);
								return Command.SINGLE_SUCCESS;
							}))
							.then(Commands.literal("clientzero").executes(ctx -> {
							ServerPlayer player = ctx.getSource().getPlayerOrException();
							if (!com.lefilou.projecteklipse.horror.HorrorDirector
									.forceClientZero(player)) {
								ctx.getSource().sendFailure(Component.literal(
										"\u00a77Client Zéro déjà là, ou impossible ici."));
								return 0;
							}
							ctx.getSource().sendSuccess(() -> Component.literal(
									"\u00a77Il est dans ton angle mort. Ne te retourne pas tout de suite."), false);
							return Command.SINGLE_SUCCESS;
						}))
						.then(Commands.literal("fauxcrash").executes(ctx -> {
							ServerPlayer player = ctx.getSource().getPlayerOrException();
							if (!com.lefilou.projecteklipse.horror.HorrorDirector
									.forceFakeCrash(player)) {
								ctx.getSource().sendFailure(Component.literal(
										"\u00a77Faux crash impossible : désactivé (/eklipse fauxcrash oui), déjà fait cette session, en l'air, en Réserve ou hostile proche."));
								return 0;
							}
							return Command.SINGLE_SUCCESS;
						}))
						.then(Commands.literal("corruption").executes(ctx -> {
								ServerPlayer player = ctx.getSource().getPlayerOrException();
								if (!com.lefilou.projecteklipse.horror.HorrorDirector
										.forceCorruption(player)) {
									ctx.getSource().sendFailure(Component.literal(
											"\u00a77Corruption impossible ici ou d\u00e9j\u00e0 en cours."));
									return 0;
								}
								ctx.getSource().sendSuccess(() -> Component.literal(
										"\u00a77Un chunk proche se corrompt, restauration dans 20 s."), false);
								return Command.SINGLE_SUCCESS;
							})))
					.then(Commands.literal("fauxcrash").requires(EklipseCommands::canAdmin)
						.executes(ctx -> {
							ctx.getSource().sendSuccess(() -> Component.literal(
									EklipseConfig.fakeCrashEnabled()
											? "\u00a77Faux crash : \u00a7aactivé\u00a77 (une fois par session, jamais en combat/hauteur). Couper : /eklipse fauxcrash non"
											: "\u00a77Faux crash : \u00a7cdésactivé\u00a77 (version de test). Réactiver : /eklipse fauxcrash oui"), false);
							return Command.SINGLE_SUCCESS;
						})
						.then(Commands.literal("oui").executes(ctx -> {
							EklipseConfig.setFakeCrashEnabled(true);
							ctx.getSource().sendSuccess(() -> Component.literal(
									"\u00a7aFaux crash activé. \u00a77Pseudo en jeu uniquement, aucune donnée de ton PC. Couper : /eklipse fauxcrash non"), false);
							return Command.SINGLE_SUCCESS;
						}))
						.then(Commands.literal("non").executes(ctx -> {
							EklipseConfig.setFakeCrashEnabled(false);
							ctx.getSource().sendSuccess(() -> Component.literal(
									"\u00a77Faux crash désactivé."), false);
							return Command.SINGLE_SUCCESS;
						})))
				.then(Commands.literal("plan").requires(EklipseCommands::canAdmin)
						.then(Commands.argument("numero",
								com.mojang.brigadier.arguments.IntegerArgumentType.integer(1, 10))
								.executes(ctx -> {
									ServerPlayer player = ctx.getSource().getPlayerOrException();
									int shot = com.mojang.brigadier.arguments.IntegerArgumentType
											.getInteger(ctx, "numero");
									if (!com.lefilou.projecteklipse.horror.HorrorDirector
											.startPlan(player, shot)) {
										ctx.getSource().sendFailure(Component.literal(
												"\u00a77Plan impossible ici ou déjà en cours. Annuler : /eklipse secours"));
										return 0;
									}
									ctx.getSource().sendSuccess(() -> Component.literal(
											"\u00a77Plan teaser " + shot + "/10 lancé. Filme, puis monte (docs/TEASER-v0.10.md)."), false);
									return Command.SINGLE_SUCCESS;
								})))
				.then(Commands.literal("cinematique").requires(EklipseCommands::canAdmin)
							.executes(ctx -> {
								ServerPlayer player = ctx.getSource().getPlayerOrException();
								if (!com.lefilou.projecteklipse.horror.HorrorDirector
										.startCinematic(player)) {
									ctx.getSource().sendFailure(Component.literal(
											"\u00a77Cin\u00e9matique impossible ici, d\u00e9j\u00e0 en cours, "
													+ "dans la poche, ou cooldown de 5 minutes."));
									return 0;
								}
								ctx.getSource().sendSuccess(() -> Component.literal(
										"\u00a77Cin\u00e9matique d'approche de la fin lanc\u00e9e. Annuler : /eklipse secours"), false);
								return Command.SINGLE_SUCCESS;
							}))
					.then(Commands.literal("secours").executes(ctx -> {
						ServerPlayer player = ctx.getSource().getPlayerOrException();
						if (com.lefilou.projecteklipse.horror.HorrorDirector
								.cancelCinematic(player)) {
							ctx.getSource().sendSuccess(() -> Component.literal(
									"\u00a77Secours. Cin\u00e9matique annul\u00e9e, retour \u00e0 l'origine."), false);
							return Command.SINGLE_SUCCESS;
						}
						if (!com.lefilou.projecteklipse.horror.HorrorDirector
								.rescuePocket(player)) {
							ctx.getSource().sendFailure(Component.literal(
									"\u00a77Secours indisponible : pas dans la poche, ou moins de 3 minutes dedans."));
							return 0;
						}
						ctx.getSource().sendSuccess(() -> Component.literal(
								"\u00a77Secours. Tu es sorti de la poche."), false);
						return Command.SINGLE_SUCCESS;
					}))
					.then(Commands.literal("carte").executes(ctx -> {
						ServerPlayer player = ctx.getSource().getPlayerOrException();
						ModItems.giveOrDrop(player, new ItemStack(ModItems.LOYALTY_CARD));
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
								"§bPROJECT: EKLIPSE §7— /eklipse phase|magasin|carte|galerie|reserve|clients|consentement|compagnons|screamer|fauxcrash|test|evenement|cinematique|plan|secours. "
										+ "Clic droit : clochette, comptoir, étagères, articles, plafonniers, porte, caisse. "
										+ "Accroupi + clic droit : lire, demander, sonner deux fois (à vos risques)."), false);
						return Command.SINGLE_SUCCESS;
					}))
					.then(Commands.literal("galerie").requires(EklipseCommands::canAdmin).executes(ctx -> {
						ServerPlayer player = ctx.getSource().getPlayerOrException();
						var origin = StoreGenerator.storeOrigin();
						if (origin == null) {
							ctx.getSource().sendFailure(Component.literal("§7La Galerie n'a pas encore ouvert..."));
							return 0;
						}
						// Téléportation inter-dimension : depuis la Réserve,
						// teleportTo gardait les coordonnées dans la mauvaise
						// dimension.
						player.teleport(new net.minecraft.world.level.portal.TeleportTransition(
								ctx.getSource().getServer().overworld(),
								new net.minecraft.world.phys.Vec3(origin.getX() + 10.5, origin.getY() + 1, origin.getZ() + 1.5),
								net.minecraft.world.phys.Vec3.ZERO,
								player.getYRot(), player.getXRot(), java.util.Set.of(),
								net.minecraft.world.level.portal.TeleportTransition.DO_NOTHING));
						ctx.getSource().sendSuccess(() -> Component.literal(
								"§bBienvenue à la Galerie Éclipse. §7Ouverte 24h/24. Pour toujours."), false);
						return Command.SINGLE_SUCCESS;
					}))
					.then(Commands.literal("reserve").requires(EklipseCommands::canAdmin).executes(ctx -> {
						ServerPlayer player = ctx.getSource().getPlayerOrException();
						ReserveDimension.enter(player, ctx.getSource().getLevel());
						return Command.SINGLE_SUCCESS;
					}))
					.then(Commands.literal("clients").requires(EklipseCommands::canAdmin).executes(ctx -> {
						ServerPlayer player = ctx.getSource().getPlayerOrException();
						var level = ctx.getSource().getLevel();
						// Même plafond que le régisseur : la commande en
						// boucle invoquait des clients sans limite (FPS).
						int room = Math.max(0, 12 - com.lefilou.projecteklipse.horror.HorrorDirector.clientsPresent(level));
						if (room == 0) {
							ctx.getSource().sendFailure(Component.literal(
									"§7La Galerie est pleine. Les clients déjà là suffisent."));
							return 0;
						}
						int spawned = 0;
						for (int i = 0; i < Math.min(3, room); i++) {
							var penguin = ModEntities.CLIENT_PENGUIN.create(level,
									net.minecraft.world.entity.EntitySpawnReason.EVENT);
							if (penguin != null) {
								penguin.setPos(player.getX() + (i - 1) * 4.0, player.getY(), player.getZ() + 6.0);
								if (level.addFreshEntity(penguin)) {
									spawned++;
								}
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
