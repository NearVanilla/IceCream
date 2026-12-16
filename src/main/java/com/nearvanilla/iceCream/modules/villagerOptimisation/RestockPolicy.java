package com.nearvanilla.iceCream.modules.villagerOptimisation;

/**
 * Vanilla's restock limits, for frozen villagers whose AI cannot restock them. A villager restocks
 * at most {@value #MAX_RESTOCKS_PER_DAY} times a day, with the second restock at least {@value
 * #MIN_TICKS_BETWEEN_RESTOCKS} ticks after the first, and only while working.
 *
 * @author 105hua
 * @version 1.0
 * @since 2026-12-16
 */
public final class RestockPolicy {
  /** The most restocks in one day, as in vanilla. */
  public static final int MAX_RESTOCKS_PER_DAY = 2;

  /** The ticks that must pass after a restock before the next, as in vanilla. */
  public static final long MIN_TICKS_BETWEEN_RESTOCKS = 2400;

  /** The time of day vanilla villagers start work. */
  public static final long WORK_START = 2000;

  /** The time of day vanilla villagers stop work. */
  public static final long WORK_END = 9000;

  private static final long TICKS_PER_DAY = 24000;

  private RestockPolicy() {}

  /**
   * Works out the world day from the full time, which counts the days.
   *
   * @param fullTime the world's full time, from {@code World#getFullTime()}
   * @return the day
   */
  public static long day(long fullTime) {
    return Math.floorDiv(fullTime, TICKS_PER_DAY);
  }

  /**
   * Checks whether a time of day is in the vanilla work schedule.
   *
   * @param time the world's time of day
   * @return true if villagers work at that time
   */
  public static boolean isWorkHours(long time) {
    long timeOfDay = Math.floorMod(time, TICKS_PER_DAY);
    return timeOfDay >= WORK_START && timeOfDay < WORK_END;
  }

  /**
   * Checks whether a villager may restock now. The count starts again each day.
   *
   * @param state how often the villager has restocked
   * @param day the current world day
   * @param gameTime the current game time, in ticks
   * @return true if the villager may restock
   */
  public static boolean mayRestock(RestockState state, long day, long gameTime) {
    int restocksToday = state.day() == day ? state.restocksToday() : 0;
    if (restocksToday == 0) return true;
    return restocksToday < MAX_RESTOCKS_PER_DAY
        && gameTime > state.lastRestockGameTime() + MIN_TICKS_BETWEEN_RESTOCKS;
  }

  /**
   * Works out the state after a restock.
   *
   * @param state how often the villager had restocked
   * @param day the current world day
   * @param gameTime the current game time, in ticks
   * @return the new state
   */
  public static RestockState afterRestock(RestockState state, long day, long gameTime) {
    int restocksToday = state.day() == day ? state.restocksToday() : 0;
    return new RestockState(restocksToday + 1, day, gameTime);
  }
}
