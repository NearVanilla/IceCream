package com.nearvanilla.iceCream.modules.villagerOptimisation;

import org.bukkit.NamespacedKey;
import org.bukkit.entity.Villager;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.jspecify.annotations.Nullable;

/**
 * Keeps the module's state on each villager in its persistent data container: why the module froze
 * it, and how often it has restocked while frozen. A villager with no reason was not frozen by the
 * module, so the module never unfreezes it.
 *
 * @author 105hua
 * @version 1.0
 * @since 2026-12-16
 */
public final class FreezeStore {
  private final NamespacedKey reasonKey;
  private final NamespacedKey restocksKey;
  private final NamespacedKey restockDayKey;
  private final NamespacedKey lastRestockKey;

  /**
   * Creates a store writing keys under a namespace.
   *
   * @param namespace the plugin's key namespace
   */
  public FreezeStore(String namespace) {
    reasonKey = new NamespacedKey(namespace, "villager_frozen");
    restocksKey = new NamespacedKey(namespace, "villager_restocks_today");
    restockDayKey = new NamespacedKey(namespace, "villager_restock_day");
    lastRestockKey = new NamespacedKey(namespace, "villager_last_restock");
  }

  /**
   * Gets why the module froze a villager. A value the module does not know, such as one from a
   * newer version, reads as {@link FreezeReason#CONFINED} so the villager can still be unfrozen.
   *
   * @param villager the villager
   * @return the reason, or {@code null} if the module did not freeze it
   */
  public @Nullable FreezeReason reason(Villager villager) {
    String value = villager.getPersistentDataContainer().get(reasonKey, PersistentDataType.STRING);
    if (value == null) return null;
    try {
      return FreezeReason.valueOf(value);
    } catch (IllegalArgumentException exception) {
      return FreezeReason.CONFINED;
    }
  }

  /**
   * Marks a villager as frozen by the module.
   *
   * @param villager the villager
   * @param reason why it is frozen
   */
  public void setReason(Villager villager, FreezeReason reason) {
    villager.getPersistentDataContainer().set(reasonKey, PersistentDataType.STRING, reason.name());
  }

  /**
   * Removes all of the module's state from a villager.
   *
   * @param villager the villager
   */
  public void clear(Villager villager) {
    PersistentDataContainer container = villager.getPersistentDataContainer();
    container.remove(reasonKey);
    container.remove(restocksKey);
    container.remove(restockDayKey);
    container.remove(lastRestockKey);
  }

  /**
   * Gets how often a villager has restocked while frozen.
   *
   * @param villager the villager
   * @return the restock state, or {@link RestockState#NONE}
   */
  public RestockState restockState(Villager villager) {
    PersistentDataContainer container = villager.getPersistentDataContainer();
    Long day = container.get(restockDayKey, PersistentDataType.LONG);
    if (day == null) return RestockState.NONE;
    return new RestockState(
        container.getOrDefault(restocksKey, PersistentDataType.INTEGER, 0),
        day,
        container.getOrDefault(lastRestockKey, PersistentDataType.LONG, 0L));
  }

  /**
   * Stores how often a villager has restocked while frozen.
   *
   * @param villager the villager
   * @param state the restock state
   */
  public void setRestockState(Villager villager, RestockState state) {
    PersistentDataContainer container = villager.getPersistentDataContainer();
    container.set(restocksKey, PersistentDataType.INTEGER, state.restocksToday());
    container.set(restockDayKey, PersistentDataType.LONG, state.day());
    container.set(lastRestockKey, PersistentDataType.LONG, state.lastRestockGameTime());
  }
}
