package com.lefilou.projecteklipse.world;

import com.lefilou.projecteklipse.block.ModBlocks;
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
 */
public final class ReserveBuilder {
	public static final int CELL = 16;
	private static final int WALL_HEIGHT = 5;
	private static final Set<Long> BUILT_CELLS = new HashSet<>();

	private ReserveBuilder() {
	}

	private static long cellKey(int cx, int cz) {
		return ((long) cx << 32) | (cz & 0xffffffffL);
	}

	private static int hash(int x, int z, int salt) {
		int h = x * 374761393 + z * 668265263 + salt * (int) 2246822519L;
		h = (h ^ (h >> 13)) * 1274126177;
		return h ^ (h >> 16);
	}

	public static void ensureAround(ServerLevel level, int blockX, int blockZ, int radiusCells) {
		int pcx = Math.floorDiv(blockX, CELL);
		int pcz = Math.floorDiv(blockZ, CELL);
		for (int dx = -radiusCells; dx <= radiusCells; dx++) {
			for (int dz = -radiusCells; dz <= radiusCells; dz++) {
				buildCell(level, pcx + dx, pcz + dz);
			}
		}
	}

	public static void ensureArea(ServerLevel level, int blockX, int blockZ) {
		ensureAround(level, blockX, blockZ, 2);
	}

	private static void buildCell(ServerLevel level, int cx, int cz) {
		if (!BUILT_CELLS.add(cellKey(cx, cz))) {
			return;
		}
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
		boolean arrivalCell = cx == 0 && cz == 0;

		for (int x = 0; x < CELL; x++) {
			for (int z = 0; z < CELL; z++) {
				int wx = baseX + x;
				int wz = baseZ + z;
				level.setBlock(new BlockPos(wx, floorY, wz), floor, 2);
				// Allées : rangées d'étagères tous les 4 blocs, ouvertures déterministes.
				boolean shelfRow = z % 4 == 2 && x > 0 && x < CELL - 1;
				int gap = Math.floorMod(hash(cx, cz, z), CELL);
				boolean isShelf = shelfRow && x != gap && x != gap + 1;
				boolean isWall = (z == 0 && Math.floorMod(hash(cx, cz, 11), 100) < 45
						&& x != Math.floorMod(hash(cx, cz, 12), CELL))
						|| (x == 0 && Math.floorMod(hash(cx, cz, 13), 100) < 45
								&& z != Math.floorMod(hash(cx, cz, 14), CELL));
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
					level.setBlock(new BlockPos(wx, floorY + y, wz), state, 2);
				}
				BlockState ceil = (x % 4 == 2 && z % 4 == 2) ? lamp : ceiling;
				level.setBlock(new BlockPos(wx, floorY + WALL_HEIGHT + 1, wz), ceil, 2);
			}
		}
		if (arrivalCell) {
			// La caisse de sortie, près du point d'arrivée (8, 8).
			for (int x = 5; x <= 11; x++) {
				level.setBlock(new BlockPos(x, floorY + 1, 3),
						ModBlocks.CHECKOUT_COUNTER.defaultBlockState(), 2);
			}
			level.setBlock(new BlockPos(8, floorY + 2, 3),
					ModBlocks.EXIT_CHECKOUT.defaultBlockState(), 2);
			level.setBlock(new BlockPos(8, floorY + 1, 12),
					ModBlocks.SERVICE_BELL.defaultBlockState(), 2);
		}
	}
}
