package com.nearvanilla.iceCream.modules.villagerOptimisation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.bukkit.NamespacedKey;
import org.bukkit.entity.Villager;
import org.bukkit.persistence.PersistentDataType;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;

class FreezeStoreTest {
  private final FreezeStore store = new FreezeStore("icecream");
  private Villager villager;

  @BeforeEach
  void setUp() {
    MockBukkit.mock();
    villager = TestVillagers.villager();
  }

  @AfterEach
  void tearDown() {
    MockBukkit.unmock();
  }

  @Test
  void reasonsRoundTrip() {
    assertNull(store.reason(villager));

    store.setReason(villager, FreezeReason.NAME_TAG);
    assertEquals(FreezeReason.NAME_TAG, store.reason(villager));

    store.setReason(villager, FreezeReason.CONFINED);
    assertEquals(FreezeReason.CONFINED, store.reason(villager));
  }

  @Test
  void unknownReasonStillCountsAsFrozenByUs() {
    villager
        .getPersistentDataContainer()
        .set(new NamespacedKey("icecream", "villager_frozen"), PersistentDataType.STRING, "LATER");

    assertEquals(FreezeReason.CONFINED, store.reason(villager));
  }

  @Test
  void restockStateRoundTrips() {
    assertEquals(RestockState.NONE, store.restockState(villager));

    store.setRestockState(villager, new RestockState(2, 7, 168_500));

    assertEquals(new RestockState(2, 7, 168_500), store.restockState(villager));
  }

  @Test
  void clearRemovesEverything() {
    store.setReason(villager, FreezeReason.CONFINED);
    store.setRestockState(villager, new RestockState(1, 7, 168_500));

    store.clear(villager);

    assertNull(store.reason(villager));
    assertEquals(RestockState.NONE, store.restockState(villager));
    assertEquals(0, villager.getPersistentDataContainer().getKeys().size());
  }
}
