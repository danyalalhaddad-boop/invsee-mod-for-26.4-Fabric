package dev.trailmap.client;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.MapColor;

/**
 * Turns a loaded chunk into a 16x16 colour tile using vanilla map colours, with simple hill shading
 * and water depth shading. Runs on the client thread, a few chunks per tick.
 */
final class ChunkScanner {
	private static final int NO_DATA = Integer.MIN_VALUE;

	private ChunkScanner() {
	}

	/**
	 * @param ceiling true for dimensions with a bedrock roof (the Nether): the surface is then searched
	 *                downward from {@code startY} instead of using the heightmap.
	 */
	static void scan(ClientLevel level, LevelChunk chunk, int chunkX, int chunkZ, ChunkTile tile, boolean ceiling, int startY) {
		final int bx = chunkX << 4;
		final int bz = chunkZ << 4;
		final int minY = level.getMinY();

		final int[] ys = new int[256];
		final int[] base = new int[256];
		final boolean[] water = new boolean[256];
		final BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();

		for (int z = 0; z < 16; z++) {
			for (int x = 0; x < 16; x++) {
				final int i = (z << 4) | x;
				ys[i] = NO_DATA;
				base[i] = 0;

				int y;
				if (ceiling) {
					y = findFloor(level, chunk, bx + x, bz + z, startY, minY, pos);
				} else {
					y = chunk.getHeight(Heightmap.Types.WORLD_SURFACE, x, z) - 1;
				}
				if (y == NO_DATA || y <= minY) {
					continue;
				}

				// Walk down through blocks that have no map colour (glass, air gaps, plants without colour).
				BlockState state = null;
				MapColor color = MapColor.NONE;
				for (int guard = 0; guard < 48 && y > minY; guard++) {
					pos.set(bx + x, y, bz + z);
					state = chunk.getBlockState(pos);
					color = state.getMapColor(level, pos);
					if (color != MapColor.NONE) {
						break;
					}
					y--;
				}
				if (state == null || color == MapColor.NONE) {
					continue;
				}

				ys[i] = y;
				double factor = 1.0;
				if (state.is(Blocks.WATER)) {
					int depth = 1;
					for (int d = 1; d < 24; d++) {
						pos.set(bx + x, y - d, bz + z);
						if (chunk.getBlockState(pos).is(Blocks.WATER)) {
							depth++;
						} else {
							break;
						}
					}
					factor = 1.0 - Math.min(depth, 20) * 0.028;
					water[i] = true;
				}
				base[i] = shade(color.col, factor);
			}
		}

		// Second pass: hill shading against the block to the north.
		for (int z = 0; z < 16; z++) {
			for (int x = 0; x < 16; x++) {
				final int i = (z << 4) | x;
				if (base[i] == 0) {
					tile.argb[i] = 0;
					continue;
				}
				if (water[i]) {
					tile.argb[i] = base[i];
					continue;
				}
				int yNorth = (z > 0 && ys[i - 16] != NO_DATA) ? ys[i - 16] : ys[i];
				int diff = Math.clamp(ys[i] - yNorth, -4, 4);
				tile.argb[i] = shade(base[i], 1.0 + diff * 0.07);
			}
		}
	}

	/** Finds the first solid block with air above it, scanning down from startY (used under a roof). */
	private static int findFloor(ClientLevel level, LevelChunk chunk, int wx, int wz, int startY, int minY, BlockPos.MutableBlockPos pos) {
		int top = Math.min(startY, 120);
		int bottom = Math.max(minY + 1, top - 110);
		for (int y = top; y > bottom; y--) {
			pos.set(wx, y, wz);
			if (chunk.getBlockState(pos).isAir()) {
				continue;
			}
			pos.set(wx, y + 1, wz);
			if (chunk.getBlockState(pos).isAir()) {
				return y;
			}
		}
		return NO_DATA;
	}

	static int shade(int rgb, double factor) {
		int r = Math.clamp((int) (((rgb >> 16) & 0xFF) * factor), 0, 255);
int g = Math.clamp((int) (((rgb >> 8) & 0xFF) * factor), 0, 255);
int b = Math.clamp((int) ((rgb & 0xFF) * factor), 0, 255);
		return 0xFF000000 | (r << 16) | (g << 8) | b;
	}
}
