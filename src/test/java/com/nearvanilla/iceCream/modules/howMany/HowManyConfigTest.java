package com.nearvanilla.iceCream.modules.howMany;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class HowManyConfigTest {
  private final List<String> warnings = new ArrayList<>();

  @Test
  void usesValidMaxDistances() {
    assertEquals(128, HowManyConfig.parseMaxDistance(128, warnings::add));
    assertEquals(64.5, HowManyConfig.parseMaxDistance(64.5, warnings::add));
    assertTrue(warnings.isEmpty());
  }

  @Test
  void fallsBackForInvalidMaxDistances() {
    assertEquals(128, HowManyConfig.parseMaxDistance(0, warnings::add));
    assertEquals(128, HowManyConfig.parseMaxDistance(-5, warnings::add));
    assertEquals(128, HowManyConfig.parseMaxDistance("far", warnings::add));
    assertEquals(128, HowManyConfig.parseMaxDistance(null, warnings::add));
    assertEquals(128, HowManyConfig.parseMaxDistance(Double.NaN, warnings::add));
    assertEquals(5, warnings.size());
  }

  @Test
  void usesValidDefaultDistances() {
    assertEquals(20, HowManyConfig.parseDefaultDistance(20, 128, warnings::add));
    assertEquals(12.5, HowManyConfig.parseDefaultDistance(12.5, 128, warnings::add));
    assertEquals(128, HowManyConfig.parseDefaultDistance(128, 128, warnings::add));
    assertTrue(warnings.isEmpty());
  }

  @Test
  void lowersDefaultDistanceOverTheMaximum() {
    assertEquals(50, HowManyConfig.parseDefaultDistance(100, 50, warnings::add));
    assertEquals(1, warnings.size());
  }

  @Test
  void fallsBackForInvalidDefaultDistances() {
    assertEquals(20, HowManyConfig.parseDefaultDistance(0, 128, warnings::add));
    assertEquals(20, HowManyConfig.parseDefaultDistance("near", 128, warnings::add));
    assertEquals(20, HowManyConfig.parseDefaultDistance(null, 128, warnings::add));
    assertEquals(3, warnings.size());
  }

  @Test
  void invalidDefaultDistanceFallsBackToTheMaximumWhenSmaller() {
    assertEquals(10, HowManyConfig.parseDefaultDistance(-1, 10, warnings::add));
    assertEquals(1, warnings.size());
  }

  @Test
  void formatsDistancesWithoutTrailingZeros() {
    assertEquals("20", DistanceFormat.format(20));
    assertEquals("12.5", DistanceFormat.format(12.5));
    assertEquals("0", DistanceFormat.format(0));
  }
}
