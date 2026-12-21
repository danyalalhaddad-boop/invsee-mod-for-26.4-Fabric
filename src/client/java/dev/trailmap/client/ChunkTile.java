package dev.trailmap.client;

/** One explored chunk: 16x16 opaque ARGB colours, index = (z << 4) | x. Zero means "unknown". */
final class ChunkTile {
	final int[] argb = new int[256];
	/** Client tick at which this tile was last scanned from the live world. */
	int scannedAt;
}
