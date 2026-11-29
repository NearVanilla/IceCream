package com.nearvanilla.iceCream.modules.growthFreeze;

import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import org.bukkit.Material;
import org.bukkit.Tag;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.data.Ageable;
import org.bukkit.block.data.Bisected;
import org.bukkit.block.data.BlockData;
import org.bukkit.block.data.Hangable;

/**
 * FreezableBlocks decides which blocks a golden dandelion can freeze, and which block of a plant
 * holds the frozen marker.
 *
 * <p>Plants that span several blocks are frozen as a whole, so their marker always sits on one
 * anchor block: the bottom half of a pitcher crop, and the lowest block of a bamboo stalk. Every
 * other freezable block is its own anchor.
 *
 * @author 105hua
 * @version 1.0
 * @since 2026-11-19
 * @see FrozenBlockStore
 */
public final class FreezableBlocks {
  private static final Set<Material> GROWING =
      EnumSet.of(
          Material.WHEAT,
          Material.CARROTS,
          Material.POTATOES,
          Material.BEETROOTS,
          Material.TORCHFLOWER_CROP,
          Material.PITCHER_CROP,
          Material.SWEET_BERRY_BUSH,
          Material.MELON_STEM,
          Material.PUMPKIN_STEM,
          Material.COCOA,
          Material.NETHER_WART,
          Material.FROGSPAWN,
          Material.SNIFFER_EGG,
          Material.BAMBOO_SAPLING,
          Material.BAMBOO);
  private static final Set<Material> LARGE_TREE_SAPLINGS =
      EnumSet.of(
          Material.SPRUCE_SAPLING,
          Material.JUNGLE_SAPLING,
          Material.DARK_OAK_SAPLING,
          Material.PALE_OAK_SAPLING);

  private FreezableBlocks() {}

  /**
   * Checks whether a block is one a golden dandelion can freeze.
   *
   * <p>A hanging mangrove propagule is excluded: it ages without any server event to stop, and it
   * cannot grow into a tree until it is planted.
   *
   * @param block the block to test
   * @return true when the block grows or hatches in a way this module can stop
   */
  public static boolean isFreezable(Block block) {
    Material type = block.getType();
    if (GROWING.contains(type)) {
      return true;
    }
    if (!Tag.SAPLINGS.isTagged(type)) {
      return false;
    }
    return !(block.getBlockData() instanceof Hangable hangable && hangable.isHanging());
  }

  /**
   * Checks whether vanilla would spend bone meal on a freezable block if it were not frozen.
   *
   * <p>Nether wart, frogspawn and sniffer eggs never take bone meal, and a plant at its last stage
   * turns it down, so bone meal on those is left to vanilla. A torchflower crop's last stage still
   * grows, into a torchflower, so it always takes bone meal. Saplings and bamboo always count, even
   * though vanilla turns bone meal down when a stalk has no room left to grow.
   *
   * @param block a freezable block
   * @return true when using bone meal on the block would use it up
   */
  public static boolean takesBoneMeal(Block block) {
    Material type = block.getType();
    if (type == Material.NETHER_WART
        || type == Material.FROGSPAWN
        || type == Material.SNIFFER_EGG) {
      return false;
    }
    if (type == Material.TORCHFLOWER_CROP || isBamboo(type)) {
      return true;
    }
    if (block.getBlockData() instanceof Ageable ageable) {
      return ageable.getAge() < ageable.getMaximumAge();
    }
    return true;
  }

  /**
   * Finds the two by two square of saplings that a sapling would grow a large tree from.
   *
   * <p>This follows vanilla's search: the square with the sapling at its north west corner first,
   * then the squares reaching north, west and north west, taking the first one made entirely of the
   * same sapling. Only spruce, jungle, dark oak and pale oak saplings grow large trees.
   *
   * @param sapling the sapling to look around
   * @return the four saplings of the square, or an empty list when there is none
   */
  public static List<Block> treeSquare(Block sapling) {
    Material type = sapling.getType();
    if (!LARGE_TREE_SAPLINGS.contains(type)) {
      return List.of();
    }
    for (int dx = 0; dx >= -1; dx--) {
      for (int dz = 0; dz >= -1; dz--) {
        Block corner = sapling.getRelative(dx, 0, dz);
        List<Block> square =
            List.of(
                corner,
                corner.getRelative(1, 0, 0),
                corner.getRelative(0, 0, 1),
                corner.getRelative(1, 0, 1));
        if (square.stream().allMatch(block -> block.getType() == type)) {
          return square;
        }
      }
    }
    return List.of();
  }

  /**
   * Checks whether changing a block into new data would grow the plant: the same plant at a later
   * stage, or a torchflower crop opening into a torchflower.
   *
   * <p>Other changes, such as a plant losing its berries, being eaten or being replaced, are not
   * growth.
   *
   * @param block the plant as it is now
   * @param into the data it would change into
   * @return true when the change grows the plant
   */
  public static boolean isGrowth(Block block, BlockData into) {
    Material type = block.getType();
    if (type == Material.TORCHFLOWER_CROP && into.getMaterial() == Material.TORCHFLOWER) {
      return true;
    }
    return into.getMaterial() == type
        && block.getBlockData() instanceof Ageable now
        && into instanceof Ageable next
        && next.getAge() > now.getAge();
  }

  /**
   * Checks whether a block is part of a bamboo stalk, including the sapling at its foot.
   *
   * @param type the block type to test
   * @return true for bamboo and bamboo saplings
   */
  public static boolean isBamboo(Material type) {
    return type == Material.BAMBOO || type == Material.BAMBOO_SAPLING;
  }

  /**
   * Finds the block that holds the frozen marker for the plant a block belongs to.
   *
   * @param block a block of the plant
   * @return the plant's anchor, which is the block itself for single-block plants
   */
  public static Block anchor(Block block) {
    Material type = block.getType();
    if (type == Material.PITCHER_CROP
        && block.getBlockData() instanceof Bisected bisected
        && bisected.getHalf() == Bisected.Half.TOP) {
      return block.getRelative(BlockFace.DOWN);
    }
    if (type == Material.BAMBOO) {
      int minHeight = block.getWorld().getMinHeight();
      Block base = block;
      while (base.getY() > minHeight && isBamboo(base.getRelative(BlockFace.DOWN).getType())) {
        base = base.getRelative(BlockFace.DOWN);
      }
      return base;
    }
    return block;
  }
}
