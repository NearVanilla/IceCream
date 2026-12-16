package com.nearvanilla.iceCream.modules.villagerOptimisation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.List;
import org.bukkit.block.Block;
import org.bukkit.util.BoundingBox;
import org.bukkit.util.VoxelShape;
import org.junit.jupiter.api.Test;

class TerrainTest {
  private static double height(BoundingBox... boxes) {
    VoxelShape shape = mock(VoxelShape.class);
    when(shape.getBoundingBoxes()).thenReturn(List.of(boxes));
    Block block = mock(Block.class);
    when(block.getCollisionShape()).thenReturn(shape);
    return Terrain.collisionShapes().obstacleHeight(block);
  }

  @Test
  void emptyShapesDoNotStopVillagers() {
    assertEquals(0, height());
  }

  @Test
  void fullBlocksAndSlabsUseTheirTop() {
    assertEquals(1.0, height(new BoundingBox(0, 0, 0, 1, 1, 1)));
    assertEquals(0.5, height(new BoundingBox(0, 0, 0, 1, 0.5, 1)));
  }

  @Test
  void postsInTheMiddleCount() {
    // A fence post, and a glass pane's post.
    assertEquals(1.5, height(new BoundingBox(0.375, 0, 0.375, 0.625, 1.5, 0.625)));
    assertEquals(1.0, height(new BoundingBox(0.4375, 0, 0.4375, 0.5625, 1, 0.5625)));
  }

  @Test
  void platesAlongAnEdgeDoNotCount() {
    // Doors and open trapdoors, on each side of the block.
    assertEquals(0, height(new BoundingBox(0, 0, 0, 1, 1, 0.1875)));
    assertEquals(0, height(new BoundingBox(0, 0, 0.8125, 1, 1, 1)));
    assertEquals(0, height(new BoundingBox(0, 0, 0, 0.1875, 1, 1)));
    assertEquals(0, height(new BoundingBox(0.8125, 0, 0, 1, 1, 1)));
  }

  @Test
  void theTallestBoxInTheMiddleWins() {
    // A stair: the bottom slab, and the step on one half.
    assertEquals(
        1.0, height(new BoundingBox(0, 0, 0, 1, 0.5, 1), new BoundingBox(0, 0.5, 0.5, 1, 1, 1)));
  }
}
