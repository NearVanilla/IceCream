package com.nearvanilla.iceCream.modules.villagerOptimisation.events;

import com.nearvanilla.iceCream.modules.villagerOptimisation.FreezeStore;
import com.nearvanilla.iceCream.modules.villagerOptimisation.VillagerFreezer;
import com.nearvanilla.iceCream.modules.villagerOptimisation.VillagerOptimisationModule;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Villager;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.world.EntitiesLoadEvent;

/**
 * Turns the AI back on for villagers the module froze, as their chunks load, while the module is
 * turned off. Frozen villagers stay frozen in their saved data, so without this, turning the module
 * off would leave them frozen for good.
 *
 * @author 105hua
 * @version 1.0
 * @since 2026-12-16
 * @see VillagerOptimisationModule
 */
public class ReleaseListener implements Listener {
  private final FreezeStore store;

  /**
   * Creates the listener.
   *
   * @param store where the freeze markers are kept
   */
  public ReleaseListener(FreezeStore store) {
    this.store = store;
  }

  /**
   * Unfreezes the villagers the module froze in a chunk as it loads.
   *
   * @param event the load
   */
  @EventHandler
  public void onEntitiesLoad(EntitiesLoadEvent event) {
    for (Entity entity : event.getEntities()) {
      if (entity instanceof Villager villager) VillagerFreezer.release(store, villager);
    }
  }
}
