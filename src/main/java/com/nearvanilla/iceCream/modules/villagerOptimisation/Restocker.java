package com.nearvanilla.iceCream.modules.villagerOptimisation;

import net.kyori.adventure.key.Key;
import net.kyori.adventure.sound.Sound;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Villager;
import org.bukkit.entity.memory.MemoryKey;
import org.bukkit.event.entity.VillagerReplenishTradeEvent;
import org.bukkit.inventory.MerchantRecipe;

/**
 * Restocks frozen villagers, and lowers the prices of trades nobody uses, the way vanilla would
 * while they work at their workstation, since their AI no longer does.
 *
 * @author 105hua
 * @version 1.0
 * @since 2026-12-16
 * @see RestockPolicy
 */
public final class Restocker {
  private final VillagerOptimisationConfig.Restock settings;
  private final FreezeStore store;
  private final Workstations workstations;

  /**
   * Creates the restocker.
   *
   * @param settings how frozen villagers restock
   * @param store where restock counts are kept
   * @param workstations checks that a villager's workstation is still there
   */
  public Restocker(
      VillagerOptimisationConfig.Restock settings, FreezeStore store, Workstations workstations) {
    this.settings = settings;
    this.store = store;
    this.workstations = workstations;
  }

  /**
   * Restocks a frozen villager if vanilla would: it must be at its workstation, which must still be
   * there, during work hours when that setting is on, have used at least one trade, and be within
   * the daily limits. Any demand catch-up that is due comes first, as in vanilla.
   *
   * @param villager the frozen villager
   * @return true if the villager restocked
   */
  public boolean tryRestock(Villager villager) {
    if (!catchUpDemand(villager) || !isWorking(villager)) return false;
    if (villager.getRecipes().stream().noneMatch(Restocker::isUsed)) return false;

    World world = villager.getWorld();
    RestockState state = store.restockState(villager);
    long day = RestockPolicy.day(world.getFullTime());
    long gameTime = world.getGameTime();
    if (!RestockPolicy.mayRestock(state, day, gameTime)) return false;

    villager.restock();
    store.setRestockState(villager, RestockPolicy.afterRestock(state, day, gameTime));
    Location workstation = villager.getMemory(MemoryKey.JOB_SITE).toCenterLocation();
    world.playSound(
        workSound(villager.getProfession()),
        workstation.getX(),
        workstation.getY(),
        workstation.getZ());
    return true;
  }

  /**
   * Makes up for the demand updates a frozen villager missed, once a day while it is at work, as
   * vanilla does the first time a villager works each day. This refills its trades and lowers their
   * demand, so raised prices fall while nobody trades. It is not one of the day's restocks.
   *
   * <p>Call this regularly for loaded villagers. As in vanilla, days a villager spends unloaded do
   * not add up.
   *
   * @param villager the frozen villager
   * @return true if the villager is up to date, false if a catch-up is due but has to wait or
   *     restocking is turned off
   */
  public boolean catchUpDemand(Villager villager) {
    if (!settings.enabled()) return false;
    World world = villager.getWorld();
    long day = RestockPolicy.day(world.getFullTime());
    long gameTime = world.getGameTime();
    RestockState state = store.restockState(villager);
    RestockState startOfDay = new RestockState(0, day, gameTime);
    if (state.equals(RestockState.NONE)) {
      // Its own AI kept it up to date until it was frozen, so the first catch-up is a day later.
      store.setRestockState(villager, startOfDay);
      return true;
    }
    if (!RestockPolicy.isNewDay(state, day, gameTime)) return true;
    // The API cannot send changed prices to a player whose trade window is already open.
    if (villager.isTrading() || !isWorking(villager)) return false;

    int missedUpdates = RestockPolicy.missedDemandUpdates(state);
    // Uses are reset first because demand goes up for used trades.
    if (missedUpdates > 0) refill(villager);
    for (int i = 0; i < missedUpdates; i++) villager.updateDemand();
    store.setRestockState(villager, startOfDay);
    return true;
  }

  private static void refill(Villager villager) {
    for (MerchantRecipe recipe : villager.getRecipes()) {
      if (new VillagerReplenishTradeEvent(villager, recipe).callEvent()) recipe.setUses(0);
    }
  }

  /** Checks whether vanilla would let the villager work now: at its workstation in work hours. */
  private boolean isWorking(Villager villager) {
    World world = villager.getWorld();
    if (settings.workHoursOnly() && !RestockPolicy.isWorkHours(world.getTime())) return false;
    Location jobSite = villager.getMemory(MemoryKey.JOB_SITE);
    if (jobSite == null || !world.equals(jobSite.getWorld())) return false;
    double reach = settings.workstationDistance();
    if (villager.getLocation().distanceSquared(jobSite.toCenterLocation()) > reach * reach) {
      return false;
    }
    return jobSite.isChunkLoaded() && workstations.isWorkstation(jobSite, villager.getProfession());
  }

  private static boolean isUsed(MerchantRecipe recipe) {
    return recipe.getUses() > 0;
  }

  /**
   * The sound a villager makes while working at its workstation, as vanilla plays it.
   *
   * @param profession the villager's profession
   * @return the work sound
   */
  static Sound workSound(Villager.Profession profession) {
    return Sound.sound(
        Key.key("entity.villager.work_" + profession.getKey().getKey()),
        Sound.Source.NEUTRAL,
        1.0f,
        1.0f);
  }
}
