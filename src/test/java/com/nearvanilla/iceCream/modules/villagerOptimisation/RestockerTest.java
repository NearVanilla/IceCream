package com.nearvanilla.iceCream.modules.villagerOptimisation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyDouble;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import net.kyori.adventure.sound.Sound;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.entity.Villager;
import org.bukkit.entity.memory.MemoryKey;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.VillagerReplenishTradeEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.MerchantRecipe;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;

class RestockerTest {
  private static final long DAY = 5;
  private static final long WORK_TIME = 4000;
  private static final int MAX_USES = 12;
  private static final int RAISED_DEMAND = 60;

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
    when(world.isChunkLoaded(anyInt(), anyInt())).thenReturn(true);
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
    setTime(DAY, timeOfDay, gameTime);
  }

  private void setTime(long day, long timeOfDay, long gameTime) {
    when(world.getTime()).thenReturn(timeOfDay);
    when(world.getFullTime()).thenReturn(day * 24_000 + timeOfDay);
    when(world.getGameTime()).thenReturn(gameTime);
  }

  /** Gives the villager one trade with a raised price, which restocks and changes as in vanilla. */
  private MerchantRecipe raisedTrade(int uses) {
    MerchantRecipe trade =
        new MerchantRecipe(
            new ItemStack(Material.EMERALD), uses, MAX_USES, true, 2, 0.05f, RAISED_DEMAND, 0);
    when(villager.getRecipes()).thenReturn(List.of(trade));
    doAnswer(
            invocation -> {
              updateDemand(trade);
              return null;
            })
        .when(villager)
        .updateDemand();
    doAnswer(
            invocation -> {
              updateDemand(trade);
              trade.setUses(0);
              return null;
            })
        .when(villager)
        .restock();
    return trade;
  }

  /** Vanilla's {@code MerchantOffer#updateDemand}. */
  private static void updateDemand(MerchantRecipe trade) {
    int unusedUses = trade.getMaxUses() - trade.getUses();
    trade.setDemand(trade.getDemand() + trade.getUses() - unusedUses);
  }

  private void restockedYesterday(int restocks) {
    store.setRestockState(villager, new RestockState(restocks, DAY - 1, 76_000));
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

  @Test
  void openingAnIdleVillagersTradesOnANewDayLowersItsDemand() {
    MerchantRecipe trade = raisedTrade(0);
    restockedYesterday(0);

    assertFalse(restocker.tryRestock(villager));

    assertEquals(RAISED_DEMAND - 2 * MAX_USES, trade.getDemand());
  }

  @Test
  void idleVillagersDemandDropsEveryDay() {
    MerchantRecipe trade = raisedTrade(0);
    restockedYesterday(0);

    restocker.catchUpDemand(villager);
    assertEquals(RAISED_DEMAND - 2 * MAX_USES, trade.getDemand());
    setTime(DAY + 1, WORK_TIME, 124_000);
    restocker.catchUpDemand(villager);
    assertEquals(RAISED_DEMAND - 4 * MAX_USES, trade.getDemand());
  }

  @Test
  void demandDropsOnlyOnceADay() {
    MerchantRecipe trade = raisedTrade(0);
    restockedYesterday(0);

    restocker.catchUpDemand(villager);
    setTime(WORK_TIME + 600, 100_600);
    restocker.catchUpDemand(villager);

    assertEquals(RAISED_DEMAND - 2 * MAX_USES, trade.getDemand());
  }

  @Test
  void demandDropsWithTheDaylightCycleOff() {
    MerchantRecipe trade = raisedTrade(0);
    store.setRestockState(villager, new RestockState(0, DAY, 87_999));

    restocker.catchUpDemand(villager);

    assertEquals(RAISED_DEMAND - 2 * MAX_USES, trade.getDemand());
  }

  @Test
  void yesterdaysRestocksCountTowardsTheCatchUp() {
    MerchantRecipe trade = raisedTrade(0);
    restockedYesterday(1);

    restocker.catchUpDemand(villager);

    assertEquals(RAISED_DEMAND - MAX_USES, trade.getDemand());
    assertEquals(new RestockState(0, DAY, 100_000), store.restockState(villager));
  }

  @Test
  void catchUpDoesNotRaiseThePriceOfUsedTrades() {
    MerchantRecipe trade = raisedTrade(MAX_USES);
    restockedYesterday(1);

    restocker.catchUpDemand(villager);

    assertEquals(RAISED_DEMAND - MAX_USES, trade.getDemand());
    assertEquals(0, trade.getUses());
  }

  @Test
  void fullyRestockedYesterdayLeavesUsedTradesForTodaysFirstRestock() {
    MerchantRecipe trade = raisedTrade(MAX_USES);
    restockedYesterday(2);

    restocker.catchUpDemand(villager);
    assertEquals(MAX_USES, trade.getUses());
    assertEquals(RAISED_DEMAND, trade.getDemand());

    assertTrue(restocker.tryRestock(villager));
    assertEquals(0, trade.getUses());
    assertEquals(new RestockState(1, DAY, 100_000), store.restockState(villager));
  }

  @Test
  void catchUpDoesNotCountAsOneOfTheDaysTwoRestocks() {
    MerchantRecipe trade = raisedTrade(0);
    restockedYesterday(0);
    restocker.catchUpDemand(villager);

    trade.setUses(1);
    assertTrue(restocker.tryRestock(villager));
    trade.setUses(1);
    setTime(WORK_TIME + 2401, 102_401);
    assertTrue(restocker.tryRestock(villager));
    trade.setUses(1);
    setTime(WORK_TIME + 4900, 104_900);
    assertFalse(restocker.tryRestock(villager));
  }

  @Test
  void freezingAVillagerAtWorkDoesNotChangeItsTrades() {
    MerchantRecipe trade = raisedTrade(3);

    restocker.catchUpDemand(villager);

    assertEquals(RAISED_DEMAND, trade.getDemand());
    assertEquals(3, trade.getUses());
  }

  @Test
  void newlyFrozenVillagersFirstCatchUpIsTheNextDay() {
    MerchantRecipe trade = raisedTrade(3);
    setTime(13_000, 100_000);

    restocker.catchUpDemand(villager);
    assertEquals(RAISED_DEMAND, trade.getDemand());
    assertEquals(3, trade.getUses());

    setTime(DAY + 1, WORK_TIME, 115_000);
    restocker.catchUpDemand(villager);
    assertEquals(RAISED_DEMAND - 2 * MAX_USES, trade.getDemand());
  }

  @Test
  void catchUpWaitsForWorkHours() {
    MerchantRecipe trade = raisedTrade(0);
    restockedYesterday(0);

    setTime(1000, 97_000);
    restocker.catchUpDemand(villager);
    assertEquals(RAISED_DEMAND, trade.getDemand());

    setTime(WORK_TIME, 100_000);
    restocker.catchUpDemand(villager);
    assertEquals(RAISED_DEMAND - 2 * MAX_USES, trade.getDemand());
  }

  @Test
  void noCatchUpWithoutAWorkstation() {
    MerchantRecipe trade = raisedTrade(0);
    restockedYesterday(0);
    workstationThere = false;

    restocker.catchUpDemand(villager);

    assertEquals(RAISED_DEMAND, trade.getDemand());
  }

  @Test
  void noCatchUpWhileTheWorkstationsChunkIsUnloaded() {
    MerchantRecipe trade = raisedTrade(0);
    restockedYesterday(0);
    when(world.isChunkLoaded(anyInt(), anyInt())).thenReturn(false);

    restocker.catchUpDemand(villager);

    assertEquals(RAISED_DEMAND, trade.getDemand());
  }

  @Test
  void pricesDoNotChangeWhileAPlayerIsTrading() {
    MerchantRecipe trade = raisedTrade(3);
    restockedYesterday(0);
    when(villager.isTrading()).thenReturn(true);

    assertFalse(restocker.tryRestock(villager));
    assertEquals(RAISED_DEMAND, trade.getDemand());
    assertEquals(3, trade.getUses());

    when(villager.isTrading()).thenReturn(false);
    restocker.catchUpDemand(villager);
    assertEquals(RAISED_DEMAND - 2 * MAX_USES, trade.getDemand());
  }

  @Test
  void disabledNeverChangesDemand() {
    MerchantRecipe trade = raisedTrade(0);
    restockedYesterday(0);

    restocker(false, true).catchUpDemand(villager);

    assertEquals(RAISED_DEMAND, trade.getDemand());
  }

  @Test
  void otherPluginsCanStopTheCatchUpRefillingATrade() {
    MerchantRecipe trade = raisedTrade(3);
    restockedYesterday(1);
    MockBukkit.getMock()
        .getPluginManager()
        .registerEvents(new CancelReplenish(), MockBukkit.createMockPlugin());

    restocker.catchUpDemand(villager);

    assertEquals(3, trade.getUses());
  }

  /** Stops villagers refilling their trades. */
  public static final class CancelReplenish implements Listener {
    @EventHandler
    public void onReplenish(VillagerReplenishTradeEvent event) {
      event.setCancelled(true);
    }
  }
}
