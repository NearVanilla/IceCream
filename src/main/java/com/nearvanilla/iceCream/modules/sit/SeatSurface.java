package com.nearvanilla.iceCream.modules.sit;

import java.util.Optional;
import org.bukkit.Location;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.data.Bisected;
import org.bukkit.block.data.BlockData;
import org.bukkit.block.data.type.Slab;
import org.bukkit.block.data.type.Stairs;
import org.bukkit.util.BoundingBox;
import org.jspecify.annotations.Nullable;

/**
 * Where a seat goes: the block a player sits on and the height of the top of it.
 *
 * <p>Blocks without collision, such as a single snow layer or tall grass, are sat through, so the
 * seat goes on the block below them. Carpets and higher snow layers have collision, so the seat
 * goes on top of them.
 *
 * @param block the block that holds the seat up. If it changes, the seat is removed.
 * @param y the world height of the seat surface
 * @param yaw the direction the sitter faces, or {@code null} to keep the player's own direction
 * @author 105hua
 * @version 1.0
 * @since 2026-12-01
 */
public record SeatSurface(Block block, double y, @Nullable Float yaw) {
  /** How much room above the surface sitting needs, up to the sitter's eyes. */
  public static final double SIT_HEADROOM = 1.0;

  /** How much room above the surface lying down needs, up to the body and the camera. */
  public static final double LAY_HEADROOM = 0.5;

  private static final double EPSILON = 1.0E-4;
  private static final double HALF_WIDTH = 0.3;

  /** Reads how tall a block's collision shape is. */
  @FunctionalInterface
  public interface BlockShapes {
    /** Returned by {@link #collisionTop} for a block with no collision. */
    double NO_COLLISION = -1;

    /**
     * Gets the height of the top of a block's collision shape, relative to the bottom of the block.
     *
     * @param block the block
     * @return the height, usually 0 to 1, or {@link #NO_COLLISION}
     */
    double collisionTop(Block block);

    /** Reads the shape from the server. */
    BlockShapes SERVER =
        block -> {
          double top = NO_COLLISION;
          for (BoundingBox box : block.getCollisionShape().getBoundingBoxes()) {
            top = Math.max(top, box.getMaxY());
          }
          return top;
        };
  }

  /**
   * Finds the seat for a clicked block. Bottom-half stairs are sat on at their step. A block with
   * no collision is sat through onto the block below it.
   *
   * @param clicked the clicked block
   * @param shapes reads block collision shapes
   * @return the seat, or empty if neither the block nor the one below it has collision
   */
  public static Optional<SeatSurface> forClicked(Block clicked, BlockShapes shapes) {
    BlockData data = clicked.getBlockData();
    if (data instanceof Stairs stairs && stairs.getHalf() == Bisected.Half.BOTTOM) {
      return Optional.of(
          new SeatSurface(clicked, clicked.getY() + 0.5, yawFacing(stairs.getFacing())));
    }
    double top = shapes.collisionTop(clicked);
    if (top != BlockShapes.NO_COLLISION) {
      return Optional.of(new SeatSurface(clicked, clicked.getY() + top, null));
    }
    Block below = clicked.getRelative(BlockFace.DOWN);
    double belowTop = shapes.collisionTop(below);
    if (belowTop == BlockShapes.NO_COLLISION) return Optional.empty();
    return Optional.of(new SeatSurface(below, below.getY() + belowTop, null));
  }

  /**
   * Finds the seat under a player standing at a location, at the height of their feet. The block
   * holding the seat up is the one under the middle of the player, or under one of the corners of
   * their feet when they stand over an edge.
   *
   * @param feet where the player stands
   * @param shapes reads block collision shapes
   * @return the seat, or empty if there is no block with collision under the player's feet
   */
  public static Optional<SeatSurface> forFeet(Location feet, BlockShapes shapes) {
    double[][] offsets = {
      {0, 0},
      {-HALF_WIDTH, -HALF_WIDTH},
      {-HALF_WIDTH, HALF_WIDTH},
      {HALF_WIDTH, -HALF_WIDTH},
      {HALF_WIDTH, HALF_WIDTH}
    };
    for (double[] offset : offsets) {
      Block block =
          feet.getWorld()
              .getBlockAt(
                  (int) Math.floor(feet.getX() + offset[0]),
                  (int) Math.floor(feet.getY() - EPSILON),
                  (int) Math.floor(feet.getZ() + offset[1]));
      if (shapes.collisionTop(block) != BlockShapes.NO_COLLISION) {
        return Optional.of(new SeatSurface(block, feet.getY(), null));
      }
    }
    return Optional.empty();
  }

  /**
   * Checks whether a block is a sittable block by clicking: stairs and slabs only count when they
   * are the bottom half.
   *
   * @param block the block
   * @param config the module settings
   * @return true if clicking the block sits the player down
   */
  public static boolean isClickSittable(Block block, SitConfig config) {
    if (!config.sittableBlocks().contains(block.getType())) return false;
    BlockData data = block.getBlockData();
    if (data instanceof Stairs stairs) return stairs.getHalf() == Bisected.Half.BOTTOM;
    if (data instanceof Slab slab) return slab.getType() == Slab.Type.BOTTOM;
    return true;
  }

  /**
   * Checks that the blocks above the surface leave enough room, so the player's head or body does
   * not end up inside a block. The block holding the seat up is not checked.
   *
   * @param headroom how far above the surface must be free of collision
   * @param shapes reads block collision shapes
   * @return true if there is room
   */
  public boolean hasRoom(double headroom, BlockShapes shapes) {
    int from = (int) Math.floor(y + EPSILON);
    int to = (int) Math.floor(y + headroom - EPSILON);
    for (int blockY = from; blockY <= to; blockY++) {
      if (blockY == block.getY()) continue;
      Block above = block.getWorld().getBlockAt(block.getX(), blockY, block.getZ());
      if (shapes.collisionTop(above) != BlockShapes.NO_COLLISION) return false;
    }
    return true;
  }

  /**
   * Gets where the seat entity goes: the middle of the block, at the surface plus an offset.
   *
   * @param offset how far above the surface the seat entity goes
   * @return the location, with the yaw set when the seat has a direction
   */
  public Location seatLocation(double offset) {
    Location location =
        new Location(block.getWorld(), block.getX() + 0.5, y + offset, block.getZ() + 0.5);
    if (yaw != null) location.setYaw(yaw);
    return location;
  }

  /**
   * Gets the yaw of a player facing a direction.
   *
   * @param stairFacing which way the stairs face
   * @return the yaw of a player sitting on the stairs, facing away from their back
   */
  static float yawFacing(BlockFace stairFacing) {
    return switch (stairFacing.getOppositeFace()) {
      case NORTH -> 180f;
      case EAST -> -90f;
      case WEST -> 90f;
      default -> 0f;
    };
  }
}
