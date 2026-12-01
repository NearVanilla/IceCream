package com.nearvanilla.iceCream.modules.sit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Set;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.data.Bisected;
import org.bukkit.block.data.type.Slab;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;

class SeatSurfaceTest {
  private static final double DELTA = 1.0E-9;

  private ServerMock server;
  private World world;
  private SitTestBlocks blocks;

  @BeforeEach
  void setUp() {
    server = MockBukkit.mock();
    world = server.addSimpleWorld("world");
    blocks = new SitTestBlocks(world);
  }

  @AfterEach
  void tearDown() {
    MockBukkit.unmock();
  }

  private Block place(int y, Material material) {
    return blocks.place(0, y, 0, material);
  }

  private Block snow(int y, int layers) {
    return blocks.snow(0, y, 0, layers);
  }

  private Block stairs(int y, Bisected.Half half, BlockFace facing) {
    return blocks.stairs(0, y, 0, half, facing);
  }

  private Block slab(int y, Slab.Type type) {
    return blocks.slab(0, y, 0, type);
  }

  @Test
  void carpetIsSatOnTop() {
    place(99, Material.STONE);
    Block carpet = place(100, Material.WHITE_CARPET);

    SeatSurface seat = SeatSurface.forClicked(carpet, blocks.shapes).orElseThrow();

    assertEquals(carpet, seat.block());
    assertEquals(100.0625, seat.y(), DELTA);
  }

  @Test
  void singleSnowLayerIsSatThroughOntoTheBlockBelow() {
    Block ground = place(99, Material.STONE);
    Block snow = snow(100, 1);

    SeatSurface seat = SeatSurface.forClicked(snow, blocks.shapes).orElseThrow();

    assertEquals(ground, seat.block());
    assertEquals(100.0, seat.y(), DELTA);
  }

  @Test
  void twoSnowLayersAreSatOnTop() {
    place(99, Material.STONE);
    Block snow = snow(100, 2);

    SeatSurface seat = SeatSurface.forClicked(snow, blocks.shapes).orElseThrow();

    assertEquals(snow, seat.block());
    assertEquals(100.125, seat.y(), DELTA);
  }

  @Test
  void noCollisionOverAirHasNoSeat() {
    Block snow = snow(100, 1);

    assertTrue(SeatSurface.forClicked(snow, blocks.shapes).isEmpty());
  }

  @Test
  void bottomSlabIsSatAtHalfHeight() {
    Block slab = slab(100, Slab.Type.BOTTOM);

    SeatSurface seat = SeatSurface.forClicked(slab, blocks.shapes).orElseThrow();

    assertEquals(100.5, seat.y(), DELTA);
    assertNull(seat.yaw());
  }

  @Test
  void bottomStairsAreSatOnTheStepFacingAwayFromTheBack() {
    Block stairs = stairs(100, Bisected.Half.BOTTOM, BlockFace.NORTH);

    SeatSurface seat = SeatSurface.forClicked(stairs, blocks.shapes).orElseThrow();

    assertEquals(100.5, seat.y(), DELTA);
    assertEquals(0f, seat.yaw());
    assertEquals(0f, seat.seatLocation(0).getYaw());
  }

  @Test
  void stairYawFacesAwayFromTheBack() {
    assertEquals(0f, SeatSurface.yawFacing(BlockFace.NORTH));
    assertEquals(180f, SeatSurface.yawFacing(BlockFace.SOUTH));
    assertEquals(90f, SeatSurface.yawFacing(BlockFace.EAST));
    assertEquals(-90f, SeatSurface.yawFacing(BlockFace.WEST));
  }

  @Test
  void topStairsAreSatOnTop() {
    Block stairs = stairs(100, Bisected.Half.TOP, BlockFace.NORTH);

    SeatSurface seat = SeatSurface.forClicked(stairs, blocks.shapes).orElseThrow();

    assertEquals(101.0, seat.y(), DELTA);
  }

  @Test
  void onlyBottomHalvesAreClickSittable() {
    SitConfig config =
        new SitConfig(true, Set.of(Material.OAK_STAIRS, Material.OAK_SLAB, Material.SNOW));

    assertTrue(
        SeatSurface.isClickSittable(stairs(100, Bisected.Half.BOTTOM, BlockFace.EAST), config));
    assertFalse(
        SeatSurface.isClickSittable(stairs(101, Bisected.Half.TOP, BlockFace.EAST), config));
    assertTrue(SeatSurface.isClickSittable(slab(102, Slab.Type.BOTTOM), config));
    assertFalse(SeatSurface.isClickSittable(slab(103, Slab.Type.TOP), config));
    assertFalse(SeatSurface.isClickSittable(slab(104, Slab.Type.DOUBLE), config));
    assertTrue(SeatSurface.isClickSittable(snow(105, 1), config));
    assertFalse(SeatSurface.isClickSittable(place(106, Material.STONE), config));
  }

  @Test
  void feetOnAFullBlockSitOnIt() {
    Block ground = place(99, Material.STONE);

    SeatSurface seat =
        SeatSurface.forFeet(new Location(world, 0.5, 100, 0.5), blocks.shapes).orElseThrow();

    assertEquals(ground, seat.block());
    assertEquals(100.0, seat.y(), DELTA);
  }

  @Test
  void feetOnCarpetSitOnTheCarpet() {
    place(99, Material.STONE);
    Block carpet = place(100, Material.WHITE_CARPET);

    SeatSurface seat =
        SeatSurface.forFeet(new Location(world, 0.5, 100.0625, 0.5), blocks.shapes).orElseThrow();

    assertEquals(carpet, seat.block());
    assertEquals(100.0625, seat.y(), DELTA);
  }

  @Test
  void feetInASingleSnowLayerSitOnTheBlockBelow() {
    Block ground = place(99, Material.STONE);
    snow(100, 1);

    SeatSurface seat =
        SeatSurface.forFeet(new Location(world, 0.5, 100, 0.5), blocks.shapes).orElseThrow();

    assertEquals(ground, seat.block());
  }

  @Test
  void feetOverAnEdgeUseTheBlockUnderACorner() {
    Block ground = blocks.place(1, 99, 0, Material.STONE);

    SeatSurface seat =
        SeatSurface.forFeet(new Location(world, 0.8, 100, 0.5), blocks.shapes).orElseThrow();

    assertEquals(ground, seat.block());
  }

  @Test
  void feetOverAirHaveNoSeat() {
    assertTrue(SeatSurface.forFeet(new Location(world, 0.5, 100, 0.5), blocks.shapes).isEmpty());
  }

  @Test
  void roomIsCheckedAboveTheSurface() {
    Block slab = slab(100, Slab.Type.BOTTOM);
    SeatSurface seat = SeatSurface.forClicked(slab, blocks.shapes).orElseThrow();
    assertTrue(seat.hasRoom(SeatSurface.SIT_HEADROOM, blocks.shapes));

    place(101, Material.STONE);

    assertFalse(seat.hasRoom(SeatSurface.SIT_HEADROOM, blocks.shapes));
  }

  @Test
  void roomOnAFullBlockOnlyNeedsTheBlockAbove() {
    place(99, Material.STONE);
    place(101, Material.STONE);
    SeatSurface seat =
        SeatSurface.forFeet(new Location(world, 0.5, 100, 0.5), blocks.shapes).orElseThrow();

    assertTrue(seat.hasRoom(SeatSurface.SIT_HEADROOM, blocks.shapes));
    place(100, Material.STONE);
    assertFalse(seat.hasRoom(SeatSurface.SIT_HEADROOM, blocks.shapes));
  }

  @Test
  void singleSnowLayerAboveTheSurfaceLeavesRoom() {
    place(99, Material.STONE);
    Block snow = snow(100, 1);
    SeatSurface seat = SeatSurface.forClicked(snow, blocks.shapes).orElseThrow();

    assertTrue(seat.hasRoom(SeatSurface.SIT_HEADROOM, blocks.shapes));
  }

  @Test
  void seatLocationIsTheMiddleOfTheBlock() {
    Block slab = slab(100, Slab.Type.BOTTOM);
    SeatSurface seat = SeatSurface.forClicked(slab, blocks.shapes).orElseThrow();

    Location location = seat.seatLocation(-0.25);

    assertEquals(0.5, location.getX(), DELTA);
    assertEquals(100.25, location.getY(), DELTA);
    assertEquals(0.5, location.getZ(), DELTA);
  }
}
