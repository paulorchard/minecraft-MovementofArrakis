package com.paulorchard.islandcraft.movementofarrakis.core;

/** An axis-aligned box in world coordinates. */
public record Box(double minX, double minY, double minZ, double maxX, double maxY, double maxZ) {
    /** True when the interiors overlap; touching faces do not count. */
    public boolean intersects(Box o) {
        return minX < o.maxX && maxX > o.minX && minY < o.maxY && maxY > o.minY && minZ < o.maxZ && maxZ > o.minZ;
    }
}
