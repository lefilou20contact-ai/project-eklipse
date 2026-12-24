package com.lefilou.projecteklipse.world;

import com.lefilou.projecteklipse.block.ModBlocks;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Génère la Réserve par cellules de 16x16, déterministes : des allées
 * de stock froides, étagères pleines, articles étiquetés à arracher,
 * plafonniers qui obéissent à l'éclipse. Aucune carte pré-créée,
 * aucun labyrinthe jaune : un entrepôt qui ne finit jamais.
 *
 * Optimisation petit PC (Celeron N3350, 4 Go, HD Graphics 500) :
 * avant, franchir une frontière de cellule construisait jusqu'à
 * 3 cellules d'un coup dans le même tick, soit ~5 400 setBlock avec
 * mises à jour d'éclairage et de maillage — un gros à-coup de FPS.
 * Maintenant les cellules sont mises en file et construites par
 * tranches de colonnes, quelques centaines de blocs par tick, et on
 * ne pose un bloc que s'il diffère de l'existant (la plupart des
 * poses « air sur air » ne coûtent plus rien). Seule la cellule
 * d'arrivée est construite immédiatement, pour que le joueur
 * atterrisse sur un sol.
 */
public final class ReserveBuilder {
	public static final int CELL = 16;
	private static final int WALL_HEIGHT = 5;
	/** Colonnes construites par tick : 2 colonnes = ~224 blocs max. */
	private static final int COLUMNS_PER_TICK = 2;
	private static final Set<Long> BUILT_CELLS = new HashSet<>();
	private static final Set<Long> QUEUED_CELLS = new HashSet<>();
	private static final Deque<Long> QUEUE = new ArrayDeque<>();
	private static final BlockPos.MutableBlockPos CURSOR = new BlockPos.MutableBlockPos();

	private static long buildingKey;
	private static int buildingColumn = -1;

	private ReserveBuilder() {
	}

	/** Nouveau serveur / nouveau monde : les cellules « déjà
	 *  construites » de l'ancien monde ne doivent pas empêcher la
	 *  construction dans le nouveau (sol absent, chute assurée). */
	public static void reset() {
		BUILT_CELLS.clear();
		QUEUED_CELLS.clear();
		QUEUE.clear();
		buildingColumn = -1;
	}

	private static long cellKey(int cx, int cz) {
		return ((long) cx << 32) | (cz & 0xffffffffL);
	}

	private static int hash(int x, int z, int salt) {
		int h = x * 374761393 + z * 668265263 + salt * (int) 2246822519L;
		h = (h ^ (h >> 13)) * 1274126177;
		return h ^ (h >> 16);
	}

	/** Met en file les cellules manquantes autour d'un point (centre d'abord). */
	public static void ensureAround(ServerLevel level, int blockX, int blockZ, int radiusCells) {
		int pcx = Math.floorDiv(blockX, CELL);
		int pcz = Math.floorDiv(blockZ, CELL);
		for (int r = 0; r <= radiusCells; r++) {
			for (int dx = -r; dx <= r; dx++) {
				for (int dz = -r; dz <= r; dz++) {
					if (Math.max(Math.abs(dx), Math.abs(dz)) != r) {
						continue;
					}
					long key = cellKey(pcx + dx, pcz + dz);
					// File bornée : une téléportation lointaine répétée ne
					// doit pas accumuler des milliers de cellules en attente.
					if (QUEUE.size() < 128 && !BUILT_CELLS.contains(key) && QUEUED_CELLS.add(key)) {
						QUEUE.addLast(key);
					}
				}
			}
		}
	}

	/** Entrée dans la Réserve : cellule d'arrivée immédiate, reste en file. */
	public static void ensureArea(ServerLevel level, int blockX, int blockZ) {
		int pcx = Math.floorDiv(blockX, CELL);
		int pcz = Math.floorDiv(blockZ, CELL);
		long center = cellKey(pcx, pcz);
		if (BUILT_CELLS.add(center)) {
			QUEUED_CELLS.remove(center);
			for (int x = 0; x < CELL; x++) {
				buildColumn(level, pcx, pcz, x);
			}
			finishCell(level, pcx, pcz);
		} else if (buildingColumn >= 0 && buildingKey == center) {
			// Cellule d'arrivée en cours de construction par tranches :
			// la terminer maintenant, sinon le joueur tombe dans une
			// cellule à moitié construite et tick() la reconstruit
			// par-dessus ensuite.
			for (int x = buildingColumn; x < CELL; x++) {
				buildColumn(level, pcx, pcz, x);
			}
			finishCell(level, pcx, pcz);
			buildingColumn = -1;
		}
		ensureAround(level, blockX, blockZ, 2);
	}

	/** Avance la construction en file, budget fixe par tick. */
	public static void tick(ServerLevel level) {
		int budget = COLUMNS_PER_TICK;
		while (budget > 0) {
			if (buildingColumn < 0) {
				Long next = QUEUE.pollFirst();
				if (next == null) {
					return;
				}
				QUEUED_CELLS.remove(next);
				if (!BUILT_CELLS.add(next)) {
					continue;
				}
				buildingKey = next;
				buildingColumn = 0;
			}
			int cx = (int) (buildingKey >> 32);
			int cz = (int) buildingKey;
			buildColumn(level, cx, cz, buildingColumn);
			buildingColumn++;
			budget--;
			if (buildingColumn >= CELL) {
				finishCell(level, cx, cz);
				buildingColumn = -1;
			}
		}
	}

	private static void setIfDifferent(ServerLevel level, int x, int y, int z, BlockState state) {
		CURSOR.set(x, y, z);
		if (level.getBlockState(CURSOR) != state) {
			level.setBlock(CURSOR, state, 2);
		}
	}

	private static void buildColumn(ServerLevel level, int cx, int cz, int x) {
		int baseX = cx * CELL;
		int baseZ = cz * CELL;
		int floorY = ReserveDimension.FLOOR_Y;
		BlockState floor = ModBlocks.COLD_FLOOR.defaultBlockState();
		BlockState wall = ModBlocks.GALLERY_WALL.defaultBlockState();
		BlockState ceiling = ModBlocks.CEILING_PANEL.defaultBlockState();
		BlockState lamp = ModBlocks.ECLIPSE_LAMP.defaultBlockState();
		BlockState shelf = ModBlocks.AISLE_SHELF.defaultBlockState();
		BlockState article = ModBlocks.ARTICLE.defaultBlockState();
		BlockState air = Blocks.AIR.defaultBlockState();

		// Hachages de murs calculés une fois par colonne, pas par bloc.
		boolean northWall = Math.floorMod(hash(cx, cz, 11), 100) < 45
				&& x != Math.floorMod(hash(cx, cz, 12), CELL);
		boolean westWallColumn = x == 0 && Math.floorMod(hash(cx, cz, 13), 100) < 45;
		int westGap = Math.floorMod(hash(cx, cz, 14), CELL);

		int wx = baseX + x;
		for (int z = 0; z < CELL; z++) {
			int wz = baseZ + z;
			setIfDifferent(level, wx, floorY, wz, floor);
			// Allées : rangées d'étagères tous les 4 blocs, ouvertures déterministes.
			boolean shelfRow = z % 4 == 2 && x > 0 && x < CELL - 1;
			int gap = Math.floorMod(hash(cx, cz, z), CELL);
			boolean isShelf = shelfRow && x != gap && x != gap + 1;
			boolean isWall = (z == 0 && northWall) || (westWallColumn && z != westGap);
			for (int y = 1; y <= WALL_HEIGHT; y++) {
				BlockState state = air;
				if (isWall) {
					state = wall;
				} else if (isShelf && y <= 3) {
					// Certains articles portent une étiquette à arracher.
					boolean tagged = y == 2
							&& Math.floorMod(hash(wx, wz, 21), 100) < 9;
					state = tagged ? article : shelf;
				}
				setIfDifferent(level, wx, floorY + y, wz, state);
			}
			BlockState ceil = (x % 4 == 2 && z % 4 == 2) ? lamp : ceiling;
			setIfDifferent(level, wx, floorY + WALL_HEIGHT + 1, wz, ceil);
		}
	}

	private static void finishCell(ServerLevel level, int cx, int cz) {
		if (cx != 0 || cz != 0) {
			return;
		}
		// La caisse de sortie, près du point d'arrivée (8, 8).
		int floorY = ReserveDimension.FLOOR_Y;
		for (int x = 5; x <= 11; x++) {
			setIfDifferent(level, x, floorY + 1, 3,
					ModBlocks.CHECKOUT_COUNTER.defaultBlockState());
		}
		setIfDifferent(level, 8, floorY + 2, 3,
				ModBlocks.EXIT_CHECKOUT.defaultBlockState());
		setIfDifferent(level, 8, floorY + 1, 12,
				ModBlocks.SERVICE_BELL.defaultBlockState());
	}
}
