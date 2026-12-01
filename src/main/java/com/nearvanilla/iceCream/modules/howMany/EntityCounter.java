package com.nearvanilla.iceCream.modules.howMany;

import org.bukkit.Location;
import org.bukkit.entity.EntityType;

/**
 * Counts the entities of a type around a location, like vanilla's {@code @e[type=<type>,
 * distance=..<distance>]}.
 *
 * @author 105hua
 * @version 1.0
 * @since 2026-12-01
 */
public final class EntityCounter {
  private EntityCounter() {}

  /**
   * Counts the loaded entities of a type in the location's world whose position is within the
   * distance of the location. Like vanilla's {@code distance=}, the distance is measured in a
   * straight line between the positions, and an entity exactly at the distance counts.
   *
   * @param center where to count from
   * @param type the type of entity to count
   * @param distance the distance in blocks, at least 0
   * @return the number of entities found
   */
  public static int count(Location center, EntityType type, double distance) {
    double distanceSquared = distance * distance;
    // The search box only finds entities whose bounding box overlaps it, and not ones that just
    // touch its edge, so it is a block bigger than the distance. That keeps entities exactly at the
    // distance (or at the center, for a distance of 0). The distance check then drops the extras.
    double searchRadius = distance + 1;
    return center
        .getWorld()
        .getNearbyEntities(
            center,
            searchRadius,
            searchRadius,
            searchRadius,
            entity ->
                entity.getType() == type
                    && entity.getLocation().distanceSquared(center) <= distanceSquared)
        .size();
  }
}
