package com.nearvanilla.iceCream.modules.growthFreeze;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.data.Ageable;
import org.bukkit.block.data.Bisected;
import org.bukkit.block.data.BlockData;
import org.bukkit.block.data.type.MangrovePropagule;
import org.bukkit.block.data.type.PitcherCrop;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.world.WorldMock;

public class FreezableBlocksTest {
  private WorldMock world;

  @BeforeEach
  void setUp() {
    MockBukkit.mock();
    world = new WorldMock(Material.DIRT, -64, 320, 4);
  }

  @AfterEach
  void tearDown() {
    MockBukkit.unmock();
  }

  private Block place(int x, int y, int z, Material type) {
    Block block = world.getBlockAt(x, y, z);
    block.setType(type);
    return block;
  }

  @Test
  void cropsEggsSaplingsAndBambooAreFreezable() {
    for (Material type :
        new Material[] {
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
          Material.OAK_SAPLING,
          Material.CHERRY_SAPLING,
          Material.MANGROVE_PROPAGULE,
          Material.BAMBOO_SAPLING,
          Material.BAMBOO
        }) {
      assertTrue(FreezableBlocks.isFreezable(place(0, 10, 0, type)), type + " should be freezable");
    }
  }

  @Test
  void blocksThatNeverGrowAreNotFreezable() {
    assertFalse(FreezableBlocks.isFreezable(place(0, 10, 0, Material.STONE)));
    assertFalse(FreezableBlocks.isFreezable(place(0, 10, 0, Material.ATTACHED_MELON_STEM)));
    assertFalse(FreezableBlocks.isFreezable(place(0, 10, 0, Material.DANDELION)));
  }

  @Test
  void hangingPropaguleIsNotFreezable() {
    Block block = place(0, 10, 0, Material.MANGROVE_PROPAGULE);
    MangrovePropagule data = (MangrovePropagule) block.getBlockData();
    data.setHanging(true);
    block.setBlockData(data);

    assertFalse(FreezableBlocks.isFreezable(block));
  }

  /**
   * Stands in for the top half of a still growing pitcher crop, since MockBukkit has no pitcher
   * crop block data.
   */
  public static Block pitcherTop(Block bottom) {
    PitcherCrop data = mock(PitcherCrop.class);
    when(data.getHalf()).thenReturn(Bisected.Half.TOP);
    when(data.getAge()).thenReturn(2);
    when(data.getMaximumAge()).thenReturn(4);
    Block top = mock(Block.class);
    when(top.getType()).thenReturn(Material.PITCHER_CROP);
    when(top.getBlockData()).thenReturn(data);
    when(top.getRelative(BlockFace.DOWN)).thenReturn(bottom);
    when(top.getWorld()).thenReturn(bottom.getWorld());
    // MockBukkit hands out a block's own location, so build a new one rather than offset it.
    when(top.getLocation())
        .thenAnswer(
            invocation ->
                new Location(bottom.getWorld(), bottom.getX(), bottom.getY() + 1, bottom.getZ()));
    return top;
  }

  @Test
  void pitcherCropTopHalfAnchorsToBottomHalf() {
    Block bottom = place(0, 10, 0, Material.PITCHER_CROP);
    Block top = pitcherTop(bottom);

    assertEquals(bottom, FreezableBlocks.anchor(top));
    assertEquals(bottom, FreezableBlocks.anchor(bottom));
  }

  @Test
  void bambooAnchorsToTheBaseOfItsStalk() {
    Block base = place(0, 10, 0, Material.BAMBOO_SAPLING);
    place(0, 11, 0, Material.BAMBOO);
    Block top = place(0, 12, 0, Material.BAMBOO);

    assertEquals(base, FreezableBlocks.anchor(top));
    assertEquals(base, FreezableBlocks.anchor(base));
  }

  private Block aged(Block block, int age) {
    Ageable data = (Ageable) block.getBlockData();
    data.setAge(age);
    block.setBlockData(data);
    return block;
  }

  @Test
  void growingPlantsSaplingsAndBambooTakeBoneMeal() {
    for (Material type :
        new Material[] {
          Material.WHEAT,
          Material.SWEET_BERRY_BUSH,
          Material.MELON_STEM,
          Material.COCOA,
          Material.OAK_SAPLING,
          Material.BAMBOO_SAPLING,
          Material.BAMBOO
        }) {
      assertTrue(
          FreezableBlocks.takesBoneMeal(place(0, 10, 0, type)), type + " should take bone meal");
    }
    assertTrue(FreezableBlocks.takesBoneMeal(pitcherTop(place(0, 10, 0, Material.PITCHER_CROP))));
  }

  @Test
  void fullyGrownPlantsDoNotTakeBoneMeal() {
    assertFalse(FreezableBlocks.takesBoneMeal(aged(place(0, 10, 0, Material.WHEAT), 7)));
    assertFalse(FreezableBlocks.takesBoneMeal(aged(place(0, 10, 0, Material.MELON_STEM), 7)));
    assertFalse(FreezableBlocks.takesBoneMeal(aged(place(0, 10, 0, Material.COCOA), 2)));
  }

  @Test
  void torchflowerCropTakesBoneMealAtItsLastStage() {
    // Its last stage still grows, into a torchflower, so vanilla accepts bone meal there.
    Block crop = place(0, 10, 0, Material.TORCHFLOWER_CROP);
    Ageable data = (Ageable) crop.getBlockData();

    assertTrue(FreezableBlocks.takesBoneMeal(aged(crop, data.getMaximumAge())));
  }

  @Test
  void netherWartAndEggsNeverTakeBoneMeal() {
    assertFalse(FreezableBlocks.takesBoneMeal(place(0, 10, 0, Material.NETHER_WART)));
    assertFalse(FreezableBlocks.takesBoneMeal(place(0, 10, 0, Material.FROGSPAWN)));
    assertFalse(FreezableBlocks.takesBoneMeal(place(0, 10, 0, Material.SNIFFER_EGG)));
  }

  private void square(int x, int z, Material type) {
    place(x, 10, z, type);
    place(x + 1, 10, z, type);
    place(x, 10, z + 1, type);
    place(x + 1, 10, z + 1, type);
  }

  @Test
  void saplingInATwoByTwoFindsItsTreeSquareFromAnyCorner() {
    square(0, 0, Material.SPRUCE_SAPLING);

    assertEquals(4, FreezableBlocks.treeSquare(world.getBlockAt(0, 10, 0)).size());
    assertEquals(4, FreezableBlocks.treeSquare(world.getBlockAt(1, 10, 1)).size());
    assertTrue(
        FreezableBlocks.treeSquare(world.getBlockAt(1, 10, 1))
            .contains(world.getBlockAt(0, 10, 0)));
  }

  @Test
  void saplingOutsideATwoByTwoHasNoTreeSquare() {
    place(0, 10, 0, Material.SPRUCE_SAPLING);
    place(1, 10, 0, Material.SPRUCE_SAPLING);
    place(0, 10, 1, Material.SPRUCE_SAPLING);

    assertTrue(FreezableBlocks.treeSquare(world.getBlockAt(0, 10, 0)).isEmpty());
  }

  @Test
  void saplingsWithoutALargeTreeHaveNoTreeSquare() {
    square(0, 0, Material.OAK_SAPLING);

    assertTrue(FreezableBlocks.treeSquare(world.getBlockAt(0, 10, 0)).isEmpty());
  }

  private BlockData agedData(Material type, int age) {
    Ageable data = (Ageable) type.createBlockData();
    data.setAge(age);
    return data;
  }

  @Test
  void aLaterStageOfTheSamePlantIsGrowth() {
    Block wheat = aged(place(0, 10, 0, Material.WHEAT), 2);

    assertTrue(FreezableBlocks.isGrowth(wheat, agedData(Material.WHEAT, 3)));
  }

  @Test
  void aTorchflowerCropOpeningIntoATorchflowerIsGrowth() {
    Block crop = aged(place(0, 10, 0, Material.TORCHFLOWER_CROP), 1);

    assertTrue(FreezableBlocks.isGrowth(crop, Material.TORCHFLOWER.createBlockData()));
  }

  @Test
  void anEarlierStageOrADifferentBlockIsNotGrowth() {
    Block bush = aged(place(0, 10, 0, Material.SWEET_BERRY_BUSH), 3);
    Block wheat = place(1, 10, 0, Material.WHEAT);

    assertFalse(FreezableBlocks.isGrowth(bush, agedData(Material.SWEET_BERRY_BUSH, 1)));
    assertFalse(FreezableBlocks.isGrowth(wheat, Material.AIR.createBlockData()));
    assertFalse(FreezableBlocks.isGrowth(wheat, agedData(Material.CARROTS, 1)));
  }

  @Test
  void otherBlocksAnchorToThemselves() {
    Block wheat = place(0, 10, 0, Material.WHEAT);

    assertEquals(wheat, FreezableBlocks.anchor(wheat));
  }
}
