package com.nearvanilla.iceCream.modules.villagerOptimisation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyDouble;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import net.kyori.adventure.sound.Sound;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Villager;
import org.bukkit.entity.memory.MemoryKey;
import org.bukkit.inventory.MerchantRecipe;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;

class RestockerTest {
  private static final long DAY = 5;
  private static final long WORK_TIME = 4000;

  private final FreezeStore store = new FreezeStore("icecream");
  private boolean workstationThere = true;
  private final Restocker restocker = restocker(true, true);
  private World world;
  private Villager villager;
  private MerchantRecipe used;
  private MerchantRecipe unused;

  @BeforeEach
  void setUp() {
    MockBukkit.mock();
    world = mock(World.class);
    villager = TestVillagers.villager();
    used = mock(MerchantRecipe.class);
    unused = mock(MerchantRecipe.class);
    when(used.getUses()).thenReturn(3);
    when(villager.getWorld()).thenReturn(world);
    when(villager.getLocation()).thenReturn(new Location(world, 0.5, 64, 0.5));
    when(villager.getMemory(MemoryKey.JOB_SITE)).thenReturn(new Location(world, 1, 64, 0));
    when(villager.getRecipes()).thenReturn(List.of(unused, used));
    setTime(WORK_TIME, 100_000);
  }

  @AfterEach
  void tearDown() {
    MockBukkit.unmock();
  }

  private void setTime(long timeOfDay, long gameTime) {
    when(world.getTime()).thenReturn(timeOfDay);
    when(world.getFullTime()).thenReturn(DAY * 24_000 + timeOfDay);
    when(world.getGameTime()).thenReturn(gameTime);
  }

  private Restocker restocker(boolean enabled, boolean workHoursOnly) {
    return new Restocker(
        new VillagerOptimisationConfig.Restock(enabled, 2.0, workHoursOnly),
        new FreezeStore("icecream"),
        (jobSite, profession) -> workstationThere && profession == Villager.Profession.LIBRARIAN);
  }

  @Test
  void restocksAtTheWorkstationDuringWorkHours() {
    assertTrue(restocker.tryRestock(villager));

    verify(villager).restock();
    assertEquals(new RestockState(1, DAY, 100_000), store.restockState(villager));
    verify(world).playSound(any(Sound.class), eq(1.5), eq(64.5), eq(0.5));
  }

  @Test
  void playsTheProfessionsWorkSound() {
    assertEquals(
        "minecraft:entity.villager.work_librarian",
        Restocker.workSound(Villager.Profession.LIBRARIAN).name().asString());
  }

  @Test
  void secondRestockWaitsAndThirdNeverComesTheSameDay() {
    assertTrue(restocker.tryRestock(villager));
    setTime(WORK_TIME + 100, 100_100);
    assertFalse(restocker.tryRestock(villager));
    setTime(WORK_TIME + 2401, 102_401);
    assertTrue(restocker.tryRestock(villager));
    setTime(WORK_TIME + 4000, 104_000);
    assertFalse(restocker.tryRestock(villager));
  }

  @Test
  void disabledNeverRestocks() {
    assertFalse(restocker(false, true).tryRestock(villager));

    verify(villager, never()).restock();
  }

  @Test
  void noRestockOutsideWorkHours() {
    setTime(13_000, 100_000);

    assertFalse(restocker.tryRestock(villager));
    assertTrue(restocker(true, false).tryRestock(villager));
  }

  @Test
  void noRestockWithoutAWorkstation() {
    when(villager.getMemory(MemoryKey.JOB_SITE)).thenReturn(null);

    assertFalse(restocker.tryRestock(villager));
  }

  @Test
  void noRestockOnceTheWorkstationIsBroken() {
    workstationThere = false;

    assertFalse(restocker.tryRestock(villager));
    verify(villager, never()).restock();
  }

  @Test
  void noRestockWhenTheWorkstationIsForAnotherProfession() {
    when(villager.getProfession()).thenReturn(Villager.Profession.FARMER);

    assertFalse(restocker.tryRestock(villager));
  }

  @Test
  void noRestockFarFromTheWorkstation() {
    when(villager.getMemory(MemoryKey.JOB_SITE)).thenReturn(new Location(world, 5, 64, 0));

    assertFalse(restocker.tryRestock(villager));
  }

  @Test
  void noRestockWithTheWorkstationInAnotherWorld() {
    when(villager.getMemory(MemoryKey.JOB_SITE))
        .thenReturn(new Location(mock(World.class), 1, 64, 0));

    assertFalse(restocker.tryRestock(villager));
  }

  @Test
  void noRestockWhenNoTradeWasUsed() {
    when(villager.getRecipes()).thenReturn(List.of(unused));

    assertFalse(restocker.tryRestock(villager));
    verify(world, never()).playSound(any(Sound.class), anyDouble(), anyDouble(), anyDouble());
  }
}
