package com.nearvanilla.iceCream.modules.sit;

import com.nearvanilla.iceCream.IceCream;
import com.nearvanilla.iceCream.modules.Module;
import com.nearvanilla.iceCream.modules.sit.SeatSurface.BlockShapes;
import com.nearvanilla.iceCream.modules.sit.commands.SitCommand;
import com.nearvanilla.iceCream.modules.sit.events.ClickToSitListener;
import com.nearvanilla.iceCream.modules.sit.events.PoseEntityGuardListener;
import com.nearvanilla.iceCream.modules.sit.events.PoseListener;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Level;
import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.entity.Entity;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.bukkit.plugin.PluginManager;
import org.bukkit.scheduler.BukkitTask;

/**
 * Lets players sit on stairs, slabs, carpets and snow by clicking them, and sit, lie down or crawl
 * anywhere with {@code /sit}, {@code /lay} and {@code /crawl}.
 *
 * @author 105hua
 * @version 1.0
 * @since 2026-12-01
 * @see PoseManager
 * @see SitCommand
 * @see ClickToSitListener
 * @see PoseListener
 * @see PoseEntityGuardListener
 */
public class SitModule implements Module {
  /** How often, in ticks, seats are checked for changed blocks and crawlers for flying. */
  private static final long CHECK_INTERVAL_TICKS = 10L;

  private boolean enabled;
  private SitConfig config;
  private SitStore store;
  private PoseManager manager;
  private final List<Listener> listeners = new ArrayList<>();
  private BukkitTask task;
  private BukkitTask handsTask;

  @Override
  public boolean shouldEnable() {
    return IceCream.config.getBoolean("modules.sit.enabled", false);
  }

  @Override
  public boolean isEnabled() {
    return enabled;
  }

  @Override
  public void registerCommands() {
    IceCream.annotationParser.parse(new SitCommand(config, store, manager, BlockShapes.SERVER));
  }

  @Override
  public void registerEvents() {
    listeners.add(new ClickToSitListener(config, store, manager, BlockShapes.SERVER));
    listeners.add(new PoseListener(IceCream.instance, manager));
    listeners.add(new PoseEntityGuardListener(store, manager));
    PluginManager plugins = IceCream.instance.getServer().getPluginManager();
    for (Listener listener : listeners) plugins.registerEvents(listener, IceCream.instance);
  }

  @Override
  public void register() {
    if (enabled) return;
    if (!shouldEnable()) {
      IceCream.logger.info("Sit module is disabled.");
      return;
    }
    try {
      config = SitConfig.load();
      store = new SitStore(IceCream.instance.namespace());
      manager =
          new PoseManager(
              IceCream.instance,
              store,
              BlockShapes.SERVER,
              PoseManager.SERVER_ROOM,
              LayBody.COPY_SKIN);
      removeLeftovers();
      registerCommands();
      registerEvents();
      task =
          Bukkit.getScheduler()
              .runTaskTimer(
                  IceCream.instance, manager::tick, CHECK_INTERVAL_TICKS, CHECK_INTERVAL_TICKS);
      handsTask =
          Bukkit.getScheduler().runTaskTimer(IceCream.instance, manager::hideLyingHands, 1, 1);
      enabled = true;
      IceCream.logger.info("Sit module has been enabled.");
    } catch (Exception exception) {
      IceCream.logger.log(Level.SEVERE, "Failed to register Sit module.", exception);
      unregister();
    }
  }

  /** Removes seats and bodies already in loaded chunks, which nobody is using. */
  private void removeLeftovers() {
    for (World world : Bukkit.getWorlds()) {
      for (Entity entity : world.getEntities()) {
        if (store.isPoseEntity(entity)) entity.remove();
      }
    }
  }

  /** Stands everyone up, removes every seat and body, and stops the listeners and checks. */
  public void unregister() {
    if (task != null) {
      task.cancel();
      task = null;
    }
    if (handsTask != null) {
      handsTask.cancel();
      handsTask = null;
    }
    for (Listener listener : listeners) HandlerList.unregisterAll(listener);
    listeners.clear();
    if (manager != null) manager.standAll();
    enabled = false;
  }
}
