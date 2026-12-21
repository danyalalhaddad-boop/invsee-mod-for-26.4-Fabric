package dev.trailmap.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

import java.util.Arrays;

/**
 * Fullscreen world map. Everything is driven by on-screen buttons (pan, zoom, centre on me, add/remove
 * waypoint), so it does not depend on any mouse or keyboard event API. Esc closes it.
 */
public final class WorldMapScreen extends Screen {
	/** Blocks per map cell at each zoom level. */
	private static final int[] STEPS = {1, 2, 4, 8, 16, 32, 64};
	private static final int CELL = 4;
	/** Height of the button bar at the bottom. */
	private static final int STRIP = 28;

	private final String dim;
	private int centerX;
	private int centerZ;
	private int zoom = 2;

	private String message;
	private long messageUntil;

	// cached rectangles (x1, y1, x2, y2, colour) for the current view
	private int[] rects = new int[5 * 4096];
	private int rectCount;
	private int builtCenterX = Integer.MIN_VALUE;
	private int builtCenterZ;
	private int builtZoom = -1;
	private int builtVersion = -1;
	private int builtWidth;
	private int builtHeight;
	private int viewBaseX;
	private int viewBaseZ;

	public WorldMapScreen() {
		super(Component.literal("TrailMap"));
		Minecraft mc = Minecraft.getInstance();
		this.dim = mc.level == null ? "unknown" : WorldState.dimKey(mc.level);
		if (mc.player != null) {
			this.centerX = Mth.floor(mc.player.getX());
			this.centerZ = Mth.floor(mc.player.getZ());
		}
	}

	@Override
	protected void init() {
		final String[] labels = {"<", ">", "^", "v", "+", "-", "Me", "WP+", "WP-", "Done"};
		final int[] widths = {20, 20, 20, 20, 20, 20, 28, 34, 34, 44};
		final Runnable[] actions = {
				() -> pan(-1, 0),
				() -> pan(1, 0),
				() -> pan(0, -1),
				() -> pan(0, 1),
				() -> zoom = Math.max(0, zoom - 1),
				() -> zoom = Math.min(STEPS.length - 1, zoom + 1),
				this::centerOnPlayer,
				this::addWaypoint,
				this::removeWaypoint,
				() -> Minecraft.getInstance().gui.setScreen(null)
		};

		int total = 0;
		for (int w : widths) {
			total += w + 4;
		}
		total -= 4;

		int x = (this.width - total) / 2;
		int y = this.height - 24;
		for (int i = 0; i < labels.length; i++) {
			final Runnable action = actions[i];
			this.addRenderableWidget(Button.builder(Component.literal(labels[i]), button -> action.run())
					.bounds(x, y, widths[i], 20)
					.build());
			x += widths[i] + 4;
		}
	}

	private void pan(int dx, int dz) {
		int amount = STEPS[zoom] * 12;
		centerX += dx * amount;
		centerZ += dz * amount;
	}

	private void centerOnPlayer() {
		LocalPlayer player = Minecraft.getInstance().player;
		if (player != null) {
			centerX = Mth.floor(player.getX());
			centerZ = Mth.floor(player.getZ());
		}
	}

	private void addWaypoint() {
		LocalPlayer player = Minecraft.getInstance().player;
		int y = player == null ? 64 : Mth.floor(player.getY());
		Waypoint wp = WorldState.addWaypoint(dim, centerX, y, centerZ);
		say("Added " + wp.name() + " at " + wp.x() + ", " + wp.z());
	}

	private void removeWaypoint() {
		Waypoint removed = WorldState.removeNearest(dim, centerX, centerZ, Math.max(4, 3 * STEPS[zoom]));
		say(removed == null ? "No waypoint near the map centre" : "Removed " + removed.name());
	}

	private void say(String text) {
		message = text;
		messageUntil = System.currentTimeMillis() + 2500;
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics) {
		// Vanilla background and the buttons first, then the map on top of the area above the button bar.
		super.extractRenderState(graphics);

		Minecraft mc = Minecraft.getInstance();
		final int mapHeight = this.height - STRIP;
		final int step = STEPS[zoom];
		MapStore store = WorldState.map(dim);

		graphics.fill(0, 0, this.width, mapHeight, 0xFF101418);

		if (needsRebuild(store)) {
			rebuild(store);
		}
		for (int i = 0; i < rectCount; i++) {
			int o = i * 5;
			graphics.fill(rects[o], rects[o + 1], rects[o + 2], Math.min(rects[o + 3], mapHeight), rects[o + 4]);
		}

		// waypoints
		for (Waypoint wp : WorldState.waypoints(dim)) {
			int sx = (int) ((wp.x() + 0.5 - viewBaseX) * CELL / step);
			int sy = (int) ((wp.z() + 0.5 - viewBaseZ) * CELL / step);
			if (sx < 0 || sy < 0 || sx >= this.width || sy >= mapHeight) {
				continue;
			}
			graphics.fill(sx - 3, sy - 3, sx + 4, sy + 4, 0xFF000000);
			graphics.fill(sx - 2, sy - 2, sx + 3, sy + 3, wp.color());
			graphics.text(this.font, wp.name(), sx + 6, sy - 4, 0xFFFFFFFF, true);
		}

		// player
		LocalPlayer player = mc.player;
		if (player != null) {
			int sx = (int) ((player.getX() - viewBaseX) * CELL / step);
			int sy = (int) ((player.getZ() - viewBaseZ) * CELL / step);
			if (sx >= 0 && sy >= 0 && sx < this.width && sy < mapHeight) {
				graphics.fill(sx - 3, sy - 3, sx + 4, sy + 4, 0xFFFFFFFF);
				graphics.fill(sx - 2, sy - 2, sx + 3, sy + 3, 0xFFFF3030);
			}
		}

		// centre cross-hair (this is where "WP+" drops a waypoint)
		int cx = this.width / 2;
		int cy = mapHeight / 2;
		graphics.fill(cx - 6, cy, cx + 7, cy + 1, 0xAAFFFFFF);
		graphics.fill(cx, cy - 6, cx + 1, cy + 7, 0xAAFFFFFF);

		graphics.text(this.font, "X " + centerX + "   Z " + centerZ + "   " + step + " block(s) per cell", 6, 6, 0xFFFFFFFF, true);
		graphics.text(this.font, "Add a waypoint at the cross-hair with WP+. Esc closes.", 6, 18, 0xFFB0B0B0, true);
		if (message != null) {
			if (System.currentTimeMillis() < messageUntil) {
				graphics.text(this.font, message, 6, 30, 0xFFFFE066, true);
			} else {
				message = null;
			}
		}
	}

	private boolean needsRebuild(MapStore store) {
		return builtCenterX != centerX || builtCenterZ != centerZ || builtZoom != zoom
				|| builtVersion != store.version || builtWidth != this.width || builtHeight != this.height;
	}

	private void rebuild(MapStore store) {
		final int step = STEPS[zoom];
		final int cols = this.width / CELL + 1;
		final int rows = (this.height - STRIP) / CELL + 1;
		viewBaseX = Math.floorDiv(centerX, step) * step - (cols / 2) * step;
		viewBaseZ = Math.floorDiv(centerZ, step) * step - (rows / 2) * step;
		rectCount = 0;

		for (int r = 0; r < rows; r++) {
			int wz = viewBaseZ + r * step + step / 2;
			int runStart = 0;
			int runColor = store.colorAt(viewBaseX + step / 2, wz);
			for (int c = 1; c < cols; c++) {
				int color = store.colorAt(viewBaseX + c * step + step / 2, wz);
				if (color != runColor) {
					if (runColor != 0) {
						addRect(runStart * CELL, r * CELL, c * CELL, (r + 1) * CELL, runColor);
					}
					runStart = c;
					runColor = color;
				}
			}
			if (runColor != 0) {
				addRect(runStart * CELL, r * CELL, cols * CELL, (r + 1) * CELL, runColor);
			}
		}

		builtCenterX = centerX;
		builtCenterZ = centerZ;
		builtZoom = zoom;
		builtVersion = store.version;
		builtWidth = this.width;
		builtHeight = this.height;
	}

	private void addRect(int x1, int y1, int x2, int y2, int color) {
		int o = rectCount * 5;
		if (o + 5 > rects.length) {
			rects = Arrays.copyOf(rects, rects.length * 2);
		}
		rects[o] = x1;
		rects[o + 1] = y1;
		rects[o + 2] = x2;
		rects[o + 3] = y2;
		rects[o + 4] = color;
		rectCount++;
	}
}
