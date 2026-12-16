package com.nearvanilla.iceCream.modules.villagerOptimisation.commands;

import com.nearvanilla.iceCream.IceCream;
import com.nearvanilla.iceCream.modules.villagerOptimisation.FreezeReason;
import com.nearvanilla.iceCream.modules.villagerOptimisation.FreezeStore;
import com.nearvanilla.iceCream.modules.villagerOptimisation.VillagerOptimisationConfig;
import com.nearvanilla.iceCream.modules.villagerOptimisation.VillagerOptimisationModule;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import java.util.Collection;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.entity.Villager;
import org.incendo.cloud.annotations.Command;
import org.incendo.cloud.annotations.CommandDescription;
import org.incendo.cloud.annotations.Permission;

/**
 * Adds {@code /villageroptimisation stats}, which counts the loaded villagers in each world and how
 * many the module has frozen, so staff can measure the module next to a profiler, and {@code
 * /villageroptimisation disable} and {@code enable}, which turn the module off and on without a
 * restart, for when it causes problems.
 *
 * @author 105hua
 * @version 1.0
 * @since 2026-12-16
 */
@SuppressWarnings("unused")
public class VillagerOptimisationCommand {
  /** The permission to see the stats. Bukkit gives it to operators only. */
  public static final String STATS_PERMISSION = "icecream.modules.villageroptimisation.stats";

  /** The permission to turn the module off and on. Bukkit gives it to operators only. */
  public static final String ADMIN_PERMISSION = "icecream.modules.villageroptimisation.admin";

  private static final MiniMessage MM = MiniMessage.miniMessage();

  private final VillagerOptimisationConfig.Messages messages;
  private final FreezeStore store;
  private final VillagerOptimisationModule module;

  /**
   * Creates the command.
   *
   * @param messages the messages to send
   * @param store where the freeze markers are kept
   * @param module the module the disable and enable commands turn off and on
   */
  public VillagerOptimisationCommand(
      VillagerOptimisationConfig.Messages messages,
      FreezeStore store,
      VillagerOptimisationModule module) {
    this.messages = messages;
    this.store = store;
    this.module = module;
  }

  /**
   * Turns the module off, gives every villager it froze its AI back, and saves the module as off so
   * it stays off after a restart.
   */
  @Command("villageroptimisation disable")
  @CommandDescription("Turn Villager Optimisation off and give frozen villagers their AI back.")
  @Permission(ADMIN_PERMISSION)
  public void disable(CommandSourceStack source) {
    if (!module.isEnabled()) {
      send(source, messages.alreadyDisabled());
      return;
    }
    int released = module.disable();
    IceCream.logger.info(
        source.getSender().getName()
            + " turned Villager Optimisation off. Turned the AI back on for "
            + released
            + " loaded villagers.");
    send(source, messages.disabled(), Placeholder.unparsed("released", Integer.toString(released)));
    if (!module.saveEnabled(false)) send(source, messages.notSaved());
  }

  /** Turns the module on again and saves it as on. */
  @Command("villageroptimisation enable")
  @CommandDescription("Turn Villager Optimisation back on.")
  @Permission(ADMIN_PERMISSION)
  public void enable(CommandSourceStack source) {
    if (module.isEnabled()) {
      send(source, messages.alreadyEnabled());
      return;
    }
    if (!module.enable()) {
      send(source, messages.enableFailed());
      return;
    }
    IceCream.logger.info(source.getSender().getName() + " turned Villager Optimisation on.");
    send(source, messages.enabled());
    if (!module.saveEnabled(true)) send(source, messages.notSaved());
  }

  private static void send(CommandSourceStack source, String template, TagResolver... resolvers) {
    if (template.isEmpty()) return;
    source.getSender().sendMessage(MM.deserialize(template, resolvers));
  }

  /** Sends one line per world with its loaded, confined and name tagged villagers. */
  @Command("villageroptimisation stats")
  @CommandDescription("Count the villagers whose AI is turned off.")
  @Permission(STATS_PERMISSION)
  public void stats(CommandSourceStack source) {
    for (World world : Bukkit.getWorlds()) {
      Collection<Villager> villagers = world.getEntitiesByClass(Villager.class);
      int confined = 0;
      int nameTagged = 0;
      for (Villager villager : villagers) {
        FreezeReason reason = store.reason(villager);
        if (reason == FreezeReason.CONFINED) confined++;
        if (reason == FreezeReason.NAME_TAG) nameTagged++;
      }
      source
          .getSender()
          .sendMessage(
              MM.deserialize(
                  messages.stats(),
                  Placeholder.unparsed("world", world.getName()),
                  Placeholder.unparsed("confined", Integer.toString(confined)),
                  Placeholder.unparsed("nametag", Integer.toString(nameTagged)),
                  Placeholder.unparsed("total", Integer.toString(villagers.size()))));
    }
  }
}
