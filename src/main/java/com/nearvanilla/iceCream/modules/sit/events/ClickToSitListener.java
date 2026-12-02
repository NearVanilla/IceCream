package com.nearvanilla.iceCream.modules.sit.events;

import com.nearvanilla.iceCream.modules.sit.PoseManager;
import com.nearvanilla.iceCream.modules.sit.PoseResult;
import com.nearvanilla.iceCream.modules.sit.SeatSurface;
import com.nearvanilla.iceCream.modules.sit.SeatSurface.BlockShapes;
import com.nearvanilla.iceCream.modules.sit.SitConfig;
import com.nearvanilla.iceCream.modules.sit.SitMessages;
import com.nearvanilla.iceCream.modules.sit.SitStore;
import java.util.Optional;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;

/**
 * Sits a player down when they right-click a sittable block, such as stairs or a slab, with an
 * empty hand.
 *
 * @author 105hua
 * @version 1.0
 * @since 2026-12-01
 */
public class ClickToSitListener implements Listener {
  /** The permission players need to sit by clicking a block. */
  public static final String PERMISSION = "icecream.modules.sit.click";

  private final SitConfig config;
  private final SitStore store;
  private final PoseManager manager;
  private final BlockShapes shapes;

  /**
   * Creates the listener.
   *
   * @param config the module settings
   * @param store reads whether players turned click to sit off
   * @param manager sits players down
   * @param shapes reads block collision shapes
   */
  public ClickToSitListener(
      SitConfig config, SitStore store, PoseManager manager, BlockShapes shapes) {
    this.config = config;
    this.store = store;
    this.manager = manager;
    this.shapes = shapes;
  }

  /**
   * Sits the player down on the clicked block if it is sittable. Clicks another plugin has denied,
   * such as in someone else's claim, are left alone.
   *
   * @param event the interaction
   */
  @EventHandler(priority = EventPriority.HIGH)
  public void onInteract(PlayerInteractEvent event) {
    if (event.getAction() != Action.RIGHT_CLICK_BLOCK) return;
    if (event.getHand() != EquipmentSlot.HAND) return;
    if (event.useInteractedBlock() == Event.Result.DENY) return;
    Block block = event.getClickedBlock();
    Player player = event.getPlayer();
    if (block == null || !wantsToSit(player)) return;
    if (!SeatSurface.isClickSittable(block, config)) return;
    Optional<SeatSurface> surface = SeatSurface.forClicked(block, shapes);
    if (surface.isEmpty()) return;

    PoseResult result = manager.sit(player, surface.get());
    if (result == PoseResult.DONE) {
      event.setUseInteractedBlock(Event.Result.DENY);
      event.setUseItemInHand(Event.Result.DENY);
    } else {
      player.sendMessage(SitMessages.refused(result));
    }
  }

  /**
   * Checks the player clicked to sit rather than to do something else: click to sit is on, they are
   * allowed to, they are not sneaking or already posed, their main hand is empty and their off hand
   * does not hold a block they would place.
   */
  private boolean wantsToSit(Player player) {
    if (!config.clickToSit() || player.isSneaking()) return false;
    if (!player.getInventory().getItemInMainHand().isEmpty()) return false;
    ItemStack offHand = player.getInventory().getItemInOffHand();
    if (!offHand.isEmpty() && offHand.getType().isBlock()) return false;
    if (manager.poseOf(player).isPresent()) return false;
    return player.hasPermission(PERMISSION) && !store.isClickDisabled(player);
  }
}
