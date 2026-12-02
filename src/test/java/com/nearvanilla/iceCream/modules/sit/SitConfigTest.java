package com.nearvanilla.iceCream.modules.sit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.logging.Handler;
import java.util.logging.LogRecord;
import java.util.logging.Logger;
import org.bukkit.Material;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;

class SitConfigTest {
  private final List<String> warnings = new ArrayList<>();
  private final Logger logger = Logger.getAnonymousLogger();

  @BeforeEach
  void setUp() {
    MockBukkit.mock();
    logger.setUseParentHandlers(false);
    logger.addHandler(
        new Handler() {
          @Override
          public void publish(LogRecord record) {
            warnings.add(record.getMessage());
          }

          @Override
          public void flush() {}

          @Override
          public void close() {}
        });
  }

  @AfterEach
  void tearDown() {
    MockBukkit.unmock();
  }

  @Test
  void readsBlockTags() {
    Set<Material> blocks = SitConfig.parseBlocks(List.of("#minecraft:stairs"), logger);

    assertTrue(blocks.contains(Material.OAK_STAIRS));
    assertTrue(blocks.contains(Material.STONE_BRICK_STAIRS));
    assertFalse(blocks.contains(Material.OAK_SLAB));
    assertTrue(warnings.isEmpty());
  }

  @Test
  void readsMaterialsWithOrWithoutNamespace() {
    Set<Material> blocks = SitConfig.parseBlocks(List.of("minecraft:snow", "white_carpet"), logger);

    assertEquals(Set.of(Material.SNOW, Material.WHITE_CARPET), blocks);
  }

  @Test
  void skipsUnknownEntriesWithAWarning() {
    Set<Material> blocks =
        SitConfig.parseBlocks(List.of("#minecraft:not_a_tag", "not_a_block", "oak_slab"), logger);

    assertEquals(Set.of(Material.OAK_SLAB), blocks);
    assertEquals(2, warnings.size());
  }

  @Test
  void skipsItemsThatAreNotBlocksWithAWarning() {
    Set<Material> blocks = SitConfig.parseBlocks(List.of("diamond"), logger);

    assertTrue(blocks.isEmpty());
    assertEquals(1, warnings.size());
  }

  @Test
  void defaultBlocksCoverStairsSlabsCarpetsAndSnow() {
    Set<Material> blocks = SitConfig.parseBlocks(SitConfig.DEFAULT_SITTABLE_BLOCKS, logger);

    assertTrue(blocks.contains(Material.OAK_STAIRS));
    assertTrue(blocks.contains(Material.SMOOTH_STONE_SLAB));
    assertTrue(blocks.contains(Material.RED_CARPET));
    assertTrue(blocks.contains(Material.MOSS_CARPET));
    assertTrue(blocks.contains(Material.SNOW));
    assertFalse(blocks.contains(Material.STONE));
    assertTrue(warnings.isEmpty());
  }
}
