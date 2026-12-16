package com.nearvanilla.iceCream.modules.villagerOptimisation;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

import java.util.Map;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.data.type.Door;
import org.bukkit.entity.Villager;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.world.WorldMock;

class ConfinementTest {
  private static final int X = 0;
  private static final int Y = 10;
  private static final int Z = 0;

  /**
   * Collision heights in the middle of each block, as the server reports them. Doors are left out
   * because their collision is a plate along one edge, so nothing stops a villager in the middle.
   */
  private static final Map<Material, Double> HEIGHTS =
      Map.of(
          Material.STONE, 1.0,
          Material.GLASS, 1.0,
          Material.GLASS_PANE, 1.0,
          Material.OAK_SLAB, 0.5,
          Material.WHITE_CARPET, 0.0625,
          Material.OAK_FENCE, 1.5,
          Material.COBBLESTONE_WALL, 1.5);

  private final Confinement confinement =
      new Confinement(block -> HEIGHTS.getOrDefault(block.getType(), 0.0));
  private WorldMock world;

  @BeforeEach
  void setUp() {
    MockBukkit.mock();
    world = new WorldMock(Material.AIR, -64, 320, 0);
    world.getBlockAt(X, Y - 1, Z).setType(Material.STONE);
  }

  @AfterEach
  void tearDown() {
    MockBukkit.unmock();
  }

  /** Builds glass walls two high on every side of the cell, and a roof above them. */
  private void buildCell() {
    for (BlockFace side : new BlockFace[] {BlockFace.NORTH, BlockFace.EAST, BlockFace.SOUTH}) {
      setSide(side, 0, Material.GLASS);
      setSide(side, 1, Material.GLASS);
    }
    setSide(BlockFace.WEST, 0, Material.GLASS);
    setSide(BlockFace.WEST, 1, Material.GLASS);
    world.getBlockAt(X, Y + 2, Z).setType(Material.STONE);
  }

  private void setSide(BlockFace side, int up, Material type) {
    world.getBlockAt(X + side.getModX(), Y + up, Z + side.getModZ()).setType(type);
  }

  private boolean confined() {
    return confinement.isConfined(new Location(world, X + 0.5, Y, Z + 0.5));
  }

  @Test
  void cellWithWallsAndRoofIsConfined() {
    buildCell();

    assertTrue(confined());
  }

  @Test
  void openSideIsNotConfined() {
    buildCell();
    setSide(BlockFace.WEST, 0, Material.AIR);
    setSide(BlockFace.WEST, 1, Material.AIR);

    assertFalse(confined());
  }

  @Test
  void openSideWithLowCeilingIsConfined() {
    // The villager's head would be in the wall above.
    buildCell();
    setSide(BlockFace.WEST, 0, Material.AIR);

    assertTrue(confined());
  }

  @Test
  void slabSideIsAStep() {
    buildCell();
    setSide(BlockFace.WEST, 0, Material.OAK_SLAB);
    setSide(BlockFace.WEST, 1, Material.AIR);

    assertFalse(confined());
  }

  @Test
  void slabSideUnderACeilingIsConfined() {
    buildCell();
    setSide(BlockFace.WEST, 0, Material.OAK_SLAB);
    setSide(BlockFace.WEST, 1, Material.AIR);
    setSide(BlockFace.WEST, 2, Material.STONE);

    assertTrue(confined());
  }

  @Test
  void carpetSideIsAStep() {
    buildCell();
    setSide(BlockFace.WEST, 0, Material.WHITE_CARPET);
    setSide(BlockFace.WEST, 1, Material.AIR);

    assertFalse(confined());
  }

  @Test
  void fullBlockSideCanBeJumpedOntoWithoutARoof() {
    buildCell();
    world.getBlockAt(X, Y + 2, Z).setType(Material.AIR);
    setSide(BlockFace.WEST, 1, Material.AIR);

    assertFalse(confined());
  }

  @Test
  void fullBlockSideUnderTheCellRoofIsConfined() {
    // Trading hall cells usually have a roof two blocks up, so the villager cannot jump.
    buildCell();
    setSide(BlockFace.WEST, 1, Material.AIR);

    assertTrue(confined());
  }

  @Test
  void fullBlockSideWithBlockAboveItIsConfined() {
    buildCell();
    world.getBlockAt(X, Y + 2, Z).setType(Material.AIR);
    setSide(BlockFace.WEST, 1, Material.AIR);
    setSide(BlockFace.WEST, 2, Material.STONE);

    assertTrue(confined());
  }

  @Test
  void fencesAndWallsCannotBeJumped() {
    buildCell();
    world.getBlockAt(X, Y + 2, Z).setType(Material.AIR);
    setSide(BlockFace.WEST, 0, Material.OAK_FENCE);
    setSide(BlockFace.WEST, 1, Material.AIR);
    assertTrue(confined());

    setSide(BlockFace.WEST, 0, Material.COBBLESTONE_WALL);
    assertTrue(confined());
  }

  @Test
  void glassPaneWallsConfine() {
    for (BlockFace side :
        new BlockFace[] {BlockFace.NORTH, BlockFace.EAST, BlockFace.SOUTH, BlockFace.WEST}) {
      setSide(side, 0, Material.GLASS_PANE);
      setSide(side, 1, Material.GLASS_PANE);
    }
    world.getBlockAt(X, Y + 2, Z).setType(Material.STONE);

    assertTrue(confined());
  }

  @Test
  void woodenDoorsLetVillagersOut() {
    buildCell();
    setSide(BlockFace.WEST, 0, Material.OAK_DOOR);
    setSide(BlockFace.WEST, 1, Material.OAK_DOOR);

    assertFalse(confined());
  }

  @Test
  void copperDoorsLetVillagersOut() {
    buildCell();
    setSide(BlockFace.WEST, 0, Material.COPPER_DOOR);
    setSide(BlockFace.WEST, 1, Material.COPPER_DOOR);

    assertFalse(confined());
  }

  @Test
  void closedIronDoorsConfine() {
    buildCell();
    setSide(BlockFace.WEST, 0, Material.IRON_DOOR);
    setSide(BlockFace.WEST, 1, Material.IRON_DOOR);

    assertTrue(confined());
  }

  @Test
  void openIronDoorsLetVillagersOut() {
    buildCell();
    for (int up = 0; up <= 1; up++) {
      setSide(BlockFace.WEST, up, Material.IRON_DOOR);
      Block door = world.getBlockAt(X - 1, Y + up, Z);
      Door data = (Door) door.getBlockData();
      data.setOpen(true);
      door.setBlockData(data);
    }

    assertFalse(confined());
  }

  @Test
  void standingOnASlabMakesAFullBlockSideAStep() {
    world.getBlockAt(X, Y, Z).setType(Material.OAK_SLAB);
    buildCell();
    world.getBlockAt(X, Y + 2, Z).setType(Material.AIR);
    setSide(BlockFace.WEST, 1, Material.AIR);
    setSide(BlockFace.WEST, 2, Material.AIR);

    assertFalse(confinement.isConfined(new Location(world, X + 0.5, Y + 0.5, Z + 0.5)));
  }

  @Test
  void canOnlyCheckWhileTheNeighbouringChunksAreLoaded() {
    Villager villager = TestVillagers.villager();
    when(villager.getLocation()).thenReturn(new Location(world, X + 0.5, Y, Z + 0.5));
    world.loadChunk(-1, 0);
    world.loadChunk(0, -1);
    world.loadChunk(0, 0);

    assertTrue(confinement.canCheck(villager));
    world.unloadChunk(-1, 0);
    assertFalse(confinement.canCheck(villager));
    when(villager.isInsideVehicle()).thenReturn(true);
    assertTrue(confinement.canCheck(villager));
  }

  @Test
  void villagersInVehiclesAreConfined() {
    Villager villager = TestVillagers.villager();
    when(villager.isInsideVehicle()).thenReturn(true);

    assertTrue(confinement.isConfined(villager));
  }

  @Test
  void villagersUseTheirLocation() {
    Villager villager = TestVillagers.villager();
    when(villager.getLocation()).thenReturn(new Location(world, X + 0.5, Y, Z + 0.5));

    assertFalse(confinement.isConfined(villager));
    buildCell();
    assertTrue(confinement.isConfined(villager));
  }
}
