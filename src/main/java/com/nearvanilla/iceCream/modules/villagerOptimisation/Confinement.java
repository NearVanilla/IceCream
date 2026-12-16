package com.nearvanilla.iceCream.modules.villagerOptimisation;

import java.util.List;
import org.bukkit.Location;
import org.bukkit.Tag;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.data.type.Door;
import org.bukkit.entity.Villager;

/**
 * Checks whether a villager is stuck in a 1x1 space, such as a trading hall cell.
 *
 * <p>A villager is confined if it rides a vehicle, or if no side of the block at its feet lets it
 * out. A side lets it out when the villager can walk into it (the block there is no higher than a
 * step, with room for the villager above), jump onto it (the block there is at most a full block,
 * with room above it and above the villager), or open it (a wooden or copper door). Fences, walls,
 * closed iron doors and anything else over a block high always stop it.
 *
 * @author 105hua
 * @version 1.0
 * @since 2026-12-16
 */
public final class Confinement {
  /** The highest block a villager walks onto without jumping. */
  public static final double STEP_HEIGHT = 0.6;

  /** The highest block a villager can jump onto. */
  public static final double JUMP_HEIGHT = 1.0;

  /** A villager's height. */
  public static final double VILLAGER_HEIGHT = 1.95;

  private static final List<BlockFace> SIDES =
      List.of(BlockFace.NORTH, BlockFace.EAST, BlockFace.SOUTH, BlockFace.WEST);

  private final Terrain terrain;

  /**
   * Creates the check.
   *
   * @param terrain how blocks stop a villager
   */
  public Confinement(Terrain terrain) {
    this.terrain = terrain;
  }

  /**
   * Checks whether the blocks around a villager are loaded, so {@link #isConfined(Villager)} can
   * read them without loading chunks on the main thread. A villager at the edge of a chunk has
   * neighbouring blocks in the next chunk, which may not be loaded.
   *
   * @param villager the villager
   * @return true if the confinement check can run
   */
  public boolean canCheck(Villager villager) {
    if (villager.isInsideVehicle()) return true;
    Location feet = villager.getLocation();
    World world = feet.getWorld();
    int x = feet.getBlockX();
    int z = feet.getBlockZ();
    for (BlockFace side : SIDES) {
      if (!world.isChunkLoaded((x + side.getModX()) >> 4, (z + side.getModZ()) >> 4)) {
        return false;
      }
    }
    return true;
  }

  /**
   * Checks whether a villager cannot leave the space it is in. Call {@link #canCheck(Villager)}
   * first.
   *
   * @param villager the villager
   * @return true if the villager is confined
   */
  public boolean isConfined(Villager villager) {
    return villager.isInsideVehicle() || isConfined(villager.getLocation());
  }

  /**
   * Checks whether a villager standing at a location cannot leave the block it is in.
   *
   * @param feet where the villager stands
   * @return true if no side lets it out
   */
  public boolean isConfined(Location feet) {
    Block cell = feet.getBlock();
    double floor = feet.getY() - cell.getY();
    for (BlockFace side : SIDES) {
      if (canLeave(cell, side, floor)) return false;
    }
    return true;
  }

  private boolean canLeave(Block cell, BlockFace side, double floor) {
    Block next = cell.getRelative(side);
    if (Tag.MOB_INTERACTABLE_DOORS.isTagged(next.getType())) return true;
    // A closed door's collision is a thin plate along one edge, which the terrain leaves out, so
    // doors villagers cannot open (iron doors) are checked here.
    if (next.getBlockData() instanceof Door door && !door.isOpen()) return false;
    double height = terrain.obstacleHeight(next);
    double rise = height - floor;
    Block above = next.getRelative(BlockFace.UP);
    Block twoAbove = above.getRelative(BlockFace.UP);
    // Standing on the block there, the villager's head reaches into the block two above it.
    boolean headroom = isClear(above) && (height + VILLAGER_HEIGHT <= 2 || isClear(twoAbove));
    if (rise <= STEP_HEIGHT) return headroom;
    if (rise <= JUMP_HEIGHT) {
      return headroom && isClear(cell.getRelative(BlockFace.UP, 2));
    }
    return false;
  }

  private boolean isClear(Block block) {
    return terrain.obstacleHeight(block) <= 0;
  }
}
