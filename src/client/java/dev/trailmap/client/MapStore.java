package dev.trailmap.client;

import dev.trailmap.TrailMap;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.level.chunk.LevelChunk;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.HashMap;
import java.util.Map;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;

/** Everything explored in one dimension of one world/server. */
final class MapStore {
	private static final int MAGIC = 0x54524D31; // "TRM1"
	private static final int RADIUS = 7; // chunks scanned around the player
	private static final int WIDTH = RADIUS * 2 + 1;
	private static final int RESCAN_TICKS = 100;
	private static final int CHUNKS_PER_TICK = 3;

	private final HashMap<Long, ChunkTile> tiles = new HashMap<>();
	private int cursor;
	private boolean dirty;

	/** Bumped every time a tile changes; screens use it to know when to redraw. */
	volatile int version;

	static long key(int chunkX, int chunkZ) {
		return (chunkX & 0xFFFFFFFFL) | ((long) chunkZ << 32);
	}

	/** Colour (opaque ARGB) of the block column at the given world position, or 0 if unexplored. */
	synchronized int colorAt(int wx, int wz) {
		ChunkTile tile = tiles.get(key(wx >> 4, wz >> 4));
		if (tile == null) {
			return 0;
		}
		return tile.argb[((wz & 15) << 4) | (wx & 15)];
	}

	/** Scans a few loaded chunks around the player, refreshing old ones. Call once per client tick. */
	void scanAround(ClientLevel level, int playerX, int playerZ, int playerY, int now, boolean ceiling) {
		final int total = WIDTH * WIDTH;
		final int pcx = playerX >> 4;
		final int pcz = playerZ >> 4;
		int budget = CHUNKS_PER_TICK;

		for (int n = 0; n < total && budget > 0; n++) {
			cursor = (cursor + 1) % total;
			int cx = pcx + (cursor % WIDTH) - RADIUS;
			int cz = pcz + (cursor / WIDTH) - RADIUS;
			long k = key(cx, cz);

			ChunkTile tile;
			synchronized (this) {
				tile = tiles.get(k);
			}
			if (tile != null && now - tile.scannedAt < RESCAN_TICKS) {
				continue;
			}
			if (!level.hasChunk(cx, cz)) {
				continue;
			}

			LevelChunk chunk = level.getChunk(cx, cz);
			boolean isNew = tile == null;
			if (isNew) {
				tile = new ChunkTile();
			}
			ChunkScanner.scan(level, chunk, cx, cz, tile, ceiling, playerY);
			tile.scannedAt = now;
			if (isNew) {
				synchronized (this) {
					tiles.put(k, tile);
				}
			}
			dirty = true;
			version++;
			budget--;
		}
	}

	synchronized void save(Path file) throws IOException {
		if (!dirty) {
			return;
		}
		Files.createDirectories(file.getParent());
		Path tmp = file.resolveSibling(file.getFileName() + ".tmp");
		try (DataOutputStream out = new DataOutputStream(new BufferedOutputStream(new GZIPOutputStream(Files.newOutputStream(tmp))))) {
			out.writeInt(MAGIC);
			out.writeInt(tiles.size());
			for (Map.Entry<Long, ChunkTile> entry : tiles.entrySet()) {
				long k = entry.getKey();
				out.writeInt((int) k);
				out.writeInt((int) (k >> 32));
				for (int c : entry.getValue().argb) {
					out.writeInt(c);
				}
			}
		}
		Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING);
		dirty = false;
	}

	synchronized void load(Path file) {
		if (!Files.exists(file)) {
			return;
		}
		try (DataInputStream in = new DataInputStream(new BufferedInputStream(new GZIPInputStream(Files.newInputStream(file))))) {
			if (in.readInt() != MAGIC) {
				TrailMap.LOGGER.warn("Ignoring {}: unknown format", file);
				return;
			}
			int count = in.readInt();
			if (count < 0 || count > 5_000_000) {
				TrailMap.LOGGER.warn("Ignoring {}: bad chunk count {}", file, count);
				return;
			}
			for (int n = 0; n < count; n++) {
				int cx = in.readInt();
				int cz = in.readInt();
				ChunkTile tile = new ChunkTile();
				for (int i = 0; i < 256; i++) {
					tile.argb[i] = in.readInt();
				}
				tile.scannedAt = Integer.MIN_VALUE / 2; // forces a refresh when the chunk is next loaded
				tiles.put(key(cx, cz), tile);
			}
			dirty = false;
			version++;
		} catch (IOException e) {
			TrailMap.LOGGER.warn("Could not read {}: {}", file, e.toString());
		}
	}
}
