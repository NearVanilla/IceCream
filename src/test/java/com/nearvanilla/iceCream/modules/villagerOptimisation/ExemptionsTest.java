package com.nearvanilla.iceCream.modules.villagerOptimisation;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import org.bukkit.Location;
import org.bukkit.entity.Villager;
import org.bukkit.entity.memory.MemoryKey;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;

class ExemptionsTest {
  private static final Exemptions ALL = new Exemptions(true, true, true, true);
  private static final Exemptions NONE = new Exemptions(false, false, false, false);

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
  void tradedAdultWorkerWithoutBedIsNotSkipped() {
    assertFalse(ALL.skips(villager));
  }

  @Test
  void untradedVillagersAreSkipped() {
    when(villager.getVillagerExperience()).thenReturn(0);

    assertTrue(ALL.skips(villager));
    assertFalse(NONE.skips(villager));
  }

  @Test
  void villagersAboveNoviceCountAsTraded() {
    // Such as villagers levelled with commands, or that spawned in a village above novice.
    when(villager.getVillagerExperience()).thenReturn(0);
    when(villager.getVillagerLevel()).thenReturn(2);

    assertFalse(ALL.skips(villager));
  }

  @Test
  void unemployedVillagersAndNitwitsAreSkipped() {
    when(villager.getProfession()).thenReturn(Villager.Profession.NONE);
    assertTrue(ALL.skips(villager));
    assertFalse(NONE.skips(villager));

    when(villager.getProfession()).thenReturn(Villager.Profession.NITWIT);
    assertTrue(ALL.skips(villager));
    assertFalse(NONE.skips(villager));
  }

  @Test
  void villagersWithABedAreSkipped() {
    when(villager.getMemory(MemoryKey.HOME)).thenReturn(mock(Location.class));

    assertTrue(ALL.skips(villager));
    assertFalse(NONE.skips(villager));
  }

  @Test
  void babiesAreSkipped() {
    when(villager.isAdult()).thenReturn(false);

    assertTrue(ALL.skips(villager));
    assertFalse(NONE.skips(villager));
  }
}
