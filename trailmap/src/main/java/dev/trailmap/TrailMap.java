package dev.trailmap;

import net.fabricmc.api.ModInitializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Common entrypoint. It runs on both the dedicated server and the client.
 *
 * The map itself is built entirely on each client from the chunks the server already sends, so the
 * server side has nothing to do except be present. Having the same jar on both sides is what lets
 * a server that checks for matching mods accept clients running TrailMap.
 */
public class TrailMap implements ModInitializer {
	public static final String MOD_ID = "trailmap";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitialize() {
		LOGGER.info("TrailMap loaded.");
	}
}
