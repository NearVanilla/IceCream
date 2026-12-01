package com.nearvanilla.iceCream.modules.howMany;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.EntityType;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;

class EntityCounterTest {
  private ServerMock server;
  private World world;
  private Location center;

  @BeforeEach
  void setUp() {
    server = MockBukkit.mock();
    world = server.addSimpleWorld("world");
    center = new Location(world, 0.5, 64, 0.5);
  }

  @AfterEach
  void tearDown() {
    MockBukkit.unmock();
  }

  private void spawn(EntityType type, double x, double y, double z) {
    world.spawnEntity(center.clone().add(x, y, z), type);
  }

  @Test
  void countsOnlyTheGivenType() {
    spawn(EntityType.COW, 1, 0, 0);
    spawn(EntityType.COW, 0, 0, 3);
    spawn(EntityType.PIG, 2, 0, 0);

    assertEquals(2, EntityCounter.count(center, EntityType.COW, 20));
    assertEquals(1, EntityCounter.count(center, EntityType.PIG, 20));
    assertEquals(0, EntityCounter.count(center, EntityType.SHEEP, 20));
  }

  @Test
  void countsWithinASphereLikeVanilla() {
    spawn(EntityType.COW, 10, 0, 0);
    spawn(EntityType.COW, 0, -10, 0);
    // In the box around the sphere but about 17.3 blocks away.
    spawn(EntityType.COW, 10, 10, 10);
    spawn(EntityType.COW, 0, 0, 10.01);

    assertEquals(2, EntityCounter.count(center, EntityType.COW, 10));
    assertEquals(3, EntityCounter.count(center, EntityType.COW, 10.5));
    assertEquals(4, EntityCounter.count(center, EntityType.COW, 18));
  }

  @Test
  void ignoresOtherWorlds() {
    World nether = server.addSimpleWorld("world_nether");
    nether.spawnEntity(new Location(nether, 0.5, 64, 0.5), EntityType.COW);
    spawn(EntityType.COW, 1, 0, 1);

    assertEquals(1, EntityCounter.count(center, EntityType.COW, 20));
  }

  @Test
  void zeroDistanceCountsOnlyEntitiesAtTheCenter() {
    spawn(EntityType.COW, 0, 0, 0);
    spawn(EntityType.COW, 0.5, 0, 0);

    assertEquals(1, EntityCounter.count(center, EntityType.COW, 0));
  }
}
