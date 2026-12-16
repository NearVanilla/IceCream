package com.nearvanilla.iceCream.modules.villagerOptimisation.commands;

import com.nearvanilla.iceCream.modules.villagerOptimisation.FreezeReason;
import com.nearvanilla.iceCream.modules.villagerOptimisation.FreezeStore;
import com.nearvanilla.iceCream.modules.villagerOptimisation.VillagerOptimisationConfig;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import java.util.Collection;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.entity.Villager;
import org.incendo.cloud.annotations.Command;
import org.incendo.cloud.annotations.CommandDescription;
import org.incendo.cloud.annotations.Permission;

/**
 * Adds {@code /villageroptimisation stats}, which counts the loaded villagers in each world and how
 * many the module has frozen, so staff can measure the module next to a profiler.
 *
 * @author 105hua
 * @version 1.0
 * @since 2026-12-16
 */
@SuppressWarnings("unused")
public class VillagerOptimisationCommand {
  /** The permission to see the stats. Bukkit gives it to operators only. */
  public static final String STATS_PERMISSION = "icecream.modules.villageroptimisation.stats";

  private static final MiniMessage MM = MiniMessage.miniMessage();

  private final VillagerOptimisationConfig.Messages messages;
  private final FreezeStore store;

  /**
   * Creates the command.
   *
   * @param messages the messages to send
   * @param store where the freeze markers are kept
   */
  public VillagerOptimisationCommand(
      VillagerOptimisationConfig.Messages messages, FreezeStore store) {
    this.messages = messages;
    this.store = store;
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
