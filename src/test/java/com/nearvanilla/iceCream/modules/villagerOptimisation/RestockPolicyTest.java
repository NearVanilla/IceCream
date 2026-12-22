package com.nearvanilla.iceCream.modules.villagerOptimisation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class RestockPolicyTest {
  @Test
  void firstRestockIsAlwaysAllowed() {
    assertTrue(RestockPolicy.mayRestock(RestockState.NONE, 3, 100_000));
  }

  @Test
  void secondRestockWaitsForTheGap() {
    RestockState once = new RestockState(1, 3, 10_000);

    assertFalse(RestockPolicy.mayRestock(once, 3, 10_000));
    assertFalse(RestockPolicy.mayRestock(once, 3, 12_400));
    assertTrue(RestockPolicy.mayRestock(once, 3, 12_401));
  }

  @Test
  void atMostTwoRestocksADay() {
    RestockState twice = new RestockState(2, 3, 10_000);

    assertFalse(RestockPolicy.mayRestock(twice, 3, 20_000));
  }

  @Test
  void countStartsAgainOnANewDay() {
    RestockState twice = new RestockState(2, 3, 10_000);

    assertTrue(RestockPolicy.mayRestock(twice, 4, 10_001));
    assertEquals(new RestockState(1, 4, 10_001), RestockPolicy.afterRestock(twice, 4, 10_001));
  }

  @Test
  void countStartsAgainLongAfterTheLastRestockOnTheSameDay() {
    RestockState twice = new RestockState(2, 3, 10_000);

    assertFalse(RestockPolicy.mayRestock(twice, 3, 22_000));
    assertTrue(RestockPolicy.mayRestock(twice, 3, 22_001));
    assertEquals(new RestockState(1, 3, 22_001), RestockPolicy.afterRestock(twice, 3, 22_001));
  }

  @Test
  void newDayComesWithTheDateOrLongAfterTheLastRestock() {
    RestockState once = new RestockState(1, 3, 10_000);

    assertFalse(RestockPolicy.isNewDay(once, 3, 22_000));
    assertTrue(RestockPolicy.isNewDay(once, 3, 22_001));
    assertTrue(RestockPolicy.isNewDay(once, 4, 10_001));
  }

  @Test
  void restocksNotUsedAreMissedDemandUpdates() {
    assertEquals(2, RestockPolicy.missedDemandUpdates(new RestockState(0, 3, 500)));
    assertEquals(1, RestockPolicy.missedDemandUpdates(new RestockState(1, 3, 500)));
    assertEquals(0, RestockPolicy.missedDemandUpdates(new RestockState(2, 3, 500)));
  }

  @Test
  void afterRestockCountsUpWithinADay() {
    assertEquals(
        new RestockState(1, 3, 500), RestockPolicy.afterRestock(RestockState.NONE, 3, 500));
    assertEquals(
        new RestockState(2, 3, 3000),
        RestockPolicy.afterRestock(new RestockState(1, 3, 500), 3, 3000));
  }

  @Test
  void workHoursFollowTheVanillaSchedule() {
    assertFalse(RestockPolicy.isWorkHours(1999));
    assertTrue(RestockPolicy.isWorkHours(2000));
    assertTrue(RestockPolicy.isWorkHours(8999));
    assertFalse(RestockPolicy.isWorkHours(9000));
    assertFalse(RestockPolicy.isWorkHours(18_000));
    assertTrue(RestockPolicy.isWorkHours(24_000 * 5 + 5000));
  }

  @Test
  void dayCountsWholeDays() {
    assertEquals(0, RestockPolicy.day(23_999));
    assertEquals(1, RestockPolicy.day(24_000));
    assertEquals(10, RestockPolicy.day(245_000));
  }
}
