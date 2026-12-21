package com.nearvanilla.iceCream.modules.spectator;

import com.nearvanilla.iceCream.IceCream;
import com.nearvanilla.iceCream.modules.Module;
import com.nearvanilla.iceCream.modules.integrations.CarbonChatIntegration;
import com.nearvanilla.iceCream.modules.integrations.DiscordSRVIntegration;
import com.nearvanilla.iceCream.modules.integrations.SquaremapIntegration;
import com.nearvanilla.iceCream.modules.spectator.commands.SpectatorCommand;
import com.nearvanilla.iceCream.modules.spectator.events.AutoSpectatorListener;
import com.nearvanilla.iceCream.modules.spectator.events.SpectatorAdvancementCriterionGrantEvent;
import com.nearvanilla.iceCream.modules.spectator.events.SpectatorPlayerAdvancementDoneEvent;
import com.nearvanilla.iceCream.modules.spectator.events.SpectatorPlayerJoinEvent;
import com.nearvanilla.iceCream.modules.spectator.events.SpectatorPlayerQuitEvent;
import com.nearvanilla.iceCream.modules.spectator.events.SpectatorPlayerRegisterChannelEvent;
import com.nearvanilla.iceCream.modules.spectator.events.SpectatorPrivateMessageCommandEvent;
import com.nearvanilla.iceCream.modules.spectator.events.SpectatorTabCompleteEvent;
import org.bukkit.NamespacedKey;

/**
 * SpectatorModule provides spectator mode functionality for staff members. When in spectator mode,
 * players are set to SPECTATOR gamemode with night vision, hidden from other players, removed from
 * squaremap, and DiscordSRV broadcasts fake leave/join messages. Night vision is removed on exit.
 *
 * @author 105hua
 * @version 1.0
 * @since 2026-03-18
 * @see Module
 */
public class SpectatorModule implements Module {
  protected boolean isEnabled = false;
  public static NamespacedKey SPECTATOR_TOGGLE_KEY;
  public static NamespacedKey PREVIOUS_GAMEMODE_KEY;
  public static NamespacedKey MAP_WAS_HIDDEN_KEY;
  public static NamespacedKey PREVIOUS_LOCATION_KEY;
  public static NamespacedKey HIDDEN_SINCE_KEY;
  public static NamespacedKey AUTO_SPECTATOR_KEY;
  public static NamespacedKey LAST_QUIT_KEY;

  private DiscordSRVIntegration discordSRV;
  private CarbonChatIntegration carbonChat;

  private static void initKeys() {
    if (SPECTATOR_TOGGLE_KEY != null) return;

    SPECTATOR_TOGGLE_KEY = new NamespacedKey(IceCream.instance, "spectator.enabled");
    PREVIOUS_GAMEMODE_KEY = new NamespacedKey(IceCream.instance, "spectator.previous_gamemode");
    MAP_WAS_HIDDEN_KEY =
        new NamespacedKey(IceCream.instance, "spectator.dynmap_hidden_before_spectator");
    PREVIOUS_LOCATION_KEY = new NamespacedKey(IceCream.instance, "spectator.previous_location");
    HIDDEN_SINCE_KEY = new NamespacedKey(IceCream.instance, "spectator.hidden_since");
    AUTO_SPECTATOR_KEY = new NamespacedKey(IceCream.instance, "spectator.auto_enabled");
    LAST_QUIT_KEY = new NamespacedKey(IceCream.instance, "spectator.last_quit");
  }

  @Override
  public boolean shouldEnable() {
    return IceCream.config.getBoolean("modules.spectator.enabled", false);
  }

  @Override
  public boolean isEnabled() {
    return isEnabled;
  }

  @Override
  public void registerCommands() {
    IceCream.annotationParser.parse(new SpectatorCommand());
  }

  @Override
  public void registerEvents() {
    IceCream.instance
        .getServer()
        .getPluginManager()
        .registerEvents(new SpectatorPlayerJoinEvent(), IceCream.instance);
    IceCream.instance
        .getServer()
        .getPluginManager()
        .registerEvents(new SpectatorPlayerQuitEvent(), IceCream.instance);
    IceCream.instance
        .getServer()
        .getPluginManager()
        .registerEvents(new SpectatorPlayerRegisterChannelEvent(), IceCream.instance);
    IceCream.instance
        .getServer()
        .getPluginManager()
        .registerEvents(new SpectatorAdvancementCriterionGrantEvent(), IceCream.instance);
    IceCream.instance
        .getServer()
        .getPluginManager()
        .registerEvents(new SpectatorPlayerAdvancementDoneEvent(), IceCream.instance);
    IceCream.instance
        .getServer()
        .getPluginManager()
        .registerEvents(new SpectatorPrivateMessageCommandEvent(), IceCream.instance);
    IceCream.instance
        .getServer()
        .getPluginManager()
        .registerEvents(new SpectatorTabCompleteEvent(), IceCream.instance);
    IceCream.instance
        .getServer()
        .getPluginManager()
        .registerEvents(new AutoSpectatorListener(), IceCream.instance);
  }

  @Override
  public void register() {
    initKeys();
    if (shouldEnable()) {
      try {
        SquaremapIntegration.init();

        discordSRV = new DiscordSRVIntegration();
        discordSRV.init("modules.spectator.messages");

        carbonChat = new CarbonChatIntegration();
        carbonChat.init(
            "modules.spectator", SpectatorUtils::isInSpectatorMode, "in spectator mode");

        // Load SpectatorUtils config before wiring up listeners that depend on its statics.
        SpectatorUtils.init(discordSRV, carbonChat);

        carbonChat.initPrivateMessage(
            SpectatorUtils::isInSpectatorMode,
            SpectatorUtils::canBypassPrivateMessage,
            SpectatorUtils.getPrivateMessageOfflineMessage());

        AutoSpectator.init();

        registerCommands();
        registerEvents();

        isEnabled = true;
      } catch (Exception e) {
        IceCream.logger.severe("Failed to register Spectator module: " + e.getMessage());
        return;
      }
      IceCream.logger.info("Spectator module has been enabled.");
    } else {
      IceCream.logger.info("Spectator module is disabled.");
    }
  }

  /** Cleans up the spectator module. Should be called during plugin shutdown. */
  public void unregister() {
    if (!isEnabled) return;

    // Paper disables plugins before it removes players, so the quit listener never sees a shutdown.
    AutoSpectator.recordQuitForOnlinePlayers(System.currentTimeMillis());
    SpectatorUtils.cleanup();
  }
}
