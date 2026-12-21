package dev.trailmap.client;

import com.mojang.blaze3d.platform.InputConstants;
import dev.trailmap.TrailMap;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;

/** Client entrypoint: keybinds, minimap HUD element, per-tick chunk scanning. */
public class TrailMapClient implements ClientModInitializer {
	private static KeyMapping openMap;
	private static KeyMapping toggleMinimap;
	private static KeyMapping zoomMinimap;
	private static KeyMapping addWaypoint;

	private static ClientLevel lastLevel;
	private static int ticks;

	@Override
	public void onInitializeClient() {
		Settings.load();

		KeyMapping.Category category = KeyMapping.Category.register(Identifier.fromNamespaceAndPath(TrailMap.MOD_ID, "main"));
		openMap = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.trailmap.open_map", InputConstants.KEY_M, category));
		toggleMinimap = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.trailmap.toggle_minimap", InputConstants.KEY_N, category));
		zoomMinimap = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.trailmap.zoom_minimap", InputConstants.KEY_Z, category));
		addWaypoint = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.trailmap.add_waypoint", InputConstants.KEY_B, category));

		HudElementRegistry.attachElementBefore(VanillaHudElements.CHAT, Identifier.fromNamespaceAndPath(TrailMap.MOD_ID, "minimap"), MinimapHud::extract);

		ClientTickEvents.END_CLIENT_TICK.register(TrailMapClient::tick);

		// Safety net: write the maps if the game is closed without leaving the world first.
		Runtime.getRuntime().addShutdownHook(new Thread(WorldState::saveAll, "TrailMap-save"));
	}

	private static void tick(Minecraft mc) {
		ClientLevel level = mc.level;
		LocalPlayer player = mc.player;

		if (level != lastLevel) {
			lastLevel = level;
			if (level == null) {
				WorldState.unload();
			} else {
				String key = serverKey(mc);
				WorldState.switchTo(key != null ? key : "singleplayer", key != null);
			}
		}
		if (level == null || player == null) {
			return;
		}
		ticks++;

		while (openMap.consumeClick()) {
			mc.gui.setScreen(new WorldMapScreen());
		}
		while (toggleMinimap.consumeClick()) {
			Settings.toggleMinimap();
		}
		while (zoomMinimap.consumeClick()) {
			Settings.cycleMinimapZoom();
			MinimapHud.toast("Minimap zoom: " + Settings.minimapStep() + " block(s) per cell");
		}

		final int px = Mth.floor(player.getX());
		final int py = Mth.floor(player.getY());
		final int pz = Mth.floor(player.getZ());
		final String dim = WorldState.dimKey(level);

		while (addWaypoint.consumeClick()) {
			Waypoint wp = WorldState.addWaypoint(dim, px, py, pz);
			MinimapHud.toast("Added " + wp.name());
		}

		WorldState.map(dim).scanAround(level, px, pz, py, ticks, dim.contains("nether"));

		if (ticks % 1200 == 0) {
			WorldState.saveAll();
		}
	}

	/** A file-safe id for the multiplayer server we are on, or null in singleplayer. */
	private static String serverKey(Minecraft mc) {
		ServerData server = mc.getCurrentServer();
		if (server != null && server.ip != null && !server.ip.isEmpty()) {
			return "srv_" + WorldState.sanitize(server.ip);
		}
		return null;
	}
}
