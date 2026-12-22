package com.nearvanilla.iceCream.modules.villagerOptimisation;

/**
 * How often a frozen villager has restocked, kept on the villager by {@link FreezeStore}. The count
 * starts again from zero when {@link Restocker#catchUpDemand} runs on a new day.
 *
 * @param restocksToday restocks on {@code day}
 * @param day the world day of the last restock or catch-up, the full time divided by 24000
 * @param lastRestockGameTime the game time of the last restock or catch-up, in ticks
 * @author 105hua
 * @version 1.0
 * @since 2026-12-16
 */
public record RestockState(int restocksToday, long day, long lastRestockGameTime) {
  /** The state of a villager that has not restocked or been checked since it was frozen. */
  public static final RestockState NONE = new RestockState(0, -1, 0);
}
