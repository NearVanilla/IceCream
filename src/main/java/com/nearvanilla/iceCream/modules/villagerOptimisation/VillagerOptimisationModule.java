package com.nearvanilla.iceCream.modules.villagerOptimisation;

import com.nearvanilla.iceCream.IceCream;
import com.nearvanilla.iceCream.modules.Module;
import com.nearvanilla.iceCream.modules.villagerOptimisation.commands.VillagerOptimisationCommand;
import com.nearvanilla.iceCream.modules.villagerOptimisation.events.ReleaseListener;
import com.nearvanilla.iceCream.modules.villagerOptimisation.events.VillagerOptimisationListener;
import java.util.logging.Level;
import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.entity.Villager;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.bukkit.permissions.Permission;
import org.bukkit.permissions.PermissionDefault;
import org.bukkit.scheduler.BukkitTask;

/**
 * Cuts the server time spent on villager AI by turning it off for villagers that cannot leave a 1x1
 * space, such as trading hall villagers, and for villagers players name with a trigger name tag.
 * Frozen villagers still trade, restock and level up.
 *
 * <p>When the module is turned off in the config, it instead turns the AI back on for the villagers
 * it froze, as they load.
 *
 * @author 105hua
 * @version 1.0
 * @since 2026-12-16
 * @see VillagerFreezer
 * @see VillagerOptimisationListener
 */
public class VillagerOptimisationModule implements Module {
  /** Needed to freeze villagers with a name tag. Everyone has it by default. */
  public static final String NAME_TAG_PERMISSION = "icecream.modules.villageroptimisation.nametag";

  private static final int TICKS_PER_SECOND = 20;

  private boolean enabled;
  private VillagerOptimisationConfig config;
  private FreezeStore store;
  private VillagerFreezer freezer;
  private Listener listener;
  private BukkitTask scanTask;

  @Override
  public boolean shouldEnable() {
    return IceCream.config.getBoolean("modules.villageroptimisation.enabled", false);
  }

  @Override
  public boolean isEnabled() {
    return enabled;
  }

  @Override
  public void registerCommands() {
    IceCream.annotationParser.parse(new VillagerOptimisationCommand(config.messages(), store));
  }

  @Override
  public void registerEvents() {
    listener =
        new VillagerOptimisationListener(
            config,
            store,
            freezer,
            new Restocker(config.restock(), store, Workstations.pointsOfInterest()),
            task -> Bukkit.getScheduler().runTask(IceCream.instance, task));
    IceCream.instance.getServer().getPluginManager().registerEvents(listener, IceCream.instance);
  }

  @Override
  public void register() {
    if (enabled) return;
    store = new FreezeStore(IceCream.instance.namespace());
    if (!shouldEnable()) {
      releaseFrozenVillagers();
      IceCream.logger.info(
          "Villager Optimisation module is disabled. Villagers it froze get their AI back as they"
              + " load.");
      return;
    }
    try {
      config = VillagerOptimisationConfig.load();
      freezer = new VillagerFreezer(config, store, new Confinement(Terrain.collisionShapes()));
      registerPermission();
      registerCommands();
      registerEvents();
      long interval = (long) config.scanIntervalSeconds() * TICKS_PER_SECOND;
      scanTask =
          Bukkit.getScheduler().runTaskTimer(IceCream.instance, this::scan, interval, interval);
      enabled = true;
      IceCream.logger.info("Villager Optimisation module has been enabled.");
    } catch (Exception exception) {
      IceCream.logger.log(
          Level.SEVERE, "Failed to register Villager Optimisation module.", exception);
      unregister();
    }
  }

  /** Checks every loaded villager in every world. */
  private void scan() {
    for (World world : Bukkit.getWorlds()) {
      for (Villager villager : world.getEntitiesByClass(Villager.class)) {
        freezer.evaluate(villager);
      }
    }
  }

  /** Unfreezes the loaded villagers the module froze, and the rest as their chunks load. */
  private void releaseFrozenVillagers() {
    int released = 0;
    for (World world : Bukkit.getWorlds()) {
      for (Villager villager : world.getEntitiesByClass(Villager.class)) {
        if (VillagerFreezer.release(store, villager)) released++;
      }
    }
    if (released > 0) {
      IceCream.logger.info("Turned the AI back on for " + released + " frozen villagers.");
    }
    listener = new ReleaseListener(store);
    IceCream.instance.getServer().getPluginManager().registerEvents(listener, IceCream.instance);
  }

  /**
   * Registers {@link #NAME_TAG_PERMISSION} so that every player has it by default. It is registered
   * in code because plugin.yml declares no permissions. Without this, Bukkit would only grant the
   * unknown permission to operators.
   */
  public static void registerPermission() {
    if (Bukkit.getPluginManager().getPermission(NAME_TAG_PERMISSION) != null) return;
    Bukkit.getPluginManager()
        .addPermission(
            new Permission(
                NAME_TAG_PERMISSION,
                "Turn a villager's AI off with a name tag.",
                PermissionDefault.TRUE));
  }

  /**
   * Stops the scan and unregisters the listener. Frozen villagers stay frozen, so they are still
   * frozen when the server starts again.
   */
  public void unregister() {
    if (scanTask != null) {
      scanTask.cancel();
      scanTask = null;
    }
    if (listener != null) {
      HandlerList.unregisterAll(listener);
      listener = null;
    }
    enabled = false;
  }
}
