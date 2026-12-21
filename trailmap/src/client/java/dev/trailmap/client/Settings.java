package dev.trailmap.client;

import dev.trailmap.TrailMap;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/** Tiny persisted settings (config/trailmap.properties). */
final class Settings {
	/** Blocks represented by one minimap cell. */
	static final int[] MINIMAP_STEPS = {1, 2, 4, 8};

	static boolean minimapEnabled = true;
	static int minimapZoom = 1;

	private Settings() {
	}

	static int minimapStep() {
		return MINIMAP_STEPS[minimapZoom];
	}

	static void cycleMinimapZoom() {
		minimapZoom = (minimapZoom + 1) % MINIMAP_STEPS.length;
		save();
	}

	static void toggleMinimap() {
		minimapEnabled = !minimapEnabled;
		save();
	}

	private static Path file() {
		return FabricLoader.getInstance().getConfigDir().resolve("trailmap.properties");
	}

	static void load() {
		Path file = file();
		if (!Files.exists(file)) {
			return;
		}
		Properties props = new Properties();
		try (InputStream in = Files.newInputStream(file)) {
			props.load(in);
			minimapEnabled = Boolean.parseBoolean(props.getProperty("minimapEnabled", "true"));
			int zoom = Integer.parseInt(props.getProperty("minimapZoom", "1").trim());
			minimapZoom = Math.max(0, Math.min(MINIMAP_STEPS.length - 1, zoom));
		} catch (IOException | NumberFormatException e) {
			TrailMap.LOGGER.warn("Could not read {}: {}", file, e.toString());
		}
	}

	static void save() {
		Path file = file();
		Properties props = new Properties();
		props.setProperty("minimapEnabled", Boolean.toString(minimapEnabled));
		props.setProperty("minimapZoom", Integer.toString(minimapZoom));
		try {
			Files.createDirectories(file.getParent());
			try (OutputStream out = Files.newOutputStream(file)) {
				props.store(out, "TrailMap settings");
			}
		} catch (IOException e) {
			TrailMap.LOGGER.warn("Could not write {}: {}", file, e.toString());
		}
	}
}
