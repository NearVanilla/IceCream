package com.nearvanilla.iceCream.modules.villagerOptimisation;

import io.papermc.paper.entity.poi.PoiType;
import io.papermc.paper.registry.RegistryAccess;
import io.papermc.paper.registry.RegistryKey;
import org.bukkit.Location;
import org.bukkit.Registry;
import org.bukkit.entity.Villager;

/**
 * Checks that a frozen villager's workstation is still there, for {@link Restocker}. A frozen
 * villager's AI never notices its workstation being broken or replaced, so its remembered job site
 * stays after the block is gone.
 *
 * @author 105hua
 * @version 1.0
 * @since 2026-12-16
 */
@FunctionalInterface
public interface Workstations {
  /**
   * Checks whether the block at a job site is a workstation for a profession.
   *
   * @param jobSite the job site the villager remembers
   * @param profession the villager's profession
   * @return true if the block is still that profession's workstation
   */
  boolean isWorkstation(Location jobSite, Villager.Profession profession);

  /**
   * Reads workstations from the server's point of interest types, which share their keys with the
   * professions that use them (a lectern is the librarian point of interest, and any cauldron is
   * the leatherworker one).
   *
   * @return the server's workstations
   */
  static Workstations pointsOfInterest() {
    Registry<PoiType> types =
        RegistryAccess.registryAccess().getRegistry(RegistryKey.POINT_OF_INTEREST_TYPE);
    return (jobSite, profession) -> {
      PoiType type = types.get(profession.getKey());
      return type != null && type.is(jobSite.getBlock().getBlockData());
    };
  }
}
