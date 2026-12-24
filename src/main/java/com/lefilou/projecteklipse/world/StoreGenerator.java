package com.lefilou.projecteklipse.world;

import com.lefilou.projecteklipse.ProjectEklipse;
import com.lefilou.projecteklipse.block.ModBlocks;
import com.lefilou.projecteklipse.entity.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * Génère la Galerie Éclipse dans l'overworld, une fois par monde.
 * Pas un magasin abandonné : un magasin impeccable, éclairé, ouvert
 * 24h/24, avec des mannequins pingouins en vitrine, un comptoir,
 * une clochette — et, au fond, la porte de la réserve.
 */
public final class StoreGenerator {
	private static final int WIDTH = 21;
	private static final int DEPTH = 15;
	private static final int HEIGHT = 6;
	private static BlockPos storeOrigin;
	private static boolean checked;
	private static int failedAttempts;

	private StoreGenerator() {
	}

	public static BlockPos storeOrigin() {
		return storeOrigin;
	}

	/** Nouveau serveur / nouveau monde : on repart de zéro. Sans ça,
	 *  rouvrir un autre monde en solo gardait l'ancien magasin en
	 *  mémoire et ne générait rien dans le nouveau. */
	public static void reset() {
		storeOrigin = null;
		checked = false;
		failedAttempts = 0;
	}

	public static void ensureStore(MinecraftServer server) {
		if (checked) {
			return;
		}
		checked = true;
		ServerLevel overworld = server.overworld();
		BlockPos spawn = overworld.getRespawnData().pos();
		int x = spawn.getX() + 32;
		int z = spawn.getZ() + 32;
		int y = overworld.getHeight(Heightmap.Types.WORLD_SURFACE, x, z);
		BlockPos origin = new BlockPos(x, y, z);
		// La hauteur de surface au coin peut changer (arbre, neige,
		// construction du joueur) : chercher la porte existante dans
		// la colonne avant de conclure que le magasin n'existe pas,
		// sinon on reconstruisait par-dessus l'ancien, mannequins en
		// double compris.
		for (int dy = -16; dy <= 16; dy++) {
			BlockPos doorPos = origin.offset(WIDTH / 2, 1 + dy, DEPTH - 1);
			if (overworld.getBlockState(doorPos).is(ModBlocks.RESERVE_DOOR)) {
				storeOrigin = origin.offset(0, dy, 0);
				ProjectEklipse.LOGGER.info("Galerie Éclipse déjà présente en {}", storeOrigin);
				return;
			}
		}
		storeOrigin = origin;
		try {
			build(overworld, origin);
		} catch (RuntimeException e) {
			// Une génération qui échoue ne doit jamais faire planter
			// le serveur ni boucler à chaque tick. Réessais bornés :
			// avant, checked=true dès le départ, donc un échec
			// transitoire = plus jamais de magasin dans ce monde.
			ProjectEklipse.LOGGER.error("Génération de la Galerie Éclipse échouée", e);
			if (++failedAttempts < 3) {
				checked = false;
			}
			return;
		}
		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			player.sendSystemMessage(Component.literal(
					"§bLa Galerie Éclipse a ouvert près du spawn. §7Ouverte 24h/24. Pour toujours. §8("
							+ origin.getX() + ", " + origin.getY() + ", " + origin.getZ() + ")"));
		}
		ProjectEklipse.LOGGER.info("Galerie Éclipse générée en {}", origin);
	}

	public static void tick(MinecraftServer server) {
		if (!checked && !server.getPlayerList().getPlayers().isEmpty()) {
			ensureStore(server);
		}
	}

	/** Pose seulement si différent : évite éclairage/maillage inutiles. */
	private static final BlockPos.MutableBlockPos CURSOR = new BlockPos.MutableBlockPos();

	private static void setIfDifferent(ServerLevel level, BlockPos o, int x, int y, int z,
			BlockState state) {
		CURSOR.set(o.getX() + x, o.getY() + y, o.getZ() + z);
		if (level.getBlockState(CURSOR) != state) {
			level.setBlock(CURSOR, state, 2);
		}
	}

	private static void build(ServerLevel level, BlockPos o) {
		BlockState wall = ModBlocks.GALLERY_WALL.defaultBlockState();
		BlockState floor = ModBlocks.COLD_FLOOR.defaultBlockState();
		BlockState ceiling = ModBlocks.CEILING_PANEL.defaultBlockState();
		BlockState lamp = ModBlocks.ECLIPSE_LAMP.defaultBlockState();
		BlockState shelf = ModBlocks.AISLE_SHELF.defaultBlockState();
		BlockState article = ModBlocks.ARTICLE.defaultBlockState();
		BlockState glass = Blocks.GLASS.defaultBlockState();
		BlockState air = Blocks.AIR.defaultBlockState();

		for (int x = 0; x < WIDTH; x++) {
			for (int z = 0; z < DEPTH; z++) {
				boolean border = x == 0 || z == 0 || x == WIDTH - 1 || z == DEPTH - 1;
				setIfDifferent(level, o, x, 0, z, floor);
				for (int y = 1; y <= HEIGHT; y++) {
					BlockState state = air;
					if (border) {
						boolean window = z == 0 && y >= 2 && y <= 4 && x != WIDTH / 2;
						boolean door = z == 0 && x == WIDTH / 2 && y <= 3;
						state = door ? air : (window ? glass : wall);
					}
					setIfDifferent(level, o, x, y, z, state);
				}
				BlockState ceil = (x % 4 == 2 && z % 4 == 2) ? lamp : ceiling;
				setIfDifferent(level, o, x, HEIGHT + 1, z, ceil);
			}
		}
		// Allées impeccables, articles bien rangés. Trop bien rangés.
		for (int row = 0; row < 3; row++) {
			int z = 4 + row * 3;
			for (int x = 2; x < WIDTH - 2; x++) {
				if (x == WIDTH / 2) {
					continue;
				}
				for (int y = 1; y <= 3; y++) {
					setIfDifferent(level, o, x, y, z,
							y == 2 && x % 5 == 0 ? article : shelf);
				}
			}
		}
		// Comptoir + clochette, près de l'entrée.
		for (int x = WIDTH / 2 - 3; x <= WIDTH / 2 + 3; x++) {
			setIfDifferent(level, o, x, 1, 2,
					ModBlocks.CHECKOUT_COUNTER.defaultBlockState());
		}
		setIfDifferent(level, o, WIDTH / 2, 2, 2,
				ModBlocks.SERVICE_BELL.defaultBlockState());
		// Au fond : la porte de la réserve. Elle ne s'ouvre qu'en éclipse totale.
		setIfDifferent(level, o, WIDTH / 2, 1, DEPTH - 1,
				ModBlocks.RESERVE_DOOR.defaultBlockState());
		setIfDifferent(level, o, WIDTH / 2, 2, DEPTH - 1,
				ModBlocks.RESERVE_DOOR.defaultBlockState());
		setIfDifferent(level, o, WIDTH / 2, 3, DEPTH - 1, wall);
		// Mannequins pingouins en vitrine. Ils ne bougent pas. Normalement.
		for (int i = -1; i <= 1; i += 2) {
			var mannequin = ModEntities.CLIENT_PENGUIN.create(level, EntitySpawnReason.EVENT);
			if (mannequin != null) {
				mannequin.setStatue(true);
				mannequin.setPos(o.getX() + WIDTH / 2 + i * 6 + 0.5,
						o.getY() + 1, o.getZ() + 1.5);
				level.addFreshEntity(mannequin);
			}
		}
	}
}
