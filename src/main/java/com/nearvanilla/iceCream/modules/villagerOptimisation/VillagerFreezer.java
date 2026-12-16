package com.nearvanilla.iceCream.modules.villagerOptimisation;

import org.bukkit.entity.Villager;
import org.jspecify.annotations.Nullable;

/**
 * Turns villager AI off and on with {@code Mob#setAware}. A villager is frozen while its name still
 * matches a trigger name tag it was named with, or while automatic freezing is on, it is confined
 * and no exemption skips it.
 *
 * <p>The freezer only unfreezes villagers it froze itself, which {@link FreezeStore} marks, so it
 * never turns the AI back on for a villager another plugin or a staff member made unaware.
 *
 * @author 105hua
 * @version 1.0
 * @since 2026-12-16
 */
public final class VillagerFreezer {
  private final VillagerOptimisationConfig config;
  private final FreezeStore store;
  private final Confinement confinement;

  /**
   * Creates the freezer.
   *
   * @param config the module settings
   * @param store where the freeze markers are kept
   * @param confinement checks whether a villager is confined
   */
  public VillagerFreezer(
      VillagerOptimisationConfig config, FreezeStore store, Confinement confinement) {
    this.config = config;
    this.store = store;
    this.confinement = confinement;
  }

  /**
   * Freezes or unfreezes a villager to match the rules. Villagers another plugin made unaware are
   * left alone.
   *
   * @param villager the villager
   */
  public void evaluate(Villager villager) {
    if (!villager.isValid()) return;
    FreezeReason current = store.reason(villager);
    if (current == null && !villager.isAware()) return;
    FreezeReason wanted = wantedReason(villager, current);
    if (wanted != null) {
      if (villager.isAware()) villager.setAware(false);
      if (wanted != current) store.setReason(villager, wanted);
    } else if (current != null) {
      villager.setAware(true);
      store.clear(villager);
    }
  }

  private @Nullable FreezeReason wantedReason(Villager villager, @Nullable FreezeReason current) {
    if (current == FreezeReason.NAME_TAG && config.isTrigger(villager.customName())) {
      return FreezeReason.NAME_TAG;
    }
    if (!config.autoFreeze() || config.exemptions().skips(villager)) return null;
    // Next to an unloaded chunk the check cannot run without loading it, so the state stays.
    if (!confinement.canCheck(villager)) return current == FreezeReason.CONFINED ? current : null;
    return confinement.isConfined(villager) ? FreezeReason.CONFINED : null;
  }

  /**
   * Freezes a villager that a player named with a trigger name tag.
   *
   * @param villager the villager, already named
   * @return true if the villager is now frozen by its name tag
   */
  public boolean freezeByNameTag(Villager villager) {
    if (!villager.isValid() || !config.isTrigger(villager.customName())) return false;
    FreezeReason current = store.reason(villager);
    if (current == null && !villager.isAware()) return false;
    store.setReason(villager, FreezeReason.NAME_TAG);
    evaluate(villager);
    return store.reason(villager) == FreezeReason.NAME_TAG;
  }

  /**
   * Turns a villager's AI back on if the module froze it, and removes the module's state from it.
   *
   * @param store where the freeze markers are kept
   * @param villager the villager
   * @return true if the villager was frozen by the module
   */
  public static boolean release(FreezeStore store, Villager villager) {
    if (store.reason(villager) == null) return false;
    villager.setAware(true);
    store.clear(villager);
    return true;
  }
}
