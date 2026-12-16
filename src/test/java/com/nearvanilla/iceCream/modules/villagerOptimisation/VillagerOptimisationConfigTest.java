package com.nearvanilla.iceCream.modules.villagerOptimisation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.junit.jupiter.api.Test;

class VillagerOptimisationConfigTest {
  private final List<String> warnings = new ArrayList<>();

  static VillagerOptimisationConfig config(Set<String> triggerNames) {
    return new VillagerOptimisationConfig(
        true,
        30,
        triggerNames,
        new Exemptions(true, true, true, true),
        new VillagerOptimisationConfig.Restock(true, 2.0, true),
        new VillagerOptimisationConfig.Messages("frozen", "unfrozen", "stats"));
  }

  @Test
  void usesValidScanIntervals() {
    assertEquals(5, VillagerOptimisationConfig.parseScanInterval(5, warnings::add));
    assertEquals(120, VillagerOptimisationConfig.parseScanInterval(120, warnings::add));
    assertTrue(warnings.isEmpty());
  }

  @Test
  void fallsBackForInvalidScanIntervals() {
    assertEquals(30, VillagerOptimisationConfig.parseScanInterval(4, warnings::add));
    assertEquals(30, VillagerOptimisationConfig.parseScanInterval(-1, warnings::add));
    assertEquals(30, VillagerOptimisationConfig.parseScanInterval(12.5, warnings::add));
    assertEquals(30, VillagerOptimisationConfig.parseScanInterval("often", warnings::add));
    assertEquals(30, VillagerOptimisationConfig.parseScanInterval(null, warnings::add));
    assertEquals(5, warnings.size());
  }

  @Test
  void usesValidWorkstationDistances() {
    assertEquals(2.0, VillagerOptimisationConfig.parseWorkstationDistance(2.0, warnings::add));
    assertEquals(3.0, VillagerOptimisationConfig.parseWorkstationDistance(3, warnings::add));
    assertTrue(warnings.isEmpty());
  }

  @Test
  void fallsBackForInvalidWorkstationDistances() {
    assertEquals(2.0, VillagerOptimisationConfig.parseWorkstationDistance(0, warnings::add));
    assertEquals(2.0, VillagerOptimisationConfig.parseWorkstationDistance(-3, warnings::add));
    assertEquals(
        2.0, VillagerOptimisationConfig.parseWorkstationDistance(Double.NaN, warnings::add));
    assertEquals(2.0, VillagerOptimisationConfig.parseWorkstationDistance("near", warnings::add));
    assertEquals(4, warnings.size());
  }

  @Test
  void triggerNamesIgnoreCaseAndFormatting() {
    VillagerOptimisationConfig config = config(Set.of("NoBrain"));
    Component name =
        Component.text("no", NamedTextColor.RED)
            .append(Component.text("BRAIN").decorate(TextDecoration.BOLD));

    assertEquals(Set.of("nobrain"), config.triggerNames());
    assertTrue(config.isTrigger(name));
    assertFalse(config.isTrigger(Component.text("Bob")));
    assertFalse(config.isTrigger(null));
  }
}
