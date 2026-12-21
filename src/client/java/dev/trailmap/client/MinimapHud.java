package dev.trailmap.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;

/** The corner minimap. North is always up. Drawn with plain filled rectangles, merged into runs. */
final class MinimapHud {
	private static final int CELLS = 48;
	private static final int CELL_PX = 2;
	private static final int SIZE = CELLS * CELL_PX;
	private static final int MARGIN = 6;

	private static String toast;
	private static long toastUntil;

	private MinimapHud() {
	}

	static void toast(String message) {
		toast = message;
		toastUntil = System.currentTimeMillis() + 2500;
	}

	/**
	 * HUD callback. The trailing varargs is deliberate: it lets this one method reference satisfy the HUD
	 * element interface whether Fabric passes just the graphics object or graphics plus a delta tracker.
	 */
	static void extract(GuiGraphicsExtractor graphics, Object... ignored) {
		Minecraft mc = Minecraft.getInstance();
		ClientLevel level = mc.level;
		LocalPlayer player = mc.player;
		if (!Settings.minimapEnabled || level == null || player == null) {
			return;
		}

		String dim = WorldState.dimKey(level);
		MapStore store = WorldState.map(dim);

		final int px = Mth.floor(player.getX());
		final int py = Mth.floor(player.getY());
		final int pz = Mth.floor(player.getZ());
		final int step = Settings.minimapStep();

		final int x0 = mc.getWindow().getGuiScaledWidth() - SIZE - MARGIN;
		final int y0 = MARGIN;

		// frame + background for unexplored cells
		graphics.fill(x0 - 2, y0 - 2, x0 + SIZE + 2, y0 + SIZE + 2, 0xFF1A1A1A);
		graphics.fill(x0, y0, x0 + SIZE, y0 + SIZE, 0xFF2B2B2B);

		final int baseX = Math.floorDiv(px, step) * step - (CELLS / 2) * step;
		final int baseZ = Math.floorDiv(pz, step) * step - (CELLS / 2) * step;

		for (int r = 0; r < CELLS; r++) {
			int wz = baseZ + r * step + step / 2;
			int runStart = 0;
			int runColor = store.colorAt(baseX + step / 2, wz);
			for (int c = 1; c < CELLS; c++) {
				int color = store.colorAt(baseX + c * step + step / 2, wz);
				if (color != runColor) {
					if (runColor != 0) {
						graphics.fill(x0 + runStart * CELL_PX, y0 + r * CELL_PX, x0 + c * CELL_PX, y0 + (r + 1) * CELL_PX, runColor);
					}
					runStart = c;
					runColor = color;
				}
			}
			if (runColor != 0) {
				graphics.fill(x0 + runStart * CELL_PX, y0 + r * CELL_PX, x0 + CELLS * CELL_PX, y0 + (r + 1) * CELL_PX, runColor);
			}
		}

		// waypoints (pinned to the edge when they are off the map)
		for (Waypoint wp : WorldState.waypoints(dim)) {
			int sx = x0 + (int) ((wp.x() - baseX + 0.5) * CELL_PX / step);
			int sy = y0 + (int) ((wp.z() - baseZ + 0.5) * CELL_PX / step);
			sx = Mth.clamp(sx, x0 + 2, x0 + SIZE - 3);
			sy = Mth.clamp(sy, y0 + 2, y0 + SIZE - 3);
			graphics.fill(sx - 2, sy - 2, sx + 3, sy + 3, 0xFF000000);
			graphics.fill(sx - 1, sy - 1, sx + 2, sy + 2, wp.color());
		}

		// player marker with a small heading dot
		int mx = x0 + (int) ((px - baseX + 0.5) * CELL_PX / step);
		int my = y0 + (int) ((pz - baseZ + 0.5) * CELL_PX / step);
		graphics.fill(mx - 2, my - 2, mx + 3, my + 3, 0xFF000000);
		graphics.fill(mx - 1, my - 1, mx + 2, my + 2, 0xFFFF3030);
		double yaw = Math.toRadians(player.getYRot());
		int hx = mx + (int) Math.round(-Math.sin(yaw) * 6);
		int hy = my + (int) Math.round(Math.cos(yaw) * 6);
		graphics.fill(hx, hy, hx + 2, hy + 2, 0xFFFFFFFF);

		graphics.text(mc.font, "N", x0 + SIZE / 2 - 2, y0 + 2, 0xFFFFFFFF, true);
		graphics.text(mc.font, px + ", " + py + ", " + pz, x0, y0 + SIZE + 4, 0xFFFFFFFF, true);

		if (toast != null) {
			if (System.currentTimeMillis() < toastUntil) {
				graphics.text(mc.font, toast, x0, y0 + SIZE + 16, 0xFFFFE066, true);
			} else {
				toast = null;
			}
		}
	}
}
