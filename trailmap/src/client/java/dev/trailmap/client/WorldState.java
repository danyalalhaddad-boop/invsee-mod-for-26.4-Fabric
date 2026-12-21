package dev.trailmap.client;

import dev.trailmap.TrailMap;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.multiplayer.ClientLevel;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Holds the maps and waypoints of the world/server the player is currently in, and saves them to
 * {@code <game dir>/trailmap/<server>/}. Singleplayer worlds are kept in memory only.
 */
final class WorldState {
	private static final int[] WAYPOINT_COLORS = {
			0xFFE53935, 0xFF1E88E5, 0xFF43A047, 0xFFFDD835,
			0xFF8E24AA, 0xFFFB8C00, 0xFF00ACC1, 0xFFEC407A
	};

	private static final Object LOCK = new Object();
	private static final Map<String, MapStore> MAPS = new HashMap<>();
	private static final List<Waypoint> WAYPOINTS = new ArrayList<>();

	private static String serverKey;
	private static boolean persist;

	private WorldState() {
	}

	static Path root() {
		return FabricLoader.getInstance().getGameDir().resolve("trailmap");
	}

	static String sanitize(String s) {
		return s.replaceAll("[^A-Za-z0-9_.-]", "_");
	}

	/** A short, file-safe name for the level's dimension, e.g. "minecraft_overworld". */
	static String dimKey(ClientLevel level) {
		String s = String.valueOf(level.dimension());
		int slash = s.lastIndexOf('/');
		if (slash >= 0) {
			s = s.substring(slash + 1);
		}
		return sanitize(s.replace("]", "").trim());
	}

	static void switchTo(String key, boolean persistToDisk) {
		synchronized (LOCK) {
			if (key.equals(serverKey)) {
				return;
			}
			saveLocked();
			MAPS.clear();
			WAYPOINTS.clear();
			serverKey = key;
			persist = persistToDisk;
			if (persist) {
				loadWaypointsLocked();
			}
		}
	}

	static void unload() {
		synchronized (LOCK) {
			saveLocked();
			MAPS.clear();
			WAYPOINTS.clear();
			serverKey = null;
			persist = false;
		}
	}

	static MapStore map(String dim) {
		synchronized (LOCK) {
			MapStore store = MAPS.get(dim);
			if (store == null) {
				store = new MapStore();
				if (persist && serverKey != null) {
					store.load(root().resolve(serverKey).resolve(dim + ".trm"));
				}
				MAPS.put(dim, store);
			}
			return store;
		}
	}

	static void saveAll() {
		synchronized (LOCK) {
			saveLocked();
		}
	}

	// ---- waypoints ----------------------------------------------------------------------------

	static List<Waypoint> waypoints(String dim) {
		synchronized (LOCK) {
			List<Waypoint> out = new ArrayList<>();
			for (Waypoint wp : WAYPOINTS) {
				if (wp.dim().equals(dim)) {
					out.add(wp);
				}
			}
			return out;
		}
	}

	static Waypoint addWaypoint(String dim, int x, int y, int z) {
		synchronized (LOCK) {
			int index = WAYPOINTS.size();
			Waypoint wp = new Waypoint("WP" + (index + 1), x, y, z, dim, WAYPOINT_COLORS[index % WAYPOINT_COLORS.length]);
			WAYPOINTS.add(wp);
			saveWaypointsLocked();
			return wp;
		}
	}

	/** Removes the waypoint closest to (x, z) if it is within maxDistance blocks. Returns it, or null. */
	static Waypoint removeNearest(String dim, int x, int z, int maxDistance) {
		synchronized (LOCK) {
			Waypoint best = null;
			long bestDist = (long) maxDistance * maxDistance;
			for (Waypoint wp : WAYPOINTS) {
				if (!wp.dim().equals(dim)) {
					continue;
				}
				long dx = wp.x() - x;
				long dz = wp.z() - z;
				long d = dx * dx + dz * dz;
				if (d <= bestDist) {
					bestDist = d;
					best = wp;
				}
			}
			if (best != null) {
				WAYPOINTS.remove(best);
				saveWaypointsLocked();
			}
			return best;
		}
	}

	// ---- persistence --------------------------------------------------------------------------

	private static void saveLocked() {
		if (serverKey == null || !persist) {
			return;
		}
		Path dir = root().resolve(serverKey);
		for (Map.Entry<String, MapStore> entry : MAPS.entrySet()) {
			try {
				entry.getValue().save(dir.resolve(entry.getKey() + ".trm"));
			} catch (IOException e) {
				TrailMap.LOGGER.warn("Could not save map {}: {}", entry.getKey(), e.toString());
			}
		}
		saveWaypointsLocked();
	}

	private static Path waypointFile() {
		return root().resolve(serverKey).resolve("waypoints.tsv");
	}

	private static void saveWaypointsLocked() {
		if (serverKey == null || !persist) {
			return;
		}
		List<String> lines = new ArrayList<>();
		for (Waypoint wp : WAYPOINTS) {
			String name = wp.name().replace('\t', ' ').replace('\n', ' ');
			lines.add(name + "\t" + wp.x() + "\t" + wp.y() + "\t" + wp.z() + "\t" + wp.dim() + "\t" + Integer.toHexString(wp.color()));
		}
		try {
			Path file = waypointFile();
			Files.createDirectories(file.getParent());
			Files.write(file, lines, StandardCharsets.UTF_8);
		} catch (IOException e) {
			TrailMap.LOGGER.warn("Could not save waypoints: {}", e.toString());
		}
	}

	private static void loadWaypointsLocked() {
		Path file = waypointFile();
		if (!Files.exists(file)) {
			return;
		}
		try {
			for (String line : Files.readAllLines(file, StandardCharsets.UTF_8)) {
				String[] p = line.split("\t");
				if (p.length < 6) {
					continue;
				}
				try {
					WAYPOINTS.add(new Waypoint(p[0], Integer.parseInt(p[1]), Integer.parseInt(p[2]), Integer.parseInt(p[3]),
							p[4], (int) Long.parseLong(p[5], 16)));
				} catch (NumberFormatException ignored) {
					// skip a damaged line
				}
			}
		} catch (IOException e) {
			TrailMap.LOGGER.warn("Could not read waypoints: {}", e.toString());
		}
	}
}
