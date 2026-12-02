package com.nearvanilla.iceCream.modules.sit;

import org.bukkit.NamespacedKey;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;

/**
 * Stores the sit module's markers in persistent data containers.
 *
 * <ul>
 *   <li>{@code <namespace>:sit.click_disabled}: {@code BOOLEAN} on a player, present while they
 *       have turned click to sit off
 *   <li>{@code <namespace>:sit.pose_entity}: {@code BOOLEAN} on the seats and lying bodies the
 *       module spawns, so any left behind can be recognised and removed
 * </ul>
 *
 * @author 105hua
 * @version 1.0
 * @since 2026-12-01
 */
public final class SitStore {
  private final NamespacedKey clickDisabledKey;
  private final NamespacedKey poseEntityKey;

  /**
   * Creates the store.
   *
   * @param namespace the namespace of the keys, normally the plugin's
   */
  public SitStore(String namespace) {
    this.clickDisabledKey = new NamespacedKey(namespace, "sit.click_disabled");
    this.poseEntityKey = new NamespacedKey(namespace, "sit.pose_entity");
  }

  /**
   * Checks whether a player has turned click to sit off.
   *
   * @param player the player
   * @return true if clicking a block does not sit the player down
   */
  public boolean isClickDisabled(Player player) {
    return flag(player.getPersistentDataContainer(), clickDisabledKey);
  }

  /**
   * Turns click to sit off or on for a player. It is on by default.
   *
   * @param player the player
   * @param disabled true to turn it off, false to turn it back on
   */
  public void setClickDisabled(Player player, boolean disabled) {
    PersistentDataContainer pdc = player.getPersistentDataContainer();
    if (disabled) {
      pdc.set(clickDisabledKey, PersistentDataType.BOOLEAN, true);
    } else {
      pdc.remove(clickDisabledKey);
    }
  }

  /**
   * Marks an entity as a seat or lying body spawned by the module.
   *
   * @param entity the entity
   */
  public void markPoseEntity(Entity entity) {
    entity.getPersistentDataContainer().set(poseEntityKey, PersistentDataType.BOOLEAN, true);
  }

  /**
   * Checks whether an entity is a seat or lying body spawned by the module.
   *
   * @param entity the entity
   * @return true if the module spawned it
   */
  public boolean isPoseEntity(Entity entity) {
    return flag(entity.getPersistentDataContainer(), poseEntityKey);
  }

  private static boolean flag(PersistentDataContainer pdc, NamespacedKey key) {
    try {
      return pdc.getOrDefault(key, PersistentDataType.BOOLEAN, false);
    } catch (IllegalArgumentException exception) {
      // An entry of another type under the same key.
      return false;
    }
  }
}
