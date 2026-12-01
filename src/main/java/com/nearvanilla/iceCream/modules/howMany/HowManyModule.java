package com.nearvanilla.iceCream.modules.howMany;

import com.nearvanilla.iceCream.IceCream;
import com.nearvanilla.iceCream.modules.Module;
import com.nearvanilla.iceCream.modules.howMany.commands.HowManyCommand;
import java.util.logging.Level;

/**
 * Adds {@code /howmany <entity> [distance]}, which counts the entities of a type near the player
 * running it, to help staff find lag hotspots.
 *
 * @author 105hua
 * @version 1.0
 * @since 2026-12-01
 * @see HowManyCommand
 * @see EntityCounter
 */
public class HowManyModule implements Module {
  private boolean enabled;

  @Override
  public boolean shouldEnable() {
    return IceCream.config.getBoolean("modules.howmany.enabled", false);
  }

  @Override
  public boolean isEnabled() {
    return enabled;
  }

  @Override
  public void registerCommands() {
    HowManyCommand.registerParsers(IceCream.commandManager);
    IceCream.annotationParser.parse(new HowManyCommand(HowManyConfig.load()));
  }

  @Override
  public void registerEvents() {
    // No events
  }

  @Override
  public void register() {
    if (enabled) return;
    if (!shouldEnable()) {
      IceCream.logger.info("How Many module is disabled.");
      return;
    }
    try {
      registerCommands();
      registerEvents();
      enabled = true;
      IceCream.logger.info("How Many module has been enabled.");
    } catch (Exception exception) {
      IceCream.logger.log(Level.SEVERE, "Failed to register How Many module.", exception);
    }
  }
}
