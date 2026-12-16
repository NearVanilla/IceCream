package com.nearvanilla.iceCream.modules.villagerOptimisation;

import net.kyori.adventure.key.Key;
import net.kyori.adventure.sound.Sound;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Villager;
import org.bukkit.entity.memory.MemoryKey;
import org.bukkit.inventory.MerchantRecipe;

/**
 * Restocks frozen villagers the way vanilla would while they work at their workstation, since their
 * AI no longer does.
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
   * the daily limits.
   *
   * @param villager the frozen villager
   * @return true if the villager restocked
   */
  public boolean tryRestock(Villager villager) {
    if (!settings.enabled()) return false;
    World world = villager.getWorld();
    Location jobSite = villager.getMemory(MemoryKey.JOB_SITE);
    if (jobSite == null || !world.equals(jobSite.getWorld())) return false;
    Location workstation = jobSite.toCenterLocation();
    double reach = settings.workstationDistance();
    if (villager.getLocation().distanceSquared(workstation) > reach * reach) return false;
    if (!workstations.isWorkstation(jobSite, villager.getProfession())) return false;
    if (settings.workHoursOnly() && !RestockPolicy.isWorkHours(world.getTime())) return false;
    if (villager.getRecipes().stream().noneMatch(Restocker::isUsed)) return false;

    RestockState state = store.restockState(villager);
    long day = RestockPolicy.day(world.getFullTime());
    long gameTime = world.getGameTime();
    if (!RestockPolicy.mayRestock(state, day, gameTime)) return false;

    villager.restock();
    store.setRestockState(villager, RestockPolicy.afterRestock(state, day, gameTime));
    world.playSound(
        workSound(villager.getProfession()),
        workstation.getX(),
        workstation.getY(),
        workstation.getZ());
    return true;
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
