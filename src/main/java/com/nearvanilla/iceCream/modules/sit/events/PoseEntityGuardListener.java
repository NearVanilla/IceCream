package com.nearvanilla.iceCream.modules.sit.events;

import com.nearvanilla.iceCream.modules.sit.PoseManager;
import com.nearvanilla.iceCream.modules.sit.SitStore;
import java.util.Optional;
import java.util.UUID;
import org.bukkit.entity.Entity;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockDispenseArmorEvent;
import org.bukkit.event.entity.EntityCombustEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.entity.EntityMountEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.world.EntitiesLoadEvent;
import org.bukkit.event.world.EntitiesUnloadEvent;

/**
 * Protects the seats and lying bodies the module spawns, so they cannot be used to gain, lose or
 * duplicate items: they cannot be hurt, set on fire, clicked, given armor by a dispenser or ridden
 * by anyone else, and a body that dies anyway drops nothing. Seats and bodies left in chunks that
 * unload are removed, and any found when chunks load are left over and removed too.
 *
 * @author 105hua
 * @version 1.0
 * @since 2026-12-01
 */
public class PoseEntityGuardListener implements Listener {
  private final SitStore store;
  private final PoseManager manager;

  /**
   * Creates the listener.
   *
   * @param store recognises the module's entities
   * @param manager the poses
   */
  public PoseEntityGuardListener(SitStore store, PoseManager manager) {
    this.store = store;
    this.manager = manager;
  }

  /**
   * Stops seats and bodies being hurt.
   *
   * @param event the damage
   */
  @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
  public void onDamage(EntityDamageEvent event) {
    if (store.isPoseEntity(event.getEntity())) event.setCancelled(true);
  }

  /**
   * Stops seats and bodies catching fire.
   *
   * @param event the combustion
   */
  @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
  public void onCombust(EntityCombustEvent event) {
    if (store.isPoseEntity(event.getEntity())) event.setCancelled(true);
  }

  /**
   * Makes a body that dies anyway, such as from {@code /kill}, drop nothing, and stands its player
   * up.
   *
   * @param event the death
   */
  @EventHandler(priority = EventPriority.HIGHEST)
  public void onDeath(EntityDeathEvent event) {
    if (!store.isPoseEntity(event.getEntity())) return;
    event.getDrops().clear();
    event.setDroppedExp(0);
    manager.entityGone(event.getEntity());
  }

  /**
   * Stops players clicking bodies, which could put items on them or take items off them.
   *
   * @param event the click, including clicks at a position on the entity
   */
  @EventHandler(priority = EventPriority.LOWEST)
  public void onInteract(PlayerInteractEntityEvent event) {
    if (store.isPoseEntity(event.getRightClicked())) event.setCancelled(true);
  }

  /**
   * Stops dispensers putting armor on bodies.
   *
   * @param event the dispense
   */
  @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
  public void onDispenseArmor(BlockDispenseArmorEvent event) {
    if (store.isPoseEntity(event.getTargetEntity())) event.setCancelled(true);
  }

  /**
   * Stops anything but the owner riding a seat or body.
   *
   * @param event the mount
   */
  @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
  public void onMount(EntityMountEvent event) {
    Entity mount = event.getMount();
    if (!store.isPoseEntity(mount)) return;
    Optional<UUID> owner = manager.ownerOf(mount);
    // A seat being mounted by its player for the first time has no owner yet.
    if (owner.isEmpty() || owner.get().equals(event.getEntity().getUniqueId())) return;
    event.setCancelled(true);
  }

  /**
   * Removes seats and bodies in chunks that unload, standing their players up.
   *
   * @param event the unload
   */
  @EventHandler(priority = EventPriority.MONITOR)
  public void onEntitiesUnload(EntitiesUnloadEvent event) {
    for (Entity entity : event.getEntities()) {
      if (!store.isPoseEntity(entity)) continue;
      manager.entityGone(entity);
      entity.remove();
    }
  }

  /**
   * Removes seats and bodies left over from before a crash, which belong to nobody.
   *
   * @param event the load
   */
  @EventHandler(priority = EventPriority.MONITOR)
  public void onEntitiesLoad(EntitiesLoadEvent event) {
    for (Entity entity : event.getEntities()) {
      if (store.isPoseEntity(entity) && manager.ownerOf(entity).isEmpty()) entity.remove();
    }
  }
}
