package com.nearvanilla.iceCream.modules.villagerOptimisation.events;

import com.nearvanilla.iceCream.modules.villagerOptimisation.FreezeReason;
import com.nearvanilla.iceCream.modules.villagerOptimisation.FreezeStore;
import com.nearvanilla.iceCream.modules.villagerOptimisation.Restocker;
import com.nearvanilla.iceCream.modules.villagerOptimisation.VillagerFreezer;
import com.nearvanilla.iceCream.modules.villagerOptimisation.VillagerOptimisationConfig;
import com.nearvanilla.iceCream.modules.villagerOptimisation.VillagerOptimisationModule;
import java.util.function.Consumer;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Material;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Villager;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.world.EntitiesLoadEvent;
import org.bukkit.inventory.ItemStack;

/**
 * Freezes villagers as their chunks load and when they are named with a trigger name tag, and
 * restocks frozen villagers when a player goes to trade. Frozen villagers still level up on their
 * own, since vanilla does that outside the AI.
 *
 * @author 105hua
 * @version 1.0
 * @since 2026-12-16
 * @see VillagerOptimisationModule
 */
public class VillagerOptimisationListener implements Listener {
  private static final MiniMessage MM = MiniMessage.miniMessage();

  private final VillagerOptimisationConfig config;
  private final FreezeStore store;
  private final VillagerFreezer freezer;
  private final Restocker restocker;
  private final Consumer<Runnable> nextTick;

  /**
   * Creates the listener.
   *
   * @param config the module settings
   * @param store where the freeze markers are kept
   * @param freezer freezes and unfreezes villagers
   * @param restocker restocks frozen villagers
   * @param nextTick runs a task on the next server tick
   */
  public VillagerOptimisationListener(
      VillagerOptimisationConfig config,
      FreezeStore store,
      VillagerFreezer freezer,
      Restocker restocker,
      Consumer<Runnable> nextTick) {
    this.config = config;
    this.store = store;
    this.freezer = freezer;
    this.restocker = restocker;
    this.nextTick = nextTick;
  }

  /**
   * Checks the villagers in a chunk as it loads.
   *
   * @param event the load
   */
  @EventHandler
  public void onEntitiesLoad(EntitiesLoadEvent event) {
    for (Entity entity : event.getEntities()) {
      if (entity instanceof Villager villager) freezer.evaluate(villager);
    }
  }

  /**
   * Restocks a frozen villager before its trades open, if vanilla would have restocked it. It runs
   * last, so an interaction another plugin cancels does not use up a restock, and still before
   * vanilla opens the trades.
   *
   * @param event the interaction
   */
  @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
  public void onInteractRestock(PlayerInteractEntityEvent event) {
    if (!(event.getRightClicked() instanceof Villager villager)) return;
    if (store.reason(villager) == null) return;
    restocker.tryRestock(villager);
  }

  /**
   * Waits a tick for a name tag used on a villager, then freezes it if the name tag gave it a
   * trigger name, or checks it again if a trigger name tag had frozen it and it was renamed.
   *
   * @param event the interaction
   */
  @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
  public void onNameTag(PlayerInteractEntityEvent event) {
    if (!(event.getRightClicked() instanceof Villager villager)) return;
    Player player = event.getPlayer();
    ItemStack item = player.getInventory().getItem(event.getHand());
    if (item.getType() != Material.NAME_TAG || item.getItemMeta().customName() == null) return;
    boolean trigger =
        player.hasPermission(VillagerOptimisationModule.NAME_TAG_PERMISSION)
            && config.isTrigger(item.getItemMeta().customName());
    boolean nameTagged = store.reason(villager) == FreezeReason.NAME_TAG;
    if (!trigger && !nameTagged) return;
    // Vanilla names the villager after this event, so check the name it was given next tick.
    nextTick.accept(() -> afterNaming(player, villager, trigger, nameTagged));
  }

  private void afterNaming(Player player, Villager villager, boolean trigger, boolean nameTagged) {
    if (!villager.isValid()) return;
    if (trigger && freezer.freezeByNameTag(villager)) {
      if (!nameTagged) actionBar(player, config.messages().frozen());
      return;
    }
    if (!nameTagged) return;
    freezer.evaluate(villager);
    if (villager.isAware()) actionBar(player, config.messages().unfrozen());
  }

  private static void actionBar(Player player, String message) {
    if (message.isEmpty()) return;
    player.sendActionBar(MM.deserialize(message));
  }
}
