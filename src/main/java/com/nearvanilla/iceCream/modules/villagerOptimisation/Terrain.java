package com.nearvanilla.iceCream.modules.villagerOptimisation;

import org.bukkit.block.Block;
import org.bukkit.util.BoundingBox;

/**
 * Reads how blocks stop a villager, for {@link Confinement}.
 *
 * @author 105hua
 * @version 1.0
 * @since 2026-12-16
 */
@FunctionalInterface
public interface Terrain {
  /**
   * Gets how high a block stops a villager standing in the middle of it.
   *
   * @param block the block
   * @return the top of the block's collision in the middle of the block, from 0 (nothing stops a
   *     villager) to 1.5 (fences and walls)
   */
  double obstacleHeight(Block block);

  /**
   * Reads collision shapes from the server. Only the parts of a shape under the middle 0.6 by 0.6
   * of the block count, the width of a villager, so thin shapes along an edge (open doors and open
   * trapdoors) do not stop it, while a glass pane's post or a fence post does.
   *
   * @return the terrain of the server's blocks
   */
  static Terrain collisionShapes() {
    return block -> {
      double height = 0;
      for (BoundingBox box : block.getCollisionShape().getBoundingBoxes()) {
        if (box.getMaxX() > 0.2
            && box.getMinX() < 0.8
            && box.getMaxZ() > 0.2
            && box.getMinZ() < 0.8) {
          height = Math.max(height, box.getMaxY());
        }
      }
      return height;
    };
  }
}
