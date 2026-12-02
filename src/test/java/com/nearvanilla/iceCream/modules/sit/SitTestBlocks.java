package com.nearvanilla.iceCream.modules.sit;

import com.nearvanilla.iceCream.modules.sit.SeatSurface.BlockShapes;
import java.util.HashMap;
import java.util.Map;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.data.Bisected;
import org.bukkit.block.data.type.Slab;
import org.bukkit.block.data.type.Stairs;

/**
 * Places blocks for sit tests in one world, and reads their collision like the server does.
 * MockBukkit has no snow layer block data, so snow layers are remembered here.
 */
public final class SitTestBlocks {
  private static final Map<Material, Double> TOPS =
      Map.of(
          Material.STONE, 1.0,
          Material.WHITE_CARPET, 0.0625,
          Material.OAK_STAIRS, 1.0,
          Material.OAK_FENCE, 1.5);

  private final World world;
  private final Map<Location, Integer> snowLayers = new HashMap<>();

  /** Collision tops like the server's, for the blocks these tests place. */
  public final BlockShapes shapes = this::collisionTop;

  public SitTestBlocks(World world) {
    this.world = world;
  }

  private double collisionTop(Block block) {
    if (block.getType() == Material.SNOW) {
      int layers = snowLayers.getOrDefault(block.getLocation(), 1);
      return layers == 1 ? BlockShapes.NO_COLLISION : (layers - 1) / 8.0;
    }
    if (block.getBlockData() instanceof Slab slab) {
      return slab.getType() == Slab.Type.BOTTOM ? 0.5 : 1.0;
    }
    return TOPS.getOrDefault(block.getType(), BlockShapes.NO_COLLISION);
  }

  public Block place(int x, int y, int z, Material material) {
    Block block = world.getBlockAt(x, y, z);
    block.setType(material);
    return block;
  }

  public Block snow(int x, int y, int z, int layers) {
    Block block = place(x, y, z, Material.SNOW);
    snowLayers.put(block.getLocation(), layers);
    return block;
  }

  public Block stairs(int x, int y, int z, Bisected.Half half, BlockFace facing) {
    Block block = place(x, y, z, Material.OAK_STAIRS);
    Stairs data = (Stairs) block.getBlockData();
    data.setHalf(half);
    data.setFacing(facing);
    block.setBlockData(data);
    return block;
  }

  public Block slab(int x, int y, int z, Slab.Type type) {
    Block block = place(x, y, z, Material.OAK_SLAB);
    Slab data = (Slab) block.getBlockData();
    data.setType(type);
    block.setBlockData(data);
    return block;
  }
}
