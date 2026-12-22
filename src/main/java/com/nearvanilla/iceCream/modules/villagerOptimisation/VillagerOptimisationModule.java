package com.nearvanilla.iceCream.modules.villagerOptimisation;

import com.nearvanilla.iceCream.IceCream;
import com.nearvanilla.iceCream.modules.Module;
import com.nearvanilla.iceCream.modules.villagerOptimisation.commands.VillagerOptimisationCommand;
import com.nearvanilla.iceCream.modules.villagerOptimisation.events.ReleaseListener;
import com.nearvanilla.iceCream.modules.villagerOptimisation.events.VillagerOptimisationListener;
import java.io.File;
import java.io.IOException;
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
 * <p>When the module is off, whether in the config or with {@code /villageroptimisation disable},
 * it instead turns the AI back on for the villagers it froze, as they load. Its commands are
 * registered either way, so staff can turn it on and off without a restart.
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
  private Restocker restocker;
  private Listener listener;
  private BukkitTask scanTask;

  @Override
  public boolean shouldEnable() {
    return IceCream.config.getBoolean(VillagerOptimisationConfig.ENABLED_PATH, false);
  }

  @Override
  public boolean isEnabled() {
    return enabled;
  }

  @Override
  public void registerCommands() {
    IceCream.annotationParser.parse(
        new VillagerOptimisationCommand(config.messages(), store, this));
  }

  @Override
  public void registerEvents() {
    listener =
        new VillagerOptimisationListener(
            config,
            store,
            freezer,
            restocker,
            task -> Bukkit.getScheduler().runTask(IceCream.instance, task));
    IceCream.instance.getServer().getPluginManager().registerEvents(listener, IceCream.instance);
  }

  @Override
  public void register() {
    if (store != null) return;
    try {
      store = new FreezeStore(IceCream.instance.namespace());
      config = VillagerOptimisationConfig.load();
      registerPermission();
      registerCommands();
    } catch (Exception exception) {
      IceCream.logger.log(
          Level.SEVERE, "Failed to register Villager Optimisation module.", exception);
      return;
    }
    if (shouldEnable()) {
      if (start()) IceCream.logger.info("Villager Optimisation module has been enabled.");
      return;
    }
    releaseFrozenVillagers();
    IceCream.logger.info(
        "Villager Optimisation module is disabled. Villagers it froze get their AI back as they"
            + " load.");
  }

  /**
   * Turns the module off until it is turned on again: stops freezing villagers and turns the AI
   * back on for every villager it froze, the loaded ones now and the rest as their chunks load.
   *
   * @return how many loaded villagers got their AI back
   */
  public int disable() {
    stop();
    return releaseFrozenVillagers();
  }

  /**
   * Turns the module on again after {@link #disable()} or when the config had it off.
   *
   * @return true if the module is now on
   */
  public boolean enable() {
    if (enabled) return true;
    stop();
    return start();
  }

  /**
   * Saves whether the module is on to config.yml, so the choice lasts after a restart.
   *
   * @param value whether the module is on
   * @return true if the file was written
   */
  public boolean saveEnabled(boolean value) {
    IceCream.config.set(VillagerOptimisationConfig.ENABLED_PATH, value);
    try {
      IceCream.config.save(new File(IceCream.instance.getDataFolder(), "config.yml"));
      return true;
    } catch (IOException exception) {
      IceCream.logger.log(
          Level.SEVERE,
          "Could not save the Villager Optimisation setting to config.yml.",
          exception);
      return false;
    }
  }

  private boolean start() {
    try {
      freezer = new VillagerFreezer(config, store, new Confinement(Terrain.collisionShapes()));
      restocker = new Restocker(config.restock(), store, Workstations.pointsOfInterest());
      registerEvents();
      long interval = (long) config.scanIntervalSeconds() * TICKS_PER_SECOND;
      scanTask =
          Bukkit.getScheduler().runTaskTimer(IceCream.instance, this::scan, interval, interval);
      enabled = true;
      return true;
    } catch (Exception exception) {
      IceCream.logger.log(Level.SEVERE, "Failed to start Villager Optimisation module.", exception);
      stop();
      return false;
    }
  }

  /**
   * Checks every loaded villager in every world, and lowers the prices of frozen villagers' unused
   * trades when a new day starts.
   */
  private void scan() {
    for (World world : Bukkit.getWorlds()) {
      for (Villager villager : world.getEntitiesByClass(Villager.class)) {
        freezer.evaluate(villager);
        if (store.reason(villager) != null) restocker.catchUpDemand(villager);
      }
    }
  }

  /**
   * Unfreezes the loaded villagers the module froze, and the rest as their chunks load.
   *
   * @return how many loaded villagers were unfrozen
   */
  private int releaseFrozenVillagers() {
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
    return released;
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
    stop();
  }

  private void stop() {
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
