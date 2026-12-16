package com.nearvanilla.iceCream.modules.villagerOptimisation;

import org.bukkit.entity.Villager;
import org.bukkit.entity.memory.MemoryKey;

/**
 * The villagers automatic freezing skips, so that the parts of the game that need villager AI keep
 * working. Name tag freezing ignores these, because the player chose to freeze the villager.
 *
 * @param skipUntraded skip villagers that have never been traded with, so their trades can still be
 *     rerolled by breaking and replacing their workstation
 * @param skipUnemployed skip unemployed villagers and nitwits, so an unemployed villager can still
 *     take a job from a newly placed workstation
 * @param skipWithBed skip villagers with a bed, since iron farms need villagers to sleep and panic,
 *     and breeders need beds
 * @param skipBabies skip baby villagers, so they grow up and move around normally
 * @author 105hua
 * @version 1.0
 * @since 2026-12-16
 */
public record Exemptions(
    boolean skipUntraded, boolean skipUnemployed, boolean skipWithBed, boolean skipBabies) {

  /**
   * Checks whether automatic freezing should skip a villager.
   *
   * @param villager the villager to check
   * @return true if the villager must keep its AI
   */
  public boolean skips(Villager villager) {
    if (skipUntraded && villager.getVillagerExperience() == 0 && villager.getVillagerLevel() <= 1) {
      return true;
    }
    if (skipUnemployed) {
      Villager.Profession profession = villager.getProfession();
      if (profession == Villager.Profession.NONE || profession == Villager.Profession.NITWIT) {
        return true;
      }
    }
    if (skipWithBed && villager.getMemory(MemoryKey.HOME) != null) return true;
    return skipBabies && !villager.isAdult();
  }
}
