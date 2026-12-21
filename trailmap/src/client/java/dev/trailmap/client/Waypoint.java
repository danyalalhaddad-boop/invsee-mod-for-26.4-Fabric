package dev.trailmap.client;

/** A named point on the map. {@code color} is opaque ARGB. */
record Waypoint(String name, int x, int y, int z, String dim, int color) {
}
