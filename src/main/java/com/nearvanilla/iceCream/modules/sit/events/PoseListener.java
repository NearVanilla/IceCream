package com.nearvanilla.iceCream.modules.sit.events;

import com.nearvanilla.iceCream.modules.sit.PoseManager;
import com.nearvanilla.iceCream.modules.sit.PoseManager.Kind;
import io.papermc.paper.event.entity.EntityEquipmentChangedEvent;
import io.papermc.paper.event.player.PlayerTrackEntityEvent;
import java.util.Optional;
import org.bukkit.block.Block;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockExplodeEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.entity.EntityDismountEvent;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.event.player.PlayerToggleSneakEvent;
import org.bukkit.plugin.Plugin;

/**
 * Stands players up when they get off their seat, leave, die, teleport or lose their seat block,
 * moves a crawler's barrier as they move, and keeps a lying player's equipment hidden. A lying
 * player is also shown their mannequin with empty hands, so they do not see their held item twice.
 *
 * @author 105hua
 * @version 1.0
 * @since 2026-12-01
 */
public class PoseListener implements Listener {
  private final Plugin plugin;
  private final PoseManager manager;

  /**
   * Creates the listener.
   *
   * @param plugin the plugin, for running tasks on the next tick
   * @param manager the poses
   */
  public PoseListener(Plugin plugin, PoseManager manager) {
    this.plugin = plugin;
    this.manager = manager;
  }

  /**
   * Removes the seat of a player who got off it, such as by sneaking.
   *
   * @param event the dismount
   */
  @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
  public void onDismount(EntityDismountEvent event) {
    if (event.getEntity() instanceof Player player) {
      manager.dismounted(player, event.getDismounted());
    }
  }

  /**
   * Stands a leaving player up, so they log back in on their feet rather than inside their seat
   * block.
   *
   * @param event the quit
   */
  @EventHandler(priority = EventPriority.MONITOR)
  public void onQuit(PlayerQuitEvent event) {
    manager.stand(event.getPlayer(), true);
  }

  /**
   * Stands a dying player up.
   *
   * @param event the death
   */
  @EventHandler(priority = EventPriority.MONITOR)
  public void onDeath(EntityDeathEvent event) {
    if (event.getEntity() instanceof Player player) manager.stand(player, false);
  }

  /**
   * Stands up a player who is teleported, without moving them back.
   *
   * @param event the teleport
   */
  @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
  public void onTeleport(PlayerTeleportEvent event) {
    manager.stand(event.getPlayer(), false);
  }

  /**
   * Stops a crawler crawling when they sneak.
   *
   * @param event the sneak
   */
  @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
  public void onSneak(PlayerToggleSneakEvent event) {
    Player player = event.getPlayer();
    if (event.isSneaking() && manager.poseOf(player).equals(Optional.of(Kind.CRAWL))) {
      manager.stand(player, false);
    }
  }

  /**
   * Moves a crawler's barrier when they move under another block.
   *
   * @param event the move
   */
  @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
  public void onMove(PlayerMoveEvent event) {
    manager.updateCrawl(event.getPlayer(), event.getTo());
  }

  /**
   * Stands up whoever sits on a block that is broken.
   *
   * @param event the break
   */
  @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
  public void onBlockBreak(BlockBreakEvent event) {
    manager.blockRemoved(event.getBlock());
  }

  /**
   * Stands up whoever sits on blocks a block explosion destroys.
   *
   * @param event the explosion
   */
  @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
  public void onBlockExplode(BlockExplodeEvent event) {
    for (Block block : event.blockList()) manager.blockRemoved(block);
  }

  /**
   * Stands up whoever sits on blocks an entity explosion, such as a creeper, destroys.
   *
   * @param event the explosion
   */
  @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
  public void onEntityExplode(EntityExplodeEvent event) {
    for (Block block : event.blockList()) manager.blockRemoved(block);
  }

  /**
   * Hides a lying player's equipment from a player who has just started seeing them, and empties
   * the hands of a lying player's mannequin when that player starts seeing it. The game sends the
   * real equipment as it starts tracking, so it is hidden on the next tick.
   *
   * @param event the tracking
   */
  @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
  public void onTrack(PlayerTrackEntityEvent event) {
    Player viewer = event.getPlayer();
    if (event.getEntity() instanceof Player lying) {
      if (manager.bodyOf(lying).isEmpty()) return;
      runNextTick(
          () -> manager.bodyOf(lying).ifPresent(body -> body.hideEquipmentFrom(viewer, lying)));
    } else if (isBodyOf(viewer, event.getEntity())) {
      hideHandsNextTick(viewer, event.getEntity());
    }
  }

  /**
   * Dresses a lying player's mannequin in their new equipment and hides it on them again, and
   * empties the mannequin's hands again for that player when its equipment changes. The game sends
   * the change to everyone after this event, so it is handled on the next tick.
   *
   * @param event the change
   */
  @EventHandler(priority = EventPriority.MONITOR)
  public void onEquipmentChange(EntityEquipmentChangedEvent event) {
    Entity entity = event.getEntity();
    if (entity instanceof Player lying) {
      if (manager.bodyOf(lying).isEmpty()) return;
      runNextTick(
          () ->
              manager
                  .bodyOf(lying)
                  .ifPresent(
                      body -> {
                        body.copyEquipment(lying);
                        body.hideEquipment(lying);
                      }));
      return;
    }
    manager
        .ownerOf(entity)
        .map(plugin.getServer()::getPlayer)
        .filter(owner -> isBodyOf(owner, entity))
        .ifPresent(owner -> hideHandsNextTick(owner, entity));
  }

  /** Checks whether an entity is a player's lying body. */
  private boolean isBodyOf(Player player, Entity entity) {
    return manager.bodyOf(player).filter(body -> body.is(entity)).isPresent();
  }

  /**
   * Empties the hands of a lying player's mannequin for that player on the next tick, if they are
   * still lying on it then.
   */
  private void hideHandsNextTick(Player player, Entity mannequin) {
    runNextTick(
        () -> {
          if (!player.isOnline()) return;
          manager
              .bodyOf(player)
              .filter(body -> body.is(mannequin))
              .ifPresent(body -> body.hideHandsFrom(player));
        });
  }

  private void runNextTick(Runnable task) {
    plugin.getServer().getScheduler().runTask(plugin, task);
  }
}
