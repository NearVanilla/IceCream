package com.nearvanilla.iceCream.modules.villagerOptimisation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Set;
import net.kyori.adventure.text.Component;
import org.bukkit.entity.Villager;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;

class VillagerFreezerTest {
  private final FreezeStore store = new FreezeStore("icecream");
  private Confinement confinement;
  private VillagerFreezer freezer;
  private Villager villager;

  @BeforeEach
  void setUp() {
    MockBukkit.mock();
    confinement = mock(Confinement.class);
    when(confinement.canCheck(any())).thenReturn(true);
    freezer = freezer(true);
    villager = TestVillagers.villager();
  }

  @AfterEach
  void tearDown() {
    MockBukkit.unmock();
  }

  private VillagerFreezer freezer(boolean autoFreeze) {
    VillagerOptimisationConfig base = VillagerOptimisationConfigTest.config(Set.of("nobrain"));
    VillagerOptimisationConfig config =
        new VillagerOptimisationConfig(
            autoFreeze,
            base.scanIntervalSeconds(),
            base.triggerNames(),
            base.exemptions(),
            base.restock(),
            base.messages());
    return new VillagerFreezer(config, store, confinement);
  }

  private void confine(boolean confined) {
    when(confinement.isConfined(villager)).thenReturn(confined);
  }

  @Test
  void stateStaysWhileTheConfinementCannotBeChecked() {
    confine(true);
    freezer.evaluate(villager);
    when(confinement.canCheck(villager)).thenReturn(false);
    confine(false);

    freezer.evaluate(villager);

    assertFalse(villager.isAware());
    assertEquals(FreezeReason.CONFINED, store.reason(villager));
  }

  @Test
  void freeVillagerIsNotFrozenWhileTheConfinementCannotBeChecked() {
    when(confinement.canCheck(villager)).thenReturn(false);
    confine(true);

    freezer.evaluate(villager);

    assertTrue(villager.isAware());
    assertNull(store.reason(villager));
  }

  @Test
  void confinedVillagerIsFrozenAndMarked() {
    confine(true);

    freezer.evaluate(villager);

    assertFalse(villager.isAware());
    assertEquals(FreezeReason.CONFINED, store.reason(villager));
  }

  @Test
  void freeVillagerIsLeftAlone() {
    confine(false);

    freezer.evaluate(villager);

    assertTrue(villager.isAware());
    assertNull(store.reason(villager));
    verify(villager, never()).setAware(anyBoolean());
  }

  @Test
  void villagerThatCanLeaveAgainIsUnfrozen() {
    confine(true);
    freezer.evaluate(villager);
    confine(false);

    freezer.evaluate(villager);

    assertTrue(villager.isAware());
    assertNull(store.reason(villager));
  }

  @Test
  void exemptVillagersAreNotFrozen() {
    confine(true);
    when(villager.getVillagerExperience()).thenReturn(0);

    freezer.evaluate(villager);

    assertTrue(villager.isAware());
  }

  @Test
  void autoFreezeOffDoesNotFreezeAndReleasesConfinedVillagers() {
    confine(true);
    freezer.evaluate(villager);

    freezer(false).evaluate(villager);

    assertTrue(villager.isAware());
    assertNull(store.reason(villager));
  }

  @Test
  void villagersMadeUnawareByOthersAreLeftAlone() {
    villager.setAware(false);
    confine(false);

    freezer.evaluate(villager);

    assertFalse(villager.isAware());
    assertNull(store.reason(villager));
  }

  @Test
  void invalidVillagersAreLeftAlone() {
    when(villager.isValid()).thenReturn(false);
    confine(true);

    freezer.evaluate(villager);

    assertTrue(villager.isAware());
  }

  @Test
  void nameTagFreezesAnyVillagerIgnoringExemptions() {
    confine(false);
    when(villager.getVillagerExperience()).thenReturn(0);
    villager.customName(Component.text("NoBrain"));

    assertTrue(freezer.freezeByNameTag(villager));

    assertFalse(villager.isAware());
    assertEquals(FreezeReason.NAME_TAG, store.reason(villager));
  }

  @Test
  void nameTagWinsOverConfined() {
    confine(true);
    freezer.evaluate(villager);
    villager.customName(Component.text("nobrain"));

    assertTrue(freezer.freezeByNameTag(villager));
    freezer.evaluate(villager);

    assertEquals(FreezeReason.NAME_TAG, store.reason(villager));
  }

  @Test
  void otherNamesDoNotFreeze() {
    villager.customName(Component.text("Bob"));

    assertFalse(freezer.freezeByNameTag(villager));

    assertTrue(villager.isAware());
    assertNull(store.reason(villager));
  }

  @Test
  void nameTagDoesNotTakeOverVillagersMadeUnawareByOthers() {
    villager.setAware(false);
    villager.customName(Component.text("nobrain"));

    assertFalse(freezer.freezeByNameTag(villager));

    assertNull(store.reason(villager));
  }

  @Test
  void renamingUnfreezes() {
    confine(false);
    villager.customName(Component.text("nobrain"));
    freezer.freezeByNameTag(villager);
    villager.customName(Component.text("Bob"));

    freezer.evaluate(villager);

    assertTrue(villager.isAware());
    assertNull(store.reason(villager));
  }

  @Test
  void renamingAConfinedVillagerKeepsItFrozenAsConfined() {
    confine(true);
    villager.customName(Component.text("nobrain"));
    freezer.freezeByNameTag(villager);
    villager.customName(Component.text("Bob"));

    freezer.evaluate(villager);

    assertFalse(villager.isAware());
    assertEquals(FreezeReason.CONFINED, store.reason(villager));
  }

  @Test
  void releaseOnlyUnfreezesOurOwnVillagers() {
    Villager other = TestVillagers.villager();
    other.setAware(false);
    confine(true);
    freezer.evaluate(villager);
    store.setRestockState(villager, new RestockState(1, 2, 3));

    assertTrue(VillagerFreezer.release(store, villager));
    assertFalse(VillagerFreezer.release(store, other));

    assertTrue(villager.isAware());
    assertNull(store.reason(villager));
    assertEquals(RestockState.NONE, store.restockState(villager));
    assertFalse(other.isAware());
    verify(other, never()).customName(any());
  }
}
